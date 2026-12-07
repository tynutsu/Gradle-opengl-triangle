package input;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE;

/**
 * Unit layer: the shared input setup (Chapter 06 §6.3,
 * §6.6) — the game and the editor build the same manager
 * from the same config directory. The default map loads
 * when no profile is named; a named profile overrides the
 * bindings and the settings; a profile that cannot load
 * falls back to the default map instead of crashing.
 */
@Tag("unit")
public class InputSetupTest {

    private static Path configDir(Path temp) throws Exception {
        Path config = temp.resolve("config");
        Files.createDirectories(config);
        Files.copy(Paths.get("config", "default-bindings.json"),
                config.resolve("default-bindings.json"));
        Files.copy(Paths.get("config", "input-calibration.json"),
                config.resolve("input-calibration.json"));
        return config;
    }

    @Test
    void defaultMapLoadsWhenNoProfileIsNamed(@TempDir Path temp) throws Exception {
        Path config = configDir(temp);
        InputManager manager = InputSetup.create(new FakeInputSource(), config, new InputSettings());
        assertEquals("Space", manager.actionMap().describe(InputAction.JUMP, KeyNameProviders.qwerty()));
        assertEquals(InputSettings.DEFAULT_DEAD_ZONE, manager.settings().deadZone(), 1e-6f);
    }

    @Test
    void namedProfileOverridesBindingsAndSettings(@TempDir Path temp) throws Exception {
        Path config = configDir(temp);
        Path profiles = config.resolve("input-profiles");
        Files.createDirectories(profiles);
        Files.writeString(profiles.resolve("custom.json"), """
                {
                  "format": "engine-bindings",
                  "formatVersion": 1,
                  "profile": "custom",
                  "settings": {"mouseSensitivity": 2.0, "deadZone": 0.3, "invertY": true},
                  "actions": {
                    "jump": {
                      "primary": {"type": "key", "code": "J"}
                    }
                  }
                }
                """);
        InputSettings settings = new InputSettings();
        settings.setActiveProfile("custom");
        InputManager manager = InputSetup.create(new FakeInputSource(), config, settings);
        assertEquals("J", manager.actionMap().describe(InputAction.JUMP, KeyNameProviders.qwerty()));
        assertEquals(2.0f, manager.settings().mouseSensitivity(), 1e-6f);
        assertEquals(0.3f, manager.settings().deadZone(), 1e-6f);
        assertTrue(manager.settings().invertY());
        // The profile name survives the apply (copyFrom keeps it).
        assertEquals("custom", manager.settings().activeProfile());
    }

    @Test
    void missingProfileFallsBackToTheDefaultMap(@TempDir Path temp) throws Exception {
        Path config = configDir(temp);
        InputSettings settings = new InputSettings();
        settings.setActiveProfile("no-such-profile");
        InputManager manager = InputSetup.create(new FakeInputSource(), config, settings);
        assertEquals("Space", manager.actionMap().describe(InputAction.JUMP, KeyNameProviders.qwerty()));
        // The jump binding is the default one, so the key still works.
        FakeInputSource source = new FakeInputSource();
        InputManager live = new InputManager(source,
                manager.actionMap(), manager.settings(),
                new CalibrationStore(config.resolve("input-calibration.json")),
                KeyNameProviders.qwerty());
        source.pressKey(GLFW_KEY_SPACE);
        live.update(1 / 60f);
        assertTrue(live.wasPressed(InputAction.JUMP));
    }
}
