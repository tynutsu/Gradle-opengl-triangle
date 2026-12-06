package audio;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import scene.Vec3;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Integration layer: the manager with the null backend — the
 * real loader, mixer, streamer and system wiring together, no
 * sound card needed (Chapter 05 §5.10). Covers: one-shots
 * finish by clip length, a missing clip is silence + WARN
 * (never a crash), music cross-fades (old track stops, new
 * one plays), playlists keep playing, pause/resume, the
 * 32-source budget, ducking, test sound, reverb, and the
 * no-audio-device fallback.
 */
@Tag("integration")
public class AudioManagerTest {

    private static final Path ASSETS = Paths.get("assets");
    private static final String TONE = "audio/sfx/test-tone.wav";
    private static final String MENU = "audio/music/menu-theme.ogg";
    private static final String GAME = "audio/music/game-theme.ogg";

    private static AudioManager manager(NullAudioBackend backend) {
        return AudioManager.createForTest(backend, new AudioSettings(), ASSETS);
    }

    @Test
    void oneShotPlaysThenFinishesByClipLength() {
        NullAudioBackend backend = new NullAudioBackend();
        AudioManager manager = manager(backend);
        int handle = manager.play(TONE, AudioBus.SFX);
        manager.flush();
        assertTrue(manager.isPlaying(handle));
        assertEquals(1, manager.activeVoiceCount());
        manager.update(0.25f);
        manager.flush();
        assertTrue(manager.isPlaying(handle));
        manager.update(0.3f);
        manager.flush();
        assertFalse(manager.isPlaying(handle));
        assertEquals(0, manager.activeVoiceCount());
        manager.shutdown();
    }

    @Test
    void missingClipIsSilenceNotACrash() {
        NullAudioBackend backend = new NullAudioBackend();
        AudioManager manager = manager(backend);
        int handle = manager.play("audio/sfx/does-not-exist.wav", AudioBus.SFX);
        manager.flush();
        assertFalse(manager.isPlaying(handle));
        assertEquals(0, manager.activeVoiceCount());
        manager.update(0.1f);
        manager.flush();
        assertEquals(0, manager.activeVoiceCount());
        manager.shutdown();
    }

    @Test
    void musicCrossFadeStopsOldTrackAndStartsNew() {
        NullAudioBackend backend = new NullAudioBackend();
        AudioManager manager = manager(backend);
        manager.playMusic(MENU, 0f);
        manager.flush();
        assertEquals(1, manager.activeVoiceCount());
        manager.playMusic(GAME, 1.0f);
        manager.flush();
        assertEquals(2, manager.activeVoiceCount());
        manager.update(0.5f);
        manager.flush();
        assertEquals(2, manager.activeVoiceCount());
        manager.update(0.5f);
        manager.flush();
        assertEquals(1, manager.activeVoiceCount());
        assertTrue(backend.sourceHandles().stream()
                .anyMatch(h -> backend.sourceState(h).playing));
        manager.shutdown();
    }

    @Test
    void playlistKeepsPlayingAcrossTracks() throws Exception {
        NullAudioBackend backend = new NullAudioBackend();
        AudioManager manager = manager(backend);
        Playlist playlist = Playlist.load(ASSETS.resolve("audio/playlists/menu.json"));
        manager.playPlaylist(playlist);
        manager.flush();
        assertEquals(1, manager.activeVoiceCount());
        // Each update advances the stream ~2 chunks; an 8 s
        // track needs ~22 chunk refills, so 100 updates cross
        // the track boundary at least once.
        for (int i = 0; i < 100; i++) {
            manager.update(0.1f);
            manager.flush();
        }
        assertEquals(1, manager.activeVoiceCount());
        manager.shutdown();
    }

    @Test
    void pauseAndResume() {
        NullAudioBackend backend = new NullAudioBackend();
        AudioManager manager = manager(backend);
        int handle = manager.play(TONE, AudioManager.AudioPlayParams.defaults(AudioBus.SFX));
        manager.flush();
        assertTrue(manager.isPlaying(handle));
        manager.pauseAll();
        manager.flush();
        assertFalse(manager.isPlaying(handle));
        manager.resumeAll();
        manager.flush();
        assertTrue(manager.isPlaying(handle));
        manager.shutdown();
    }

    @Test
    void stopAllSilencesEverything() {
        NullAudioBackend backend = new NullAudioBackend();
        AudioManager manager = manager(backend);
        manager.play(TONE, AudioBus.SFX);
        manager.play(TONE, AudioBus.SFX);
        manager.flush();
        assertEquals(2, manager.activeVoiceCount());
        manager.stopAll();
        manager.flush();
        assertEquals(0, manager.activeVoiceCount());
        manager.shutdown();
    }

    @Test
    void thirtyTwoSourceBudgetStealsTheThirtyThird() {
        NullAudioBackend backend = new NullAudioBackend();
        AudioManager manager = manager(backend);
        for (int i = 0; i < 33; i++) {
            manager.play(TONE, AudioBus.SFX);
        }
        manager.flush();
        assertEquals(32, manager.activeVoiceCount());
        manager.shutdown();
    }

