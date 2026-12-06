package audio;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The mixer (Chapter 05 §5.4): bus volumes with the hierarchy,
 * 50 ms fades, ducking, and the source budget — all as pure
 * logic, with no OpenAL calls, so it is unit-testable without
 * an audio device. {@link AudioManager} owns one of these and
 * applies its outputs to the backend once per frame.
 *
 * <ul>
 *   <li>Effective volume = bus volume × parent volume × source
 *       volume × distance attenuation.</li>
 *   <li>Volume changes are applied as short fades (50 ms) so a
 *       slider drag does not click.</li>
 *   <li>Ducking: while a VOICE clip plays, MUSIC ducks to 60%
 *       for the duration plus a 0.5 s release.</li>
 *   <li>At most 32 simultaneous sources. The 33rd play request
 *       steals the quietest, farthest, non-looping source, and
 *       logs at DEBUG. Looping sources are never stolen while
 *       they are the only instance of their clip; streamed MUSIC
 *       and VOICE are never stolen.</li>
 * </ul>
 */
public final class AudioMixer {

    /** The fade time for a bus volume change (§5.4). */
    public static final float FADE_SECONDS = 0.05f;

    /** The ducking target: MUSIC at 60% while VOICE plays (§5.4). */
    public static final float DUCKED_MUSIC_FACTOR = 0.6f;

    /** The ducking release after the last VOICE clip ends (§5.4). */
    public static final float DUCK_RELEASE_SECONDS = 0.5f;

    /** The simultaneous-source budget (§5.4). */
    public static final int MAX_SOURCES = 32;

    private final AudioSettings settings;
    /** The current (faded) volume per bus, including MASTER. */
    private final float[] current = new float[AudioBus.values().length];
    /** The target volume per bus, including MASTER. */
    private final float[] target = new float[AudioBus.values().length];
    /** The volume a fade started from, per bus (linear-in-time fades, §5.4). */
    private final float[] fadeFrom = new float[AudioBus.values().length];
    /** Seconds elapsed in the current fade, per bus. */
    private final float[] fadeElapsed = new float[AudioBus.values().length];
    /** The target the current fade is heading for, per bus. */
    private final float[] fadeTarget = new float[AudioBus.values().length];
    /** Seconds since the last VOICE clip ended (or started). */
    private float secondsSinceVoice = Float.MAX_VALUE;
    private boolean voiceActive;

    public AudioMixer(AudioSettings settings) {
        this.settings = settings;
        for (AudioBus bus : AudioBus.values()) {
            current[bus.ordinal()] = storedVolume(bus);
            target[bus.ordinal()] = current[bus.ordinal()];
            fadeFrom[bus.ordinal()] = current[bus.ordinal()];
            fadeTarget[bus.ordinal()] = current[bus.ordinal()];
            fadeElapsed[bus.ordinal()] = FADE_SECONDS;
        }
    }

    /** The stored (target) volume for a bus, before fading. */
    public float targetVolume(AudioBus bus) {
        return target[bus.ordinal()];
    }

    /** The current faded volume for a bus — the value the backend actually uses. */
    public float currentVolume(AudioBus bus) {
        return current[bus.ordinal()];
    }

    /** Sets a bus volume (the fade towards it starts now). */
    public void setBusVolume(AudioBus bus, float volume01) {
        settings.setVolumeFor(bus, volume01);
        target[bus.ordinal()] = storedVolume(bus);
    }

    /**
     * The effective volume for a source: faded bus volume × faded
     * MASTER × source volume, with the ducking factor applied
     * once, here, for MUSIC. Mute fades the bus volumes to 0,
     * so it is already inside {@link #currentVolume}.
     */
    public float effectiveVolume(AudioBus bus, float sourceVolume01) {
        float duck = bus == AudioBus.MUSIC ? duckFactor() : 1f;
        float busVolume = bus == AudioBus.MASTER ? 1f : current[bus.ordinal()];
        return current[AudioBus.MASTER.ordinal()] * busVolume * duck
                * AudioSettings.clamp(sourceVolume01);
    }

