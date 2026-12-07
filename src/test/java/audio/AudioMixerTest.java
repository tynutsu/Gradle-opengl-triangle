package audio;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Unit layer: the mixer (Chapter 05 §5.4, §5.10). Bus volumes
 * fade over 50 ms, voice ducks music to 60% and releases over
 * 0.5 s, and when the 32-source budget is hit the victim is
 * the quietest, then the farthest — never a looping voice, a
 * MUSIC/VOICE voice, or the only instance of its clip.
 */
@Tag("unit")
public class AudioMixerTest {

    private static final float EPSILON = 1e-5f;

    private static AudioMixer mixer() {
        return new AudioMixer(new AudioSettings());
    }

    @Test
    void busVolumeFadesOverFiftyMilliseconds() {
        AudioMixer mixer = mixer();
        assertEquals(0.7f, mixer.currentVolume(AudioBus.MUSIC), EPSILON);
        mixer.setBusVolume(AudioBus.MUSIC, 0.2f);
        // Halfway through the 50 ms fade.
        mixer.update(0.025f);
        assertEquals(0.45f, mixer.currentVolume(AudioBus.MUSIC), EPSILON);
        // The second half completes it.
        mixer.update(0.025f);
        assertEquals(0.2f, mixer.currentVolume(AudioBus.MUSIC), EPSILON);
    }

    @Test
    void busVolumeFadeCompletesInOneFiftyMillisecondStep() {
        AudioMixer mixer = mixer();
        mixer.setBusVolume(AudioBus.SFX, 0f);
        mixer.update(0.05f);
        assertEquals(0f, mixer.currentVolume(AudioBus.SFX), EPSILON);
    }

    @Test
    void voiceDucksMusicToSixtyPercent() {
        AudioMixer mixer = mixer();
        assertEquals(1f, mixer.duckFactor(), EPSILON);
        mixer.setVoiceActive(true);
        assertEquals(0.6f, mixer.duckFactor(), EPSILON);
        assertEquals(0.8f * 0.7f * 0.6f, mixer.effectiveVolume(AudioBus.MUSIC, 1f), EPSILON);
        // SFX is not ducked.
        assertEquals(0.8f * 0.9f, mixer.effectiveVolume(AudioBus.SFX, 1f), EPSILON);
    }

    @Test
    void duckingReleasesOverHalfASecond() {
        AudioMixer mixer = mixer();
        mixer.setVoiceActive(true);
        mixer.setVoiceActive(false);
        mixer.update(0.25f);
        assertEquals(0.8f, mixer.duckFactor(), EPSILON);
        mixer.update(0.25f);
        assertEquals(1f, mixer.duckFactor(), EPSILON);
    }

    @Test
    void maxSourcesIsThirtyTwo() {
        assertEquals(32, AudioMixer.MAX_SOURCES);
    }

    @Test
    void stealVictimIsQuietestThenFarthest() {
        AudioMixer.Voice loudNear = new AudioMixer.Voice(
                AudioBus.SFX, false, false, 0.9f, 1f);
        AudioMixer.Voice quietNear = new AudioMixer.Voice(
                AudioBus.SFX, false, false, 0.2f, 1f);
        AudioMixer.Voice quietFar = new AudioMixer.Voice(
                AudioBus.SFX, false, false, 0.2f, 20f);
        assertEquals(quietFar, AudioMixer.stealCandidate(
                List.of(loudNear, quietNear, quietFar)));
    }

    @Test
    void stealingNeverTakesLoopingMusicOrOnlyInstance() {
        AudioMixer.Voice looping = new AudioMixer.Voice(
                AudioBus.SFX, true, false, 0.1f, 50f);
        AudioMixer.Voice music = new AudioMixer.Voice(
                AudioBus.MUSIC, false, false, 0.1f, 50f);
        AudioMixer.Voice onlyInstance = new AudioMixer.Voice(
                AudioBus.SFX, false, true, 0.1f, 50f);
        assertNull(AudioMixer.stealCandidate(List.of(looping, music, onlyInstance)));
    }

    @Test
    void stealingTakesASecondInstanceOfAClip() {
        AudioMixer.Voice secondInstance = new AudioMixer.Voice(
                AudioBus.SFX, false, false, 0.1f, 5f);
        assertEquals(secondInstance, AudioMixer.stealCandidate(List.of(secondInstance)));
    }
}
