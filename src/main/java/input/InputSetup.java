package input;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;

/**
 * The shared setup (Chapter 06 §6.3, §6.6): one place
 * builds an {@link InputManager} from a config directory,
 * so the game and the editor load the same bindings. The
 * default map comes from {@code config/default-bindings.json};
 * the active profile (named in user settings) overrides it
 * when it loads — a profile that fails to load is a WARN
 * and the default map stands, never a crash on first run.
 * Calibrations come from {@code config/input-calibration.json}.
 */
public final class InputSetup {

    private static final Logger LOGGER = LoggerFactory.getLogger(InputSetup.class);

    private InputSetup() {
    }

    /** Builds the input manager over a source, from a config directory and user settings. */
    public static InputManager create(InputSource source, Path configDir, InputSettings settings) {
        ActionMap map = ActionMap.load(configDir.resolve("default-bindings.json"));
        try {
            InputProfile profile = new ProfileStore(configDir.resolve("input-profiles"))
                    .load(settings.activeProfile());
            map = profile.actionMap();
            settings.copyFrom(profile.settings());
            LOGGER.info("Input profile '{}' loaded", profile.name());
        } catch (IOException e) {
            LOGGER.warn("Could not load input profile '{}' ({}); using the default bindings",
                    settings.activeProfile(), e.getMessage());
        }
        CalibrationStore calibrations = new CalibrationStore(configDir.resolve("input-calibration.json"));
        InputManager manager = new InputManager(source, map, settings, calibrations, KeyNameProviders.glfw());
        manager.setTextInputActive(false);
        return manager;
    }
}