    /** The effective volume for a spatial source, including distance attenuation. */
    public float effectiveVolume(AudioBus bus, float sourceVolume01, float attenuation01) {
        return effectiveVolume(bus, sourceVolume01) * AudioSettings.clamp(attenuation01);
    }

    /** Tells the mixer a VOICE clip started (ducking begins) or ended (release begins). */
    public void setVoiceActive(boolean active) {
        if (active && !voiceActive) {
            voiceActive = true;
        } else if (!active && voiceActive) {
            voiceActive = false;
            secondsSinceVoice = 0f;
        }
    }

    /** True while a VOICE clip is playing. */
    public boolean voiceActive() {
        return voiceActive;
    }

    /** The current ducking factor applied to MUSIC (1.0 when nothing is ducked). */
    public float duckFactor() {
        if (voiceActive) {
            return DUCKED_MUSIC_FACTOR;
        }
        if (secondsSinceVoice < DUCK_RELEASE_SECONDS) {
            float t = secondsSinceVoice / DUCK_RELEASE_SECONDS;
            return DUCKED_MUSIC_FACTOR + (1f - DUCKED_MUSIC_FACTOR) * t;
        }
        return 1f;
    }

    /**
     * Advances the fades and the ducking release by {@code dtSeconds}.
     * Call once per frame, before the backend gains are applied.
     * A fade is linear in time: it starts at the volume the bus
     * had when the target changed and lands exactly on the new
     * target {@link #FADE_SECONDS} later — an exponential
     * approach never arrives, and a slider drag that never
     * quite reaches its volume is a bug, not a fade.
     */
    public void update(float dtSeconds) {
        if (!voiceActive && secondsSinceVoice < DUCK_RELEASE_SECONDS) {
            secondsSinceVoice = Math.min(DUCK_RELEASE_SECONDS, secondsSinceVoice + dtSeconds);
        }
        for (AudioBus bus : AudioBus.values()) {
            int i = bus.ordinal();
            float wanted = storedVolume(bus);
            target[i] = wanted;
            if (wanted != fadeTarget[i]) {
                // A new target (slider move, mute toggle):
                // restart the fade from where the bus is now.
                fadeFrom[i] = current[i];
                fadeTarget[i] = wanted;
                fadeElapsed[i] = 0f;
            }
            if (current[i] == wanted) {
                continue;
            }
            fadeElapsed[i] = Math.min(FADE_SECONDS, fadeElapsed[i] + dtSeconds);
            float t = fadeElapsed[i] / FADE_SECONDS;
            current[i] = fadeFrom[i] + (wanted - fadeFrom[i]) * t;
        }
    }

    /**
     * The stored volume a bus fades towards: its setting (0 when
     * muted). The MASTER factor lives in the MASTER entry itself,
     * not in each bus, so {@link #effectiveVolume} multiplies
     * MASTER × bus and the hierarchy is applied exactly once.
     */
    private float storedVolume(AudioBus bus) {
        if (settings.muted()) {
            return 0f;
        }
        return settings.volumeFor(bus);
    }

    /**
     * The steal candidate among the currently playing voices, or
     * null when nothing may be stolen. A voice is a candidate
     * when it is not on a never-stolen bus (MUSIC, VOICE), is not
     * looping, and is not the only instance of its clip. The
     * victim is the quietest, then the farthest.
     */
    public static Voice stealCandidate(List<Voice> playing) {
        List<Voice> candidates = new ArrayList<>();
        for (Voice voice : playing) {
            if (voice.bus().neverStolen() || voice.looping() || voice.onlyInstanceOfClip()) {
                continue;
            }
            candidates.add(voice);
        }
        if (candidates.isEmpty()) {
            return null;
        }
        candidates.sort(Comparator.comparingDouble(Voice::effectiveGain)
                .thenComparing(Comparator.comparingDouble(Voice::distance).reversed()));
        return candidates.get(0);
    }

    /** One playing voice, as the stealing policy sees it. */
    public record Voice(AudioBus bus, boolean looping, boolean onlyInstanceOfClip,
                        float effectiveGain, float distance) {
    }
}
