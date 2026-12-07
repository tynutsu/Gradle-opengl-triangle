package input;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The profile store (Chapter 06 §6.6): profiles are files
 * in {@code config/input-profiles/*.json}. Each file holds
 * the bindings (the {@code "actions"} block, as in a
 * bindings file) and, optionally, a {@code "settings"}
 * block (dead zone, sensitivity, sprint toggle). A file
 * with bindings only — the shipped {@code left-handed.json}
 * — is a saved remap: it loads over the Default settings.
 *
 * <p>The active profile's name lives in user settings; the
 * manager applies a profile by swapping its action map and
 * settings in. Switching profiles applies immediately.
 */
public final class ProfileStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(ProfileStore.class);

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final Path directory;

    /** The store over a directory (created on first save when it does not exist). */
    public ProfileStore(Path directory) {
        this.directory = directory;
    }

    /** The directory profiles live in. */
    public Path directory() {
        return directory;
    }

    /** The profiles on disk, by file name (without {@code .json}). */
    public List<String> list() throws IOException {
        List<String> names = new ArrayList<>();
        if (!Files.exists(directory)) {
            return names;
        }
        try (var stream = Files.list(directory)) {
            stream.filter(path -> path.getFileName().toString().endsWith(".json"))
                    .map(path -> path.getFileName().toString().replaceAll("\\.json$", ""))
                    .sorted()
                    .forEach(names::add);
        }
        return names;
    }

    /** Loads a profile by name (its file name, or the profile name inside the file). */
    public InputProfile load(String name) throws IOException {
        Path path = profilePath(name);
        if (!Files.exists(path)) {
            throw new IOException("No profile '" + name + "' at " + path);
        }
        JsonNode root = MAPPER.readTree(path.toFile());
        if (root == null || !root.isObject()) {
            throw new IOException("Profile '" + name + "' is not a JSON object");
        }
        String profileName = root.path("profile").asText(name);
        ActionMap map = new ActionMap();
        map.loadFrom(root, path);
        map.setProfileName(profileName);
        InputSettings settings = new InputSettings();
        JsonNode settingsNode = root.get("settings");
        if (settingsNode != null && settingsNode.isObject()) {
            applySettings(settings, settingsNode, path);
        }
        return new InputProfile(profileName, map, settings);
    }

    /** Loads a bindings-only file as a remap over the Default settings (the left-handed case). */
    public InputProfile loadRemap(String name) throws IOException {
        InputProfile profile = load(name);
        // A remap file carries no settings block: the
        // Default settings stand, so the remap is only
        // bindings — exactly what §6.6 asks for.
        return profile;
    }

    /** Saves a profile (bindings + settings) to its file. */
    public void save(InputProfile profile) throws IOException {
        Path path = profilePath(profile.name());
        Files.createDirectories(directory);
        ObjectMapper mapper = MAPPER;
        com.fasterxml.jackson.databind.node.ObjectNode root = profile.actionMap().toJson();
        root.put("profile", profile.name());
        com.fasterxml.jackson.databind.node.ObjectNode settingsNode = mapper.createObjectNode();
        InputSettings settings = profile.settings();
        settingsNode.put("mouseSensitivity", settings.mouseSensitivity());
        settingsNode.put("invertY", settings.invertY());
        settingsNode.put("deadZone", settings.deadZone());
        settingsNode.put("triggerDeadZone", settings.triggerDeadZone());
        settingsNode.put("responseCurve", settings.responseCurve().jsonName());
        settingsNode.put("sprintToggle", settings.sprintToggle());
        root.set("settings", settingsNode);
        Path temp = path.resolveSibling(path.getFileName() + ".tmp");
        Files.writeString(temp, mapper.writerWithDefaultPrettyPrinter().writeValueAsString(root));
        Files.move(temp, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                java.nio.file.StandardCopyOption.ATOMIC_MOVE);
    }

    /** Deletes a profile's file (the shipped Default and Accessible profiles are not deletable). */
    public void delete(String name) throws IOException {
        if (InputProfile.DEFAULT_NAME.equals(name) || InputProfile.ACCESSIBLE_NAME.equals(name)) {
            throw new IOException("The shipped '" + name + "' profile cannot be deleted");
        }
        Files.deleteIfExists(profilePath(name));
    }

    /** Duplicates a profile under a new name. */
    public InputProfile duplicate(String name, String copyName) throws IOException {
        InputProfile source = load(name);
        InputProfile copy = new InputProfile(copyName, source.actionMap(), source.settings());
        copy.actionMap().setProfileName(copyName);
        save(copy);
        return copy;
    }

    /** The file for a profile name: the name lower-cased, spaces to hyphens, plus {@code .json}. */
    public Path profilePath(String name) {
        String file = name.toLowerCase(java.util.Locale.ROOT).replace(' ', '-') + ".json";
        return directory.resolve(file);
    }

    /** Applies a profile's settings block (clamped, with a WARN naming any clamped value). */
    static void applySettings(InputSettings settings, JsonNode node, Path path) {
        if (node.has("mouseSensitivity")) {
            float value = (float) node.path("mouseSensitivity").asDouble(InputSettings.DEFAULT_SENSITIVITY);
            settings.setMouseSensitivity(value);
            warnIfClamped("mouseSensitivity", value, settings.mouseSensitivity(), path);
        }
        if (node.has("invertY")) {
            settings.setInvertY(node.path("invertY").asBoolean(false));
        }
        if (node.has("deadZone")) {
            float value = (float) node.path("deadZone").asDouble(InputSettings.DEFAULT_DEAD_ZONE);
            settings.setDeadZone(value);
            warnIfClamped("deadZone", value, settings.deadZone(), path);
        }
        if (node.has("triggerDeadZone")) {
            float value = (float) node.path("triggerDeadZone").asDouble(InputSettings.DEFAULT_TRIGGER_DEAD_ZONE);
            settings.setTriggerDeadZone(value);
            warnIfClamped("triggerDeadZone", value, settings.triggerDeadZone(), path);
        }
        if (node.has("responseCurve")) {
            settings.setResponseCurve(ResponseCurve.byJsonName(node.path("responseCurve").asText("linear")));
        }
        if (node.has("sprintToggle")) {
            settings.setSprintToggle(node.path("sprintToggle").asBoolean(false));
        }
    }

    private static void warnIfClamped(String key, float value, float effective, Path path) {
        if (Float.compare(value, effective) != 0) {
            LOGGER.warn("Input setting '{}' in {} was {} (out of range); clamped to {}",
                    key, path, value, effective);
        }
    }
}
