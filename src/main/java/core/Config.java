package core;

import audio.AudioSettings;
import input.InputSettings;
import input.ResponseCurve;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

/**
 * Engine configuration: the smallest form of the system every later
 * phase will use (Chapter 01 §1.2.6).
 *
 * <p>Two JSON files, both in {@code config/} at the project root:</p>
 * <ul>
 *   <li>{@code config/engine.json} — shipped defaults, committed.</li>
 *   <li>{@code config/user-settings.json} — generated on first run,
 *       git-ignored, overrides the shipped defaults.</li>
 * </ul>
 *
 * <p>Resolution rule: the user file wins over the shipped defaults; a
 * missing file means defaults; a corrupt file means defaults plus a
 * {@code WARN} naming the file, the parse error and the fallback —
 * never a crash on first run. Unknown keys are ignored, so a newer
 * settings file still loads on an older build.</p>
 */
public final class Config {

    private static final Logger LOGGER = LoggerFactory.getLogger(Config.class);

    public static final Path DEFAULTS_PATH = Paths.get("config", "engine.json");
    public static final Path USER_PATH = Paths.get("config", "user-settings.json");

    public static final int DEFAULT_WINDOW_WIDTH = 1280;
    public static final int DEFAULT_WINDOW_HEIGHT = 720;
    public static final String DEFAULT_WINDOW_TITLE = "Joy Application Tester";
    public static final boolean DEFAULT_VSYNC = true;
    public static final String DEFAULT_LOG_LEVEL = "INFO";
    /** Chapter 13 §13.4: hot reload is on in development, off in a shipped build. */
    public static final boolean DEFAULT_HOT_RELOAD = true;
    /** Chapter 04 §4.5: the editor autosaves a dirty scene every 5 minutes (0 disables it). */
    public static final int DEFAULT_EDITOR_AUTOSAVE_MINUTES = 5;

    private final Map<String, Object> values;

    private Config(Map<String, Object> values) {
        this.values = values;
    }

    /**
     * Loads the shipped defaults and the user overrides. A missing file
     * contributes nothing; a corrupt file is logged at WARN and its
     * contents are ignored, so loading never throws for bad user data.
     */
    public static Config load(Path defaultsPath, Path userPath) {
        Map<String, Object> merged = new HashMap<>();
        merged.putAll(loadFileOrEmpty(defaultsPath, "shipped defaults"));
        merged.putAll(loadFileOrEmpty(userPath, "user settings"));
        return new Config(merged);
    }

    /**
     * Loads from the standard locations ({@code config/engine.json} and
     * {@code config/user-settings.json} under the working directory). If
     * the user file does not exist yet, it is generated with the
     * effective values, so the user can see and edit it; if the shipped
     * defaults are absent too (e.g. running from another directory),
     * the built-in defaults apply and nothing is written.
     */
    public static Config loadDefault() {
        Config config = load(DEFAULTS_PATH, USER_PATH);
        if (!Files.exists(USER_PATH) && Files.exists(DEFAULTS_PATH)) {
            try {
                Files.createDirectories(USER_PATH.getParent());
                Files.writeString(USER_PATH, config.toJson());
                LOGGER.info("Generated {} with the current settings", USER_PATH);
            } catch (IOException e) {
                LOGGER.warn("Could not generate {}: {}", USER_PATH, e.getMessage());
            }
        }
        return config;
    }

    public int windowWidth() {
        return intValue("windowWidth", DEFAULT_WINDOW_WIDTH);
    }

    public int windowHeight() {
        return intValue("windowHeight", DEFAULT_WINDOW_HEIGHT);
    }

    public String windowTitle() {
        return stringValue("windowTitle", DEFAULT_WINDOW_TITLE);
    }

    public boolean vsync() {
        return booleanValue("vsync", DEFAULT_VSYNC);
    }

    public String logLevel() {
        return stringValue("logLevel", DEFAULT_LOG_LEVEL);
    }

    /** Whether the asset watcher runs (Chapter 13 §13.4): on in development, off in release. */
    public boolean hotReload() {
        return booleanValue("hotReload", DEFAULT_HOT_RELOAD);
    }

    /** How often, in minutes, the editor autosaves a dirty scene (Chapter 04 §4.5). */
    public int editorAutosaveMinutes() {
        return intValue("editorAutosaveMinutes", DEFAULT_EDITOR_AUTOSAVE_MINUTES);
    }

    /**
     * The audio settings from the {@code "audio"} block
     * (Chapter 05 §5.8), merged over the §5.8 defaults. A
     * missing or malformed block means defaults — never a
     * crash on first run.
     */
    @SuppressWarnings("unchecked")
    public AudioSettings audioSettings() {
        AudioSettings settings = new AudioSettings();
        Object audio = values.get("audio");
        if (!(audio instanceof Map<?, ?> block)) {
            return settings;
        }
        settings.setMaster(floatValue(block, "master", AudioSettings.DEFAULT_MASTER));
        settings.setMusic(floatValue(block, "music", AudioSettings.DEFAULT_MUSIC));
        settings.setSfx(floatValue(block, "sfx", AudioSettings.DEFAULT_SFX));
        settings.setAmbient(floatValue(block, "ambient", AudioSettings.DEFAULT_AMBIENT));
        settings.setVoice(floatValue(block, "voice", AudioSettings.DEFAULT_VOICE));
        Object muted = block.get("muted");
        if (muted instanceof Boolean flag) {
            settings.setMuted(flag);
        }
        Object doppler = block.get("doppler");
        if (doppler instanceof Boolean flag) {
            settings.setDoppler(flag);
        }
        return settings;
    }

