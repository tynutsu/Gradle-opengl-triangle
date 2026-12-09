package ui;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit layer: the UI settings store — language + best time
 * round-trip through the user file, preserving other keys,
 * and defaulting on a missing or corrupt file.
 */
@Tag("unit")
class UiSettingsStoreTest {

    @Test
    void roundTrip(@TempDir Path temp) throws Exception {
        Path userSettings = temp.resolve("user-settings.json");
        Files.writeString(userSettings, "{\"video\": {\"width\": 1280}}");
        UiSettingsStore.save(userSettings,
                new UiSettingsStore.UiSettings("ro", 65.2f));
        UiSettingsStore.UiSettings loaded = UiSettingsStore.load(userSettings);
        assertEquals("ro", loaded.language());
        assertEquals(65.2f, loaded.bestTimeSeconds(), 0.001f);
        // The other keys survived the merge.
        assertEquals(true, Files.readString(userSettings).contains("\"video\""));
    }

    @Test
    void missingFileLoadsDefaults(@TempDir Path temp) {
        UiSettingsStore.UiSettings loaded =
                UiSettingsStore.load(temp.resolve("no-such-file.json"));
        assertEquals("en", loaded.language());
        assertEquals(GameSession.NO_BEST_TIME, loaded.bestTimeSeconds(), 0.001f);
    }

    @Test
    void corruptFileLoadsDefaults(@TempDir Path temp) throws Exception {
        Path userSettings = temp.resolve("user-settings.json");
        Files.writeString(userSettings, "{ broken");
        UiSettingsStore.UiSettings loaded = UiSettingsStore.load(userSettings);
        assertEquals("en", loaded.language());
        assertEquals(GameSession.NO_BEST_TIME, loaded.bestTimeSeconds(), 0.001f);
    }

    @Test
    void defaults() {
        UiSettingsStore.UiSettings defaults = new UiSettingsStore.UiSettings();
        assertEquals("en", defaults.language());
        assertEquals(GameSession.NO_BEST_TIME, defaults.bestTimeSeconds(), 0.001f);
    }
}
