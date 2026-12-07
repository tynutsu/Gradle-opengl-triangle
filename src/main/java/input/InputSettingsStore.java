package input;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Persists {@link InputSettings} in
 * {@code config/user-settings.json} under the
 * {@code "input"} key (Chapter 06 §6.5, Chapter 07 §7.6),
 * mirroring {@link audio.AudioSettingsStore}. The save
 * merges into the existing user file, preserving every
 * other key; a corrupt file is a WARN and the save is
 * skipped, never a crash.
 */
public final class InputSettingsStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(InputSettingsStore.class);

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private InputSettingsStore() {
    }

    /** Loads the input settings from a user-settings file (defaults when absent or corrupt). */
    public static InputSettings load(Path userSettingsPath) {
        InputSettings settings = new InputSettings();
        if (userSettingsPath == null || !Files.exists(userSettingsPath)) {
            return settings;
        }
        try {
            JsonNode root = MAPPER.readTree(userSettingsPath.toFile());
            JsonNode input = root == null ? null : root.get("input");
            if (input == null || !input.isObject()) {
                return settings;
            }
            settings.setMouseSensitivity((float) input.path("mouseSensitivity")
                    .asDouble(InputSettings.DEFAULT_SENSITIVITY));
            settings.setInvertY(input.path("invertY").asBoolean(false));
            settings.setDeadZone((float) input.path("deadZone")
                    .asDouble(InputSettings.DEFAULT_DEAD_ZONE));
            settings.setTriggerDeadZone((float) input.path("triggerDeadZone")
                    .asDouble(InputSettings.DEFAULT_TRIGGER_DEAD_ZONE));
            settings.setResponseCurve(ResponseCurve.byJsonName(
                    input.path("responseCurve").asText("linear")));
            settings.setSprintToggle(input.path("sprintToggle").asBoolean(false));
            settings.setActiveProfile(input.path("activeProfile").asText(InputSettings.DEFAULT_PROFILE));
        } catch (IOException e) {
            LOGGER.warn("Could not read input settings from {} ({}); using defaults",
                    userSettingsPath, e.getMessage());
        }
        return settings;
    }

    /** Writes the input settings into a user-settings file, preserving every other key. */
    public static void save(Path userSettingsPath, InputSettings settings) throws IOException {
        ObjectNode root;
        if (Files.exists(userSettingsPath)) {
            JsonNode parsed = MAPPER.readTree(userSettingsPath.toFile());
            root = parsed != null && parsed.isObject() ? (ObjectNode) parsed : MAPPER.createObjectNode();
        } else {
            root = MAPPER.createObjectNode();
        }
        ObjectNode input = MAPPER.createObjectNode();
        input.put("mouseSensitivity", settings.mouseSensitivity());
        input.put("invertY", settings.invertY());
        input.put("deadZone", settings.deadZone());
        input.put("triggerDeadZone", settings.triggerDeadZone());
        input.put("responseCurve", settings.responseCurve().jsonName());
        input.put("sprintToggle", settings.sprintToggle());
        input.put("activeProfile", settings.activeProfile());
        root.set("input", input);
        Files.createDirectories(userSettingsPath.toAbsolutePath().getParent());
        Files.writeString(userSettingsPath, MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(root));
    }
}
