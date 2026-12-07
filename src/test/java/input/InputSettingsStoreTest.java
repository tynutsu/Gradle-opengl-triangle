package input;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the input settings store (Chapter 06 §6.5,
 * Chapter 07 §7.6) — a save/load round-trip keeps every
 * value, other keys in the user file survive the save, a
 * missing file loads the defaults, and a corrupt file
 * loads the defaults instead of crashing.
 */
@Tag("unit")
public class InputSettingsStoreTest {

    @Test
    void saveAndLoadRoundTrip(@TempDir Path temp) throws Exception {
        Path file = temp.resolve("user-settings.json");
        InputSettings settings = new InputSettings();
        settings.setMouseSensitivity(1.8f);
        settings.setInvertY(true);
        settings.setDeadZone(0.25f);
        settings.setTriggerDeadZone(0.3f);
        settings.setResponseCurve(ResponseCurve.POWER_1_5);
        settings.setSprintToggle(true);
        settings.setActiveProfile("accessible");
        InputSettingsStore.save(file, settings);

        InputSettings loaded = InputSettingsStore.load(file);
        assertEquals(1.8f, loaded.mouseSensitivity(), 1e-6f);
        assertTrue(loaded.invertY());
        assertEquals(0.25f, loaded.deadZone(), 1e-6f);
        assertEquals(0.3f, loaded.triggerDeadZone(), 1e-6f);
        assertEquals(ResponseCurve.POWER_1_5, loaded.responseCurve());
        assertTrue(loaded.sprintToggle());
        assertEquals("accessible", loaded.activeProfile());
    }

    @Test
    void savePreservesOtherKeys(@TempDir Path temp) throws Exception {
        Path file = temp.resolve("user-settings.json");
        Files.writeString(file, "{\"audio\": {\"masterVolume\": 0.5}, \"window\": {\"width\": 800}}");
        InputSettings settings = new InputSettings();
        settings.setMouseSensitivity(1.5f);
        InputSettingsStore.save(file, settings);

        String text = Files.readString(file);
        assertTrue(text.contains("masterVolume"));
        assertTrue(text.contains("800"));
        assertEquals(1.5f, InputSettingsStore.load(file).mouseSensitivity(), 1e-6f);
    }

    @Test
    void missingFileLoadsDefaults(@TempDir Path temp) {
        InputSettings loaded = InputSettingsStore.load(temp.resolve("does-not-exist.json"));
        assertEquals(InputSettings.DEFAULT_SENSITIVITY, loaded.mouseSensitivity(), 1e-6f);
        assertEquals(InputSettings.DEFAULT_PROFILE, loaded.activeProfile());
    }

    @Test
    void corruptFileLoadsDefaults(@TempDir Path temp) throws Exception {
        Path file = temp.resolve("user-settings.json");
        Files.writeString(file, "{ this is not json");
        InputSettings loaded = InputSettingsStore.load(file);
        assertEquals(InputSettings.DEFAULT_SENSITIVITY, loaded.mouseSensitivity(), 1e-6f);
        assertEquals(InputSettings.DEFAULT_PROFILE, loaded.activeProfile());
    }
}