    /**
     * The input settings from the {@code "input"} block
     * (Chapter 06 §6.5, Chapter 07 §7.6), merged over the
     * §6.5 defaults. Out-of-range values are clamped with a
     * WARN naming the key, the value and the clamp; a
     * missing or malformed block means defaults — never a
     * crash on first run.
     */
    @SuppressWarnings("unchecked")
    public InputSettings inputSettings() {
        InputSettings settings = new InputSettings();
        Object input = values.get("input");
        if (!(input instanceof Map<?, ?> block)) {
            return settings;
        }
        if (block.get("mouseSensitivity") instanceof Number number) {
            float value = number.floatValue();
            settings.setMouseSensitivity(value);
            warnIfClamped("input.mouseSensitivity", value, settings.mouseSensitivity());
        }
        if (block.get("invertY") instanceof Boolean flag) {
            settings.setInvertY(flag);
        }
        if (block.get("deadZone") instanceof Number number) {
            float value = number.floatValue();
            settings.setDeadZone(value);
            warnIfClamped("input.deadZone", value, settings.deadZone());
        }
        if (block.get("triggerDeadZone") instanceof Number number) {
            float value = number.floatValue();
            settings.setTriggerDeadZone(value);
            warnIfClamped("input.triggerDeadZone", value, settings.triggerDeadZone());
        }
        if (block.get("responseCurve") instanceof String name) {
            settings.setResponseCurve(ResponseCurve.byJsonName(name));
        }
        if (block.get("sprintToggle") instanceof Boolean flag) {
            settings.setSprintToggle(flag);
        }
        if (block.get("activeProfile") instanceof String name) {
            settings.setActiveProfile(name);
        }
        return settings;
    }

    private void warnIfClamped(String key, float value, float effective) {
        if (Float.compare(value, effective) != 0) {
            LOGGER.warn("Setting '{}' was {} (out of range); clamped to {}", key, value, effective);
        }
    }

    private static float floatValue(Map<?, ?> block, String key, float fallback) {
        Object value = block.get(key);
        return value instanceof Number number ? number.floatValue() : fallback;
    }

    /** Generic lookup: the stored value, or {@code fallback} if the key is absent or the wrong type. */
    @SuppressWarnings("unchecked")
    public <T> T get(String key, T fallback) {
        Object value = values.get(key);
        if (value == null || (fallback != null && !fallback.getClass().isInstance(value))) {
            return fallback;
        }
        return (T) value;
    }

    private static Map<String, Object> loadFileOrEmpty(Path path, String what) {
        try {
            return JsonConfigLoader.load(path);
        } catch (IOException e) {
            LOGGER.warn("Corrupt {} file {} ({}); falling back to defaults",
                    what, path, e.getMessage());
            return Map.of();
        }
    }

    private int intValue(String key, int fallback) {
        Object value = values.get(key);
        return value instanceof Number number ? number.intValue() : fallback;
    }

    private String stringValue(String key, String fallback) {
        Object value = values.get(key);
        return value instanceof String text ? text : fallback;
    }

    private boolean booleanValue(String key, boolean fallback) {
        Object value = values.get(key);
        return value instanceof Boolean flag ? flag : fallback;
    }

    /** The effective settings as JSON, for generating the user file on first run. */
    private String toJson() {
        AudioSettings audio = audioSettings();
        InputSettings input = inputSettings();
        return """
                {
                  "windowWidth": %d,
                  "windowHeight": %d,
                  "windowTitle": "%s",
                  "vsync": %b,
                  "logLevel": "%s",
                  "hotReload": %b,
                  "audio": {
                    "master": %s,
                    "music": %s,
                    "sfx": %s,
                    "ambient": %s,
                    "voice": %s,
                    "muted": %b,
                    "doppler": %b
                  },
                  "input": {
                    "mouseSensitivity": %s,
                    "invertY": %b,
                    "deadZone": %s,
                    "triggerDeadZone": %s,
                    "responseCurve": "%s",
                    "sprintToggle": %b,
                    "activeProfile": "%s"
                  }
                }
                """.formatted(windowWidth(), windowHeight(), windowTitle(), vsync(), logLevel(), hotReload(),
                audio.master(), audio.music(), audio.sfx(), audio.ambient(), audio.voice(),
                audio.muted(), audio.doppler(),
                input.mouseSensitivity(), input.invertY(), input.deadZone(), input.triggerDeadZone(),
                input.responseCurve().jsonName(), input.sprintToggle(), input.activeProfile());
    }
}
