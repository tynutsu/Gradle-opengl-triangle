package core;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: Config resolution rules, with no files on disk beyond
 * temporary ones. Fails if defaults, user overrides or the
 * corrupt-file fallback change behaviour.
 */
@Tag("unit")
public class ConfigTest {

    @TempDir
    Path temp;

    @Test
    void missingFilesMeanBuiltInDefaults() {
        Config config = Config.load(temp.resolve("engine.json"), temp.resolve("user-settings.json"));
        assertEquals(1280, config.windowWidth());
        assertEquals(720, config.windowHeight());
        assertEquals("Joy Application Tester", config.windowTitle());
        assertTrue(config.vsync());
        assertEquals("INFO", config.logLevel());
    }

    @Test
    void hotReloadDefaultsToOnAndCanBeTurnedOff() throws Exception {
        Config defaultsOnly = Config.load(temp.resolve("engine.json"), temp.resolve("user-settings.json"));
        assertTrue(defaultsOnly.hotReload(), "Hot reload is on by default (Chapter 13 §13.4)");

        Path user = write("user-settings.json", "{\"hotReload\": false}");
        Config off = Config.load(temp.resolve("engine.json"), user);
        assertEquals(false, off.hotReload(), "A shipped build turns hot reload off");
    }

    @Test
    void userFileWinsOverShippedDefaults() throws Exception {
        Path defaults = write("engine.json",
                "{\"windowWidth\": 800, \"windowHeight\": 600, \"logLevel\": \"INFO\"}");
        Path user = write("user-settings.json",
                "{\"windowWidth\": 1024, \"logLevel\": \"DEBUG\"}");
        Config config = Config.load(defaults, user);
        assertEquals(1024, config.windowWidth(), "User value wins");
        assertEquals(600, config.windowHeight(), "Shipped value stands when the user file is silent");
        assertEquals("DEBUG", config.logLevel());
    }

    @Test
    void corruptUserFileFallsBackToDefaultsWithoutThrowing() throws Exception {
        Path defaults = write("engine.json", "{\"windowWidth\": 800}");
        Path user = write("user-settings.json", "{ this is not json");
        Config config = Config.load(defaults, user);
        assertEquals(800, config.windowWidth(), "Shipped defaults survive a corrupt user file");
        assertEquals(720, config.windowHeight(), "Missing keys fall back to built-in defaults");
    }

    @Test
    void corruptDefaultsFileFallsBackToBuiltInDefaults() throws Exception {
        Path defaults = write("engine.json", "[1, 2, 3]");
        Config config = Config.load(defaults, temp.resolve("user-settings.json"));
        assertEquals(1280, config.windowWidth());
    }

    @Test
    void wrongTypeFallsBackToDefault() throws Exception {
        Path defaults = write("engine.json", "{\"windowWidth\": \"wide\"}");
        Config config = Config.load(defaults, temp.resolve("user-settings.json"));
        assertEquals(1280, config.windowWidth());
    }

    @Test
    void genericGetReturnsStoredValueOrFallback() throws Exception {
        Path defaults = write("engine.json", "{\"customKey\": 42}");
        Config config = Config.load(defaults, temp.resolve("user-settings.json"));
        assertEquals(42, config.get("customKey", 0));
        assertEquals(7, config.get("absentKey", 7));
    }

    private Path write(String name, String json) throws Exception {
        Path path = temp.resolve(name);
        Files.writeString(path, json);
        return path;
    }
}
