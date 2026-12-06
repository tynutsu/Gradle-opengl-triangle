package audio;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import scene.Vec3;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The audio manager (Chapter 05 §5.3): the one object the rest
 * of the engine talks to. It opens the device, creates the
 * context, starts the mixer thread, loads clips, plays sources,
 * streams music, and shuts everything down.
 *
 * <p>Threading (decided — one model, §5.3): all OpenAL calls
 * happen on one dedicated audio thread, which owns the AL
 * context. {@link #update(float)} (called on the main thread
 * once per frame) only <em>enqueues</em> commands for that
 * thread — it makes no AL calls itself. Decoding happens on
 * the audio thread for streamed music, and on load for short
 * SFX. Never decode a 3-minute music track on the main thread
 * during gameplay — that is a hitch the player hears as a
 * stutter.</p>
 *
 * <p>Null-device fallback (§5.10): when no audio device exists
 * (headless CI, or a machine with no sound card), the manager
 * falls back to the null backend, logs a WARN once, and the
 * game plays silently — a game that crashes without speakers
 * is broken.</p>
 *
 * <p>Tests use {@link #createForTest} (no audio thread;
 * {@link #flush} runs pending commands synchronously, so
 * assertions are deterministic) with a {@link NullAudioBackend}.</p>
 */
public final class AudioManager {

    private static final Logger LOGGER = LoggerFactory.getLogger(AudioManager.class);

    /** The reference clip for {@link #playTestSound} (§5.8). */
    public static final String TEST_SOUND_CLIP = "audio/sfx/test-tone.wav";

    /** The default music cross-fade (§5.6). */
    public static final float DEFAULT_MUSIC_FADE_SECONDS = 1.5f;

    private final AudioSettings settings;
    private final AudioMixer mixer;
    private final AudioClipLoader loader;
    private final Path assetsRoot;
    private final Path userSettingsPath;
    private final boolean threaded;
    private final BlockingQueue<Runnable> commands = new LinkedBlockingQueue<>();
    private final Map<Integer, VoiceState> voices = new ConcurrentHashMap<>();
    private final Map<String, AudioClip> clipCache = new ConcurrentHashMap<>();
    private final Map<String, Integer> buffers = new ConcurrentHashMap<>();
    private final AtomicInteger nextHandle = new AtomicInteger(1);
    private final AtomicInteger nextVoiceId = new AtomicInteger(1);

    private volatile AudioBackend backend;
    private volatile boolean running;
    private volatile boolean realDevice;
    private volatile boolean reverbWarned;
    private volatile Thread audioThread;
    private volatile Playlist playlist;
    private volatile String playlistCurrentClip;
    private volatile boolean settingsDirty;
    private volatile long settingsDirtyAtMillis;
    private volatile float[] lastListener = new float[12];

    private AudioManager(AudioSettings settings, Path assetsRoot, Path userSettingsPath,
                         AudioBackend backend, boolean threaded) {
        this.settings = settings;
        this.mixer = new AudioMixer(settings);
        this.assetsRoot = assetsRoot;
        this.userSettingsPath = userSettingsPath;
        this.backend = backend;
        this.threaded = threaded;
        int deviceRate = backend.isOpen() ? backend.deviceSampleRate() : 44100;
        this.loader = new AudioClipLoader(assetsRoot, deviceRate);
    }

    /**
     * Creates a manager with a real OpenAL backend, starting
     * the audio thread. Falls back to the null backend (WARN,
     * silent play) when no device exists.
     */
    public static AudioManager create(AudioSettings settings, Path assetsRoot, Path userSettingsPath) {
        AudioManager manager = new AudioManager(settings, assetsRoot, userSettingsPath,
                new OpenAlAudioBackend(), true);
        manager.startThread();
        return manager;
    }

    /** Creates a manager for tests: no audio thread, {@link #flush} runs commands synchronously. */
    public static AudioManager createForTest(AudioBackend backend, AudioSettings settings, Path assetsRoot) {
        AudioManager manager = new AudioManager(settings, assetsRoot, null, backend, false);
        backend.open(null);
        manager.realDevice = backend.isOpen();
        manager.loader.setDeviceSampleRate(backend.deviceSampleRate());
        manager.running = true;
        return manager;
    }

    /** True when a real audio device is open (false on the null-device fallback). */
    public boolean hasRealDevice() {
        return realDevice;
    }

    /** The settings this manager mixes with. */
    public AudioSettings settings() {
        return settings;
    }

    /** The mixer (for tests that assert on fades, ducking and stealing). */
    public AudioMixer mixer() {
        return mixer;
    }

    /** The number of voices currently playing (or paused). */
    public int activeVoiceCount() {
        return voices.size();
    }

    /** True when the voice with this handle is currently playing. */
    public boolean isPlaying(int handle) {
        VoiceState voice = voices.get(handle);
        return voice != null && voice.state == VoiceState.State.PLAYING;
    }

    /** The last listener values set (x, y, z, forward, up, velocity — 12 floats). */
    public float[] lastListener() {
        return lastListener.clone();
    }

    /**
     * Loads a clip, fully or streamed. Short clips decode now
     * (on load, §5.3); long OGG music is streamed instead and
     * never decoded here. A failed load is a named failure, so
     * the caller can WARN and continue without that clip.
     */
    public AudioClip loadClip(String assetId, boolean positional) throws AudioLoadException {
        String key = cacheKey(assetId, positional);
        AudioClip cached = clipCache.get(key);
        if (cached != null) {
            return cached;
        }
        Path file = assetsRoot.resolve(assetId);
        AudioClip clip = loader.load(assetId, file, positional);
        if (AudioClipLoader.shouldStream(clip.durationSeconds(), clip.pcm().length * 2)) {
            clip = loader.loadStreamed(assetId, file);
        }
        clipCache.put(key, clip);
        return clip;
    }

    /** Plays a clip, returning a handle for {@link #stop} / {@link #isPlaying}. */
    public int play(String clipId, AudioPlayParams params) {
        int handle = nextHandle.getAndIncrement();
        enqueue(() -> startVoice(handle, clipId, params));
        return handle;
    }

    /** Plays a clip on a bus with default parameters (full volume, normal pitch, one-shot). */
    public int play(String clipId, AudioBus bus) {
        return play(clipId, AudioPlayParams.defaults(bus));
    }

    /** Stops a voice (a no-op for an unknown or already stopped handle). */
    public void stop(int handle) {
        enqueue(() -> stopVoice(handle));
    }

    /** Sets the listener from the main camera each frame (§5.3). */
    public void setListener(Vec3 position, Vec3 forward, Vec3 up, Vec3 velocity) {
        lastListener = new float[]{position.x(), position.y(), position.z(),
                forward.x(), forward.y(), forward.z(), up.x(), up.y(), up.z(),
                velocity.x(), velocity.y(), velocity.z()};
        enqueue(() -> backend.setListener(position.x(), position.y(), position.z(),
                forward.x(), forward.y(), forward.z(), up.x(), up.y(), up.z(),
                velocity.x(), velocity.y(), velocity.z()));
    }

    /** Sets a bus volume (fades over 50 ms; persists, debounced 500 ms). */
    public void setBusVolume(AudioBus bus, float volume01) {
        mixer.setBusVolume(bus, volume01);
        markSettingsDirty();
    }

    /** The stored volume for a bus. */
    public float busVolume(AudioBus bus) {
        return settings.volumeFor(bus);
    }

    /** Sets the mute flag (separate from volume 0 — unmuting restores the volumes). */
    public void setMuted(boolean muted) {
        settings.setMuted(muted);
        markSettingsDirty();
    }

    /** Pauses every voice. */
    public void pauseAll() {
        enqueue(() -> voices.values().forEach(this::pauseVoice));
    }

    /** Resumes every paused voice. */
    public void resumeAll() {
        enqueue(() -> voices.values().forEach(this::resumeVoice));
    }

    /** Stops every voice. */
    public void stopAll() {
        enqueue(() -> new ArrayList<>(voices.keySet()).forEach(this::stopVoice));
    }

    /**
     * Cross-fades to a music track over {@code fadeSeconds}
     * (default 1.5 s; menu → game uses 2.0 s, game → win 1.0 s).
     * A fade of 0 starts the track immediately.
     */
    public void playMusic(String clipId, float fadeSeconds) {
        enqueue(() -> startMusic(clipId, Math.max(0f, fadeSeconds)));
    }

    /** Cross-fades to a music track with the default 1.5 s fade. */
    public void playMusic(String clipId) {
        playMusic(clipId, DEFAULT_MUSIC_FADE_SECONDS);
    }

    /** Starts a playlist; the next track starts when the current one ends. */
    public void playPlaylist(Playlist playlist) {
        this.playlist = playlist;
        playlist.reset();
        playMusic(playlist.next(), DEFAULT_MUSIC_FADE_SECONDS);
    }

    /** Plays the named reference clip on a bus (§5.8) — the "Test sound" action. */
    public void playTestSound(AudioBus bus) {
        int handle = play(TEST_SOUND_CLIP, AudioPlayParams.defaults(bus));
        LOGGER.debug("Test sound on {} (handle {})", bus, handle);
    }

    /** Applies a reverb preset (a no-op with a WARN when EFX is unavailable). */
    public void setReverbPreset(ReverbPreset preset) {
        enqueue(() -> {
            if (preset != ReverbPreset.NONE && !backend.efxSupported() && !reverbWarned) {
                reverbWarned = true;
                LOGGER.warn("Reverb preset '{}' requested but this driver has no EFX — reverb disabled",
                        preset);
            }
            backend.applyReverb(preset);
        });
    }

    /**
     * One frame: advances the mixer (fades, ducking release),
     * streams music, applies gains, and writes settings through
     * when the 500 ms debounce has elapsed. Called on the main
     * thread once per frame; it makes no AL calls itself.
     */
    public void update(float deltaTime) {
        if (userSettingsPath != null && settingsDirty
                && System.currentTimeMillis() - settingsDirtyAtMillis >= AudioSettingsStore.DEBOUNCE_MILLIS) {
            settingsDirty = false;
            try {
                AudioSettingsStore.save(userSettingsPath, settings);
            } catch (Exception e) {
                LOGGER.warn("Could not persist audio settings ({}); continuing", e.getMessage());
            }
        }
        enqueue(() -> tick(deltaTime));
    }

    /** Runs pending commands synchronously (tests; a no-op when the audio thread is running). */
    public void flush() {
        if (threaded) {
            CountDownLatch latch = new CountDownLatch(1);
            commands.add(latch::countDown);
            try {
                latch.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return;
        }
        Runnable command;
        while ((command = commands.poll()) != null) {
            command.run();
        }
    }

    /** Stops every source, deletes buffers, destroys the context and closes the device. */
    public void shutdown() {
        if (!running) {
            return;
        }
        // Enqueue the close command first: enqueue() drops
        // commands once running is false.
        commands.add(() -> {
            new ArrayList<>(voices.keySet()).forEach(this::stopVoice);
            buffers.values().forEach(backend::deleteBuffer);
            buffers.clear();
            backend.close();
        });
        running = false;
        if (threaded && audioThread != null) {
            try {
                audioThread.join(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        } else {
            flush();
        }
    }

    private void markSettingsDirty() {
        settingsDirty = true;
        settingsDirtyAtMillis = System.currentTimeMillis();
    }

    private void startThread() {
        running = true;
        Thread thread = new Thread(this::runLoop, "audio");
        thread.setDaemon(true);
        audioThread = thread;
        thread.start();
        // Wait briefly for the device open, so create() returns
        // with hasRealDevice() already decided.
        flush();
    }

    private void runLoop() {
        int rate = backend.open(null);
        if (rate == 0) {
            LOGGER.warn("No audio device available — playing silently (null-device fallback)");
            backend = new NullAudioBackend();
            backend.open(null);
            realDevice = false;
        } else {
            realDevice = true;
            backend.setDopplerFactor(settings.doppler() ? 1f : 0f);
        }
        loader.setDeviceSampleRate(backend.deviceSampleRate());
        while (running) {
            try {
                Runnable command = commands.poll(5, TimeUnit.MILLISECONDS);
                if (command != null) {
                    command.run();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (RuntimeException e) {
                LOGGER.warn("Audio command failed ({}); continuing", e.getMessage());
            }
        }
        Runnable command;
        while ((command = commands.poll()) != null) {
            command.run();
        }
    }

    private void enqueue(Runnable command) {
        if (!running) {
            return;
        }
        commands.add(command);
    }

    private static String cacheKey(String assetId, boolean positional) {
        return assetId + (positional ? "|pos" : "|flat");
    }

    private void startVoice(int handle, String clipId, AudioPlayParams params) {
        AudioClip clip;
        try {
            clip = loadClip(clipId, params.spatial());
        } catch (AudioLoadException e) {
            LOGGER.warn("Could not play '{}' ({}); continuing without it", clipId, e.getMessage());
            return;
        }
        if (params.spatial() && clip.channels() == 2) {
            // The loader downmixes positional stereo at load; a
            // cached flat clip played spatially is re-loaded
            // positional here instead of playing silently
            // non-positional.
            try {
                clip = loadClip(clipId, true);
            } catch (AudioLoadException e) {
                LOGGER.warn("Could not play '{}' ({}); continuing without it", clipId, e.getMessage());
                return;
            }
        }
        if (params.spatial()) {
            float distance = SpatialAudio.distance(
                    lastListener[0], lastListener[1], lastListener[2],
                    params.position().x(), params.position().y(), params.position().z());
            if (!SpatialAudio.audible(distance, params.maxDistance())) {
                LOGGER.debug("Not starting '{}': {} m away, beyond max distance {} m",
                        clipId, distance, params.maxDistance());
                return;
            }
        }
        if (voices.size() >= AudioMixer.MAX_SOURCES) {
            VoiceState victim = stealVictim();
            if (victim == null) {
                LOGGER.debug("Source budget reached ({}); '{}' not started, nothing stealable",
                        AudioMixer.MAX_SOURCES, clipId);
                return;
            }
            LOGGER.debug("Source budget reached; stealing voice {} ('{}') for '{}'",
                    victim.id, victim.clip.assetId(), clipId);
            stopVoice(victim.id);
        }
        int source = backend.createSource();
        VoiceState voice = new VoiceState(nextVoiceId.getAndIncrement(), handle, clip, params, source);
        voices.put(handle, voice);
        configureSource(voice);
        if (clip.streamed()) {
            try {
                voice.streamer = new MusicStreamer(backend, assetsRoot.resolve(clipId),
                        clipId, clip.loopStartSeconds(), clip.loopEndSeconds(), params.loop(), source);
                voice.streamer.start();
            } catch (AudioLoadException e) {
                LOGGER.warn("Could not stream '{}' ({}); continuing without it", clipId, e.getMessage());
                backend.deleteSource(source);
                voices.remove(handle);
                return;
            }
        } else {
            int buffer = bufferFor(clip, params.spatial());
            backend.setSourceBuffer(source, buffer);
            backend.playSource(source);
        }
        voice.state = VoiceState.State.PLAYING;
        if (params.bus() == AudioBus.VOICE) {
            mixer.setVoiceActive(true);
        }
    }

    private VoiceState stealVictim() {
        List<AudioMixer.Voice> candidates = new ArrayList<>();
        Map<AudioMixer.Voice, VoiceState> byVoice = new java.util.HashMap<>();
        for (VoiceState voice : voices.values()) {
            long sameClip = voices.values().stream()
                    .filter(other -> other.clip.assetId().equals(voice.clip.assetId())).count();
            float gain = mixer.effectiveVolume(voice.params.bus(), voice.params.volume(),
                    voice.params.spatial() ? voice.attenuation(lastListener) : 1f);
            float distance = voice.params.spatial()
                    ? SpatialAudio.distance(lastListener[0], lastListener[1], lastListener[2],
                    voice.params.position().x(), voice.params.position().y(), voice.params.position().z())
                    : 0f;
            AudioMixer.Voice record = new AudioMixer.Voice(voice.params.bus(), voice.params.loop(),
                    sameClip <= 1, gain, distance);
            candidates.add(record);
            byVoice.put(record, voice);
        }
        AudioMixer.Voice victim = AudioMixer.stealCandidate(candidates);
        return victim == null ? null : byVoice.get(victim);
    }

    private void configureSource(VoiceState voice) {
        AudioPlayParams params = voice.params;
        backend.setSourceGain(voice.backendSource, 0f);
        backend.setSourcePitch(voice.backendSource, params.pitch());
        backend.setSourceLooping(voice.backendSource, params.loop() && !voice.clip.streamed());
        backend.setSourceRelative(voice.backendSource, !params.spatial());
        backend.setSourcePosition(voice.backendSource,
                params.position().x(), params.position().y(), params.position().z());
        backend.setSourceVelocity(voice.backendSource,
                params.velocity().x(), params.velocity().y(), params.velocity().z());
        backend.setSourceDistances(voice.backendSource,
                params.minDistance(), params.maxDistance(), params.rolloff());
        if (backend instanceof OpenAlAudioBackend openAl) {
            openAl.sendToReverb(voice.backendSource, params.bus() != AudioBus.MUSIC);
        }
    }

    private int bufferFor(AudioClip clip, boolean positional) {
        String key = cacheKey(clip.assetId(), positional);
        Integer existing = buffers.get(key);
        if (existing != null) {
            return existing;
        }
        int buffer = backend.createBuffer(clip.pcm(), clip.channels(), clip.sampleRate());
        buffers.put(key, buffer);
        return buffer;
    }

    private void startMusic(String clipId, float fadeSeconds) {
        for (VoiceState voice : new ArrayList<>(voices.values())) {
            if (voice.params.bus() == AudioBus.MUSIC) {
                voice.fadeTarget = 0f;
                voice.fadeRate = fadeSeconds <= 0f ? Float.MAX_VALUE : 1f / fadeSeconds;
            }
        }
        AudioPlayParams params = new AudioPlayParams(AudioBus.MUSIC, 1f, 1f, true, false,
                Vec3.ZERO, Vec3.ZERO, 1f, 30f, 1f);
        int handle = nextHandle.getAndIncrement();
        playlistCurrentClip = clipId;
        enqueue(() -> {
            startVoice(handle, clipId, params);
            VoiceState voice = voices.get(handle);
            if (voice != null) {
                voice.fade = fadeSeconds <= 0f ? 1f : 0f;
                voice.fadeTarget = 1f;
                voice.fadeRate = fadeSeconds <= 0f ? Float.MAX_VALUE : 1f / fadeSeconds;
            }
        });
    }

    private void stopVoice(int handle) {
        VoiceState voice = voices.remove(handle);
        if (voice == null) {
            return;
        }
        if (voice.streamer != null) {
            voice.streamer.close();
        } else {
            backend.stopSource(voice.backendSource);
        }
        backend.deleteSource(voice.backendSource);
        voice.state = VoiceState.State.STOPPED;
        refreshVoiceActive();
    }

    private void pauseVoice(VoiceState voice) {
        if (voice.state != VoiceState.State.PLAYING) {
            return;
        }
        backend.pauseSource(voice.backendSource);
        voice.state = VoiceState.State.PAUSED;
        refreshVoiceActive();
    }

    private void resumeVoice(VoiceState voice) {
        if (voice.state != VoiceState.State.PAUSED) {
            return;
        }
        backend.playSource(voice.backendSource);
        voice.state = VoiceState.State.PLAYING;
        refreshVoiceActive();
    }

    private void refreshVoiceActive() {
        mixer.setVoiceActive(voices.values().stream()
                .anyMatch(voice -> voice.params.bus() == AudioBus.VOICE
                        && voice.state == VoiceState.State.PLAYING));
    }

    /** One audio-thread tick: mixer, fades, streaming, gains. */
    private void tick(float deltaTime) {
        mixer.update(deltaTime);
        refreshVoiceActive();
        backend.setDopplerFactor(settings.doppler() ? 1f : 0f);
        List<Integer> finished = new ArrayList<>();
        for (VoiceState voice : new ArrayList<>(voices.values())) {
            if (voice.state == VoiceState.State.PLAYING) {
                voice.elapsedSeconds += deltaTime;
            }
            if (voice.streamer != null) {
                voice.streamer.update();
                if (voice.streamer.finished()) {
                    finished.add(voice.handle);
                    continue;
                }
            } else if (!voice.params.loop() && voice.state == VoiceState.State.PLAYING
                    && voice.elapsedSeconds >= voice.clip.durationSeconds()) {
                // Elapsed time, not the backend's playing flag:
                // the null backend never advances playback, and a
                // real backend can stall — the clip length is the
                // honest measure of a finished one-shot.
                finished.add(voice.handle);
                continue;
            }
            if (voice.fade != voice.fadeTarget) {
                float step = voice.fadeRate * deltaTime;
                voice.fade = voice.fadeTarget > voice.fade
                        ? Math.min(voice.fadeTarget, voice.fade + step)
                        : Math.max(voice.fadeTarget, voice.fade - step);
                if (voice.fade == 0f && voice.fadeTarget == 0f) {
                    finished.add(voice.handle);
                    continue;
                }
            }
            float attenuation = voice.params.spatial()
                    ? voice.attenuation(lastListener) : 1f;
            float gain = mixer.effectiveVolume(voice.params.bus(), voice.params.volume(), attenuation)
                    * voice.fade;
            backend.setSourceGain(voice.backendSource, gain);
        }
        for (int handle : finished) {
            stopVoice(handle);
        }
        if (playlist != null && playlistCurrentClip != null) {
            boolean musicPlaying = voices.values().stream()
                    .anyMatch(voice -> voice.params.bus() == AudioBus.MUSIC);
            if (!musicPlaying) {
                String next = playlist.next();
                playlistCurrentClip = next;
                startMusic(next, DEFAULT_MUSIC_FADE_SECONDS);
            }
        }
    }

    /** One playing voice. */
    private static final class VoiceState {
        enum State { PLAYING, PAUSED, STOPPED }

        final int id;
        final int handle;
        final AudioClip clip;
        final AudioPlayParams params;
        final int backendSource;
        MusicStreamer streamer;
        State state = State.STOPPED;
        float fade = 1f;
        float fadeTarget = 1f;
        float fadeRate = Float.MAX_VALUE;
        float elapsedSeconds;

        VoiceState(int id, int handle, AudioClip clip, AudioPlayParams params, int backendSource) {
            this.id = id;
            this.handle = handle;
            this.clip = clip;
            this.params = params;
            this.backendSource = backendSource;
        }

        float attenuation(float[] listener) {
            return SpatialAudio.attenuation(
                    SpatialAudio.distance(listener[0], listener[1], listener[2],
                            params.position().x(), params.position().y(), params.position().z()),
                    params.minDistance(), params.maxDistance(), params.rolloff());
        }
    }

    /** The parameters for one play request. */
    public record AudioPlayParams(AudioBus bus, float volume, float pitch, boolean loop,
                                  boolean spatial, Vec3 position, Vec3 velocity,
                                  float minDistance, float maxDistance, float rolloff) {
        public AudioPlayParams {
            if (bus == null) {
                throw new IllegalArgumentException("A play request needs a bus");
            }
            if (volume < 0 || volume > 2f) {
                throw new IllegalArgumentException("Play volume must be 0–2");
            }
            if (pitch <= 0 || pitch > 4f) {
                throw new IllegalArgumentException("Play pitch must be 0–4");
            }
            if (minDistance <= 0) {
                throw new IllegalArgumentException("Play minDistance must be above 0");
            }
            if (maxDistance < minDistance) {
                throw new IllegalArgumentException("Play maxDistance must be >= minDistance");
            }
            if (rolloff < 0) {
                throw new IllegalArgumentException("Play rolloff must be >= 0");
            }
            if (position == null || velocity == null) {
                throw new IllegalArgumentException("Play position and velocity must not be null");
            }
        }

        /** Defaults for a bus: full volume, normal pitch, one-shot, non-spatial, 1 m / 30 m. */
        public static AudioPlayParams defaults(AudioBus bus) {
            return new AudioPlayParams(bus, 1f, 1f, false, false,
                    Vec3.ZERO, Vec3.ZERO, 1f, 30f, 1f);
        }
    }
}
