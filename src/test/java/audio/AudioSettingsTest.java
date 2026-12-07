package audio;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the volume law and the bus hierarchy
 * (Chapter 05 §5.10). A slider is squared on the way to a
 * linear gain — slider 50% is 0.25 linear, never 0.5 — and
 * the buses multiply down the hierarchy: master 0.5 × music
 * 0.5 is 0.25 effective.
 */
@Tag("unit")
public class AudioSettingsTest {

    private static final float EPSILON = 1e-6f;

    @Test
    void sliderFiftyPercentIsQuarterLinear() {
        assertEquals(0.25f, AudioSettings.sliderToLinear(0.5f), EPSILON);
    }

    @Test
    void sliderEndsAreExact() {
        assertEquals(0f, AudioSettings.sliderToLinear(0f), EPSILON);
        assertEquals(1f, AudioSettings.sliderToLinear(1f), EPSILON);
    }

    @Test
    void sliderToLinearAndBackRoundTrips() {
        for (float slider : new float[]{0f, 0.25f, 0.5f, 0.75f, 1f}) {
            assertEquals(slider, AudioSettings.linearToSlider(
                    AudioSettings.sliderToLinear(slider)), 1e-5f);
        }
    }

    @Test
    void busHierarchyMultiplies() {
        AudioSettings settings = new AudioSettings(0.5f, 0.5f, 1f, 1f, 1f, false, true);
        AudioMixer mixer = new AudioMixer(settings);
        assertEquals(0.25f, mixer.effectiveVolume(AudioBus.MUSIC, 1f), EPSILON);
        assertEquals(0.5f, mixer.effectiveVolume(AudioBus.SFX, 1f), EPSILON);
    }

    @Test
    void masterZeroSilencesEveryBus() {
        AudioSettings settings = new AudioSettings(0f, 1f, 1f, 1f, 1f, false, true);
        AudioMixer mixer = new AudioMixer(settings);
        for (AudioBus bus : AudioBus.values()) {
            assertEquals(0f, mixer.effectiveVolume(bus, 1f), EPSILON);
        }
    }

    @Test
    void mutedSilencesEveryBusButKeepsVolumes() {
        AudioSettings settings = new AudioSettings(0.8f, 0.7f, 0.9f, 0.7f, 1f, true, true);
        AudioMixer mixer = new AudioMixer(settings);
        for (AudioBus bus : AudioBus.values()) {
            assertEquals(0f, mixer.effectiveVolume(bus, 1f), EPSILON);
        }
        assertEquals(0.8f, settings.master(), EPSILON);
        assertEquals(0.7f, settings.music(), EPSILON);
    }

    @Test
    void volumesClampToZeroOne() {
        assertEquals(0f, AudioSettings.clamp(-0.5f), EPSILON);
        assertEquals(1f, AudioSettings.clamp(1.5f), EPSILON);
        assertEquals(0.5f, AudioSettings.clamp(0.5f), EPSILON);
    }

    @Test
    void defaultsMatchChapterFiveEight() {
        AudioSettings settings = new AudioSettings();
        assertEquals(0.8f, settings.master(), EPSILON);
        assertEquals(0.7f, settings.music(), EPSILON);
        assertEquals(0.9f, settings.sfx(), EPSILON);
        assertEquals(0.7f, settings.ambient(), EPSILON);
        assertEquals(1.0f, settings.voice(), EPSILON);
        assertFalse(settings.muted());
        assertTrue(settings.doppler());
    }

    @Test
    void linearToDb() {
        assertEquals(0f, AudioSettings.linearToDb(1f), EPSILON);
        assertEquals(-6.02f, AudioSettings.linearToDb(0.5f), 0.01f);
        assertTrue(Float.isInfinite(AudioSettings.linearToDb(0f)));
    }

    @Test
    void settingsStoreRoundTripsAndPreservesOtherKeys(@TempDir Path temp) throws Exception {
        Path user = temp.resolve("user-settings.json");
        Files.writeString(user, "{\"windowWidth\": 800}");
        AudioSettings settings = new AudioSettings(0.5f, 0.4f, 0.3f, 0.2f, 0.1f, true, false);
        AudioSettingsStore.save(user, settings);
        AudioSettings loaded = AudioSettingsStore.load(user);
        assertEquals(0.5f, loaded.master(), EPSILON);
        assertEquals(0.4f, loaded.music(), EPSILON);
        assertEquals(0.3f, loaded.sfx(), EPSILON);
        assertEquals(0.2f, loaded.ambient(), EPSILON);
        assertEquals(0.1f, loaded.voice(), EPSILON);
        assertTrue(loaded.muted());
        assertFalse(loaded.doppler());
        assertTrue(Files.readString(user).contains("\"windowWidth\" : 800"));
    }

    @Test
    void settingsStoreLoadDefaultsWhenAbsent(@TempDir Path temp) {
        AudioSettings loaded = AudioSettingsStore.load(temp.resolve("missing.json"));
        assertEquals(0.8f, loaded.master(), EPSILON);
        assertFalse(loaded.muted());
    }
}
