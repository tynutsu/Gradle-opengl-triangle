package core;

import audio.AudioSettings;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the audio block in config (Chapter 05 §5.8).
 * Missing files mean the §5.8 defaults; a user file can
 * override individual buses; a malformed audio block means
 * defaults, never a failed start.
 */
@Tag("unit")
public class ConfigAudioTest {

    private static final float EPSILON = 1e-6f;

    @TempDir
    Path temp;

    @Test
    void missingFilesMeanAudioDefaults() {
        Config config = Config.load(temp.resolve("engine.json"), temp.resolve("user-settings.json"));
        AudioSettings audio = config.audioSettings();
        assertEquals(0.8f, audio.master(), EPSILON);
        assertEquals(0.7f, audio.music(), EPSILON);
        assertEquals(0.9f, audio.sfx(), EPSILON);
        assertEquals(0.7f, audio.ambient(), EPSILON);
        assertEquals(1.0f, audio.voice(), EPSILON);
        assertFalse(audio.muted());
        assertTrue(audio.doppler());
    }

    @Test
    void userFileOverridesIndividualBuses() throws Exception {
        Path defaults = temp.resolve("engine.json");
        Files.writeString(defaults, "{}");
        Path user = temp.resolve("user-settings.json");
        Files.writeString(user, "{\"audio\": {\"music\": 0.3, \"muted\": true}}");
        Config config = Config.load(defaults, user);
        AudioSettings audio = config.audioSettings();
        assertEquals(0.3f, audio.music(), EPSILON);
        assertTrue(audio.muted());
        assertEquals(0.8f, audio.master(), EPSILON);
    }

    @Test
    void shippedEngineJsonHasAudioDefaults() {
        Config config = Config.loadDefault();
        AudioSettings audio = config.audioSettings();
        assertEquals(0.8f, audio.master(), EPSILON);
        assertEquals(0.7f, audio.music(), EPSILON);
        assertEquals(0.9f, audio.sfx(), EPSILON);
        assertEquals(0.7f, audio.ambient(), EPSILON);
        assertEquals(1.0f, audio.voice(), EPSILON);
    }

    @Test
    void malformedAudioBlockMeansDefaults() throws Exception {
        Path defaults = temp.resolve("engine.json");
        Files.writeString(defaults, "{\"audio\": \"loud\"}");
        Path user = temp.resolve("user-settings.json");
        Files.writeString(user, "{}");
        Config config = Config.load(defaults, user);
        assertEquals(0.8f, config.audioSettings().master(), EPSILON);
    }
}