    @Test
    void busVolumeZeroSilencesTheBus() {
        NullAudioBackend backend = new NullAudioBackend();
        AudioManager manager = manager(backend);
        manager.setBusVolume(AudioBus.SFX, 0f);
        manager.play(TONE, AudioBus.SFX);
        manager.flush();
        manager.update(0.05f);
        manager.flush();
        List<Integer> sources = backend.sourceHandles();
        assertEquals(1, sources.size());
        assertEquals(0f, backend.sourceState(sources.get(0)).gain, 1e-5f);
        manager.shutdown();
    }

    @Test
    void voiceDucksMusic() {
        NullAudioBackend backend = new NullAudioBackend();
        AudioManager manager = manager(backend);
        manager.playMusic(MENU, 0f);
        manager.play(TONE, AudioBus.VOICE);
        manager.flush();
        manager.update(0.05f);
        manager.flush();
        List<Float> gains = backend.sourceHandles().stream()
                .map(h -> backend.sourceState(h).gain)
                .sorted()
                .toList();
        assertEquals(2, gains.size());
        assertEquals(0.8f * 0.7f * 0.6f, gains.get(0), 1e-5f);
        assertEquals(0.8f, gains.get(1), 1e-5f);
        manager.shutdown();
    }

    @Test
    void testSoundPlaysReferenceClip() {
        NullAudioBackend backend = new NullAudioBackend();
        AudioManager manager = manager(backend);
        manager.playTestSound(AudioBus.SFX);
        manager.flush();
        assertEquals(1, manager.activeVoiceCount());
        manager.shutdown();
    }

    @Test
    void reverbPresetReachesBackend() {
        NullAudioBackend backend = new NullAudioBackend();
        AudioManager manager = manager(backend);
        manager.setReverbPreset(ReverbPreset.HALL);
        manager.flush();
        assertEquals(ReverbPreset.HALL, backend.reverb());
        manager.shutdown();
    }

    @Test
    void listenerFollowsSetListener() {
        NullAudioBackend backend = new NullAudioBackend();
        AudioManager manager = manager(backend);
        manager.setListener(new Vec3(1, 1.6f, 5), new Vec3(0, 0, -1), new Vec3(0, 1, 0), Vec3.ZERO);
        manager.flush();
        float[] listener = backend.listener();
        assertEquals(1f, listener[0], 1e-5f);
        assertEquals(1.6f, listener[1], 1e-5f);
        assertEquals(5f, listener[2], 1e-5f);
        assertEquals(-1f, listener[5], 1e-5f);
        manager.shutdown();
    }

    @Test
    void dopplerOffSetsFactorZero() {
        NullAudioBackend backend = new NullAudioBackend();
        AudioSettings settings = new AudioSettings();
        settings.setDoppler(false);
        AudioManager manager = AudioManager.createForTest(backend, settings, ASSETS);
        manager.update(0.016f);
        manager.flush();
        assertEquals(0f, backend.dopplerFactor(), 1e-5f);
        manager.shutdown();
    }

    @Test
    void noAudioDevicePlaysSilentlyWithoutCrashing() {
        // A backend whose open fails (no sound card, headless
        // CI): the manager reports no real device and every
        // call still succeeds — the game plays silently.
        AudioBackend backend = Mockito.mock(AudioBackend.class);
        when(backend.open(any())).thenReturn(0);
        when(backend.isOpen()).thenReturn(false);
        when(backend.deviceSampleRate()).thenReturn(0);
        // A mock returns null for array results by default;
        // the streamer unqueues into a for-each, so stub the
        // empty answers a real backend gives at rest.
        when(backend.unqueueBuffers(org.mockito.ArgumentMatchers.anyInt()))
                .thenReturn(new int[0]);
        when(backend.buffersQueued(org.mockito.ArgumentMatchers.anyInt())).thenReturn(0);
        when(backend.isPlaying(org.mockito.ArgumentMatchers.anyInt())).thenReturn(false);
        AudioManager manager = AudioManager.createForTest(backend, new AudioSettings(), ASSETS);
        assertFalse(manager.hasRealDevice());
        int handle = manager.play(TONE, AudioBus.SFX);
        manager.flush();
        manager.update(0.1f);
        manager.flush();
        manager.playMusic(MENU, 0f);
        manager.flush();
        manager.update(0.1f);
        manager.flush();
        assertFalse(manager.hasRealDevice());
        manager.shutdown();
    }

    @Test
    void shutdownClosesBackendAndIgnoresLaterPlays() {
        NullAudioBackend backend = new NullAudioBackend();
        AudioManager manager = manager(backend);
        manager.play(TONE, AudioBus.SFX);
        manager.flush();
        manager.shutdown();
        assertTrue(backend.closed());
        manager.play(TONE, AudioBus.SFX);
        manager.flush();
        assertEquals(0, manager.activeVoiceCount());
    }
}
