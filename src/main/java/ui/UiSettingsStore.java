package ui;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Persists the Chapter 08 UI preferences in
 * {@code config/user-settings.json} under the {@code "ui"}
 * key, following the {@link audio.AudioSettingsStore}
 * pattern: the language and the demo level's best time. The
 * save merges into the existing user file, preserving every
 * other key; a corrupt file is a WARN and the save is
 * skipped, never a crash.
 */
public final class UiSettingsStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(UiSettingsStore.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** The UI preferences: language tag and best level time. */
    public record UiSettings(String language, float bestTimeSeconds) {
        /** Defaults: English, no best time yet. */
        public UiSettings() {
            this(I18n.ENGLISH, GameSession.NO_BEST_TIME);
        }
    }

    private UiSettingsStore() {
    }

    /** Loads the UI settings from a user-settings file (defaults when absent or corrupt). */
    public static UiSettings load(Path userSettingsPath) {
        UiSettings settings = new UiSettings();
        if (userSettingsPath == null || !Files.exists(userSettingsPath)) {
            return settings;
        }
        try {
            JsonNode root = MAPPER.readTree(userSettingsPath.toFile());
            JsonNode ui = root == null ? null : root.get("ui");
            if (ui == null || !ui.isObject()) {
                return settings;
            }
            String language = ui.path("language").asText(I18n.ENGLISH);
            float bestTime = (float) ui.path("bestTimeSeconds").asDouble(GameSession.NO_BEST_TIME);
            return new UiSettings(language, bestTime);
        } catch (IOException e) {
            LOGGER.warn("Could not read UI settings from {} ({}); using defaults",
                    userSettingsPath, e.getMessage());
            return settings;
        }
    }

    /** Writes the UI settings into a user-settings file, preserving every other key. */
    public static void save(Path userSettingsPath, UiSettings settings) throws IOException {
        ObjectNode root;
        if (Files.exists(userSettingsPath)) {
            JsonNode parsed = MAPPER.readTree(userSettingsPath.toFile());
            root = parsed != null && parsed.isObject() ? (ObjectNode) parsed : MAPPER.createObjectNode();
        } else {
            root = MAPPER.createObjectNode();
        }
        ObjectNode ui = MAPPER.createObjectNode();
        ui.put("language", settings.language());
        ui.put("bestTimeSeconds", settings.bestTimeSeconds());
        root.set("ui", ui);
        Files.createDirectories(userSettingsPath.toAbsolutePath().getParent());
        Files.writeString(userSettingsPath, MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(root));
    }
}
