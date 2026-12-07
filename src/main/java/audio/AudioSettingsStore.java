package audio;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Persists {@link AudioSettings} in {@code config/user-settings.json}
 * under the {@code "audio"} key (Chapter 05 §5.8). Every change
 * applies immediately and persists on change — write-through,
 * debounced 500 ms so a slider drag does not write the file 60
 * times a second. The save merges into the existing user file,
 * preserving every other key; a corrupt file is a WARN and the
 * save is skipped, never a crash.
 */
public final class AudioSettingsStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(AudioSettingsStore.class);

    /** The write-through debounce (§5.8). */
    public static final long DEBOUNCE_MILLIS = 500;

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private AudioSettingsStore() {
    }

    /** Loads the audio settings from a user-settings file (defaults when absent or corrupt). */
    public static AudioSettings load(Path userSettingsPath) {
        AudioSettings settings = new AudioSettings();
        if (userSettingsPath == null || !Files.exists(userSettingsPath)) {
            return settings;
        }
        try {
            JsonNode root = MAPPER.readTree(userSettingsPath.toFile());
            JsonNode audio = root == null ? null : root.get("audio");
            if (audio == null || !audio.isObject()) {
                return settings;
            }
            settings.setMaster((float) audio.path("master").asDouble(AudioSettings.DEFAULT_MASTER));
            settings.setMusic((float) audio.path("music").asDouble(AudioSettings.DEFAULT_MUSIC));
            settings.setSfx((float) audio.path("sfx").asDouble(AudioSettings.DEFAULT_SFX));
            settings.setAmbient((float) audio.path("ambient").asDouble(AudioSettings.DEFAULT_AMBIENT));
            settings.setVoice((float) audio.path("voice").asDouble(AudioSettings.DEFAULT_VOICE));
            settings.setMuted(audio.path("muted").asBoolean(false));
            settings.setDoppler(audio.path("doppler").asBoolean(true));
        } catch (IOException e) {
            LOGGER.warn("Could not read audio settings from {} ({}); using defaults",
                    userSettingsPath, e.getMessage());
        }
        return settings;
    }

    /** Writes the audio settings into a user-settings file, preserving every other key. */
    public static void save(Path userSettingsPath, AudioSettings settings) throws IOException {
        ObjectNode root;
        if (Files.exists(userSettingsPath)) {
            JsonNode parsed = MAPPER.readTree(userSettingsPath.toFile());
            root = parsed != null && parsed.isObject() ? (ObjectNode) parsed : MAPPER.createObjectNode();
        } else {
            root = MAPPER.createObjectNode();
        }
        ObjectNode audio = MAPPER.createObjectNode();
        audio.put("master", settings.master());
        audio.put("music", settings.music());
        audio.put("sfx", settings.sfx());
        audio.put("ambient", settings.ambient());
        audio.put("voice", settings.voice());
        audio.put("muted", settings.muted());
        audio.put("doppler", settings.doppler());
        root.set("audio", audio);
        Files.createDirectories(userSettingsPath.toAbsolutePath().getParent());
        Files.writeString(userSettingsPath, MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(root));
    }
}
