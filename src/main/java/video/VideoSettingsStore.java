package video;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import video.VideoSettings.DisplayMode;
import video.VideoSettings.TextureQuality;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;

/**
 * Persists {@link VideoSettings} in
 * {@code config/user-settings.json} under the {@code "video"}
 * key (Chapter 07 §7.6), mirroring
 * {@link audio.AudioSettingsStore} and
 * {@link input.InputSettingsStore}. The save merges into the
 * existing user file, preserving every other key; a corrupt
 * file is a WARN and the save is skipped, never a crash.
 *
 * <p>Validation (§7.6): unknown keys are WARNed and ignored;
 * out-of-range values are clamped with a WARN naming the key,
 * the value and the clamp; a value of the wrong type falls
 * the whole {@code "video"} section back to defaults with a
 * WARN. The file carries {@code "settingsVersion": 1}: when
 * the engine adds a setting in a later phase, the loader
 * fills in the new key's default and bumps the version on the
 * next save; when it meets a newer version than it
 * understands, it loads what it recognises and warns — it
 * never deletes the file.</p>
 *
 * <p>Saves are atomic (temp file + rename, §7.6). The
 * display-mode safety net (§7.4) lives here too: a pending
 * display-mode change writes the previous settings to
 * {@code config/user-settings.json.bak} and marks the new
 * mode unconfirmed; {@link #recoverUnconfirmedDisplayMode}
 * restores the backup on the next start when the mode was
 * never confirmed (the user did nothing, or the game
 * crashed).</p>
 */
public final class VideoSettingsStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(VideoSettingsStore.class);

    /** The settings file version this build understands (§7.6). */
    public static final int CURRENT_VERSION = 1;

    /** The backup the display-mode safety net (§7.4) writes before a mode change. */
    public static final String BACKUP_SUFFIX = ".bak";

    /** Top-level key recording whether the display mode in the file was confirmed (§7.4). */
    public static final String DISPLAY_MODE_CONFIRMED_KEY = "displayModeConfirmed";

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final Set<String> KNOWN_KEYS = Set.of(
            "width", "height", "displayMode", "vsync", "fpsCap",
            "msaaSamples", "fxaa", "brightness", "fieldOfView",
            "renderScale", "bloom", "shadows", "shadowMapSize",
            "textureQuality", "viewDistance", "fogDensity");

    private VideoSettingsStore() {
    }

    /** Loads the video settings from a user-settings file (defaults when absent or corrupt). */
    public static VideoSettings load(Path userSettingsPath) {
        VideoSettings settings = new VideoSettings();
        if (userSettingsPath == null || !Files.exists(userSettingsPath)) {
            return settings;
        }
        try {
            JsonNode root = MAPPER.readTree(userSettingsPath.toFile());
            if (root == null || !root.isObject()) {
                LOGGER.warn("Video settings in {} are not a JSON object; using defaults", userSettingsPath);
                return settings;
            }
            checkVersion(root, userSettingsPath);
            JsonNode video = root.get("video");
            if (video == null || video.isNull()) {
                return settings;
            }
            if (!video.isObject()) {
                LOGGER.warn("Video settings in {} are not an object ({}); using defaults",
                        userSettingsPath, nodeKind(video));
                return settings;
            }
            return fromVideoNode(video, userSettingsPath);
        } catch (IOException e) {
            LOGGER.warn("Could not read video settings from {} ({}); using defaults",
                    userSettingsPath, e.getMessage());
            return settings;
        }
    }

    /** Whether the display mode in the file was confirmed (a missing flag means confirmed). */
    public static boolean isDisplayModeConfirmed(Path userSettingsPath) {
        if (userSettingsPath == null || !Files.exists(userSettingsPath)) {
            return true;
        }
        try {
            JsonNode root = MAPPER.readTree(userSettingsPath.toFile());
            return root == null || !root.isObject()
                    || root.path(DISPLAY_MODE_CONFIRMED_KEY).asBoolean(true);
        } catch (IOException e) {
            return true;
        }
    }

    /**
     * The §7.4 crash safety net: when a backup exists and the
     * display mode in the main file was never confirmed, the
     * backup is restored over the main file (atomically) and
     * deleted. Returns true when a restore happened.
     */
    public static boolean recoverUnconfirmedDisplayMode(Path userSettingsPath) {
        if (userSettingsPath == null) {
            return false;
        }
        Path backup = backupPath(userSettingsPath);
        if (!Files.exists(backup) || isDisplayModeConfirmed(userSettingsPath)) {
            return false;
        }
        try {
            atomicReplace(userSettingsPath, backup);
            Files.deleteIfExists(backup);
            LOGGER.warn("Display mode in {} was never confirmed; restored the previous settings from {}",
                    userSettingsPath, backup);
            return true;
        } catch (IOException e) {
            LOGGER.warn("Could not restore the display-mode backup {} ({}); continuing with the current settings",
                    backup, e.getMessage());
            return false;
        }
    }

    /** The backup path for a user-settings file (§7.4). */
    public static Path backupPath(Path userSettingsPath) {
        return userSettingsPath.resolveSibling(
                userSettingsPath.getFileName().toString() + BACKUP_SUFFIX);
    }

    /** Writes the video settings into a user-settings file, preserving every other key. */
    public static void save(Path userSettingsPath, VideoSettings settings) throws IOException {
        save(userSettingsPath, settings, true);
    }

    /**
     * Writes the video settings, recording whether the display
     * mode in the file was confirmed (§7.4). A pending
     * display-mode change saves with {@code false}; confirming
     * it saves with {@code true} and deletes the backup.
     */
    public static void save(Path userSettingsPath, VideoSettings settings,
                            boolean displayModeConfirmed) throws IOException {
        ObjectNode root = readRootOrNew(userSettingsPath);
        root.set("video", toVideoNode(settings));
        root.put("settingsVersion", CURRENT_VERSION);
        root.put(DISPLAY_MODE_CONFIRMED_KEY, displayModeConfirmed);
        writeAtomically(userSettingsPath, root);
    }

    /** Writes a whole user-settings file (all sections) atomically, for the display-mode backup. */
    public static void copyBackup(Path userSettingsPath) throws IOException {
        Path backup = backupPath(userSettingsPath);
        Files.createDirectories(userSettingsPath.toAbsolutePath().getParent());
        Files.copy(userSettingsPath, backup, StandardCopyOption.REPLACE_EXISTING);
    }

    private static VideoSettings fromVideoNode(JsonNode video, Path userSettingsPath) {
        // Wrong types fall the whole section back to defaults
        // with a WARN (§7.6) — a video block that lies about
        // one value cannot be trusted about the rest.
        if (!isIntegral(video.get("width")) && video.has("width")
                || !isIntegral(video.get("height")) && video.has("height")
                || !isIntegral(video.get("fpsCap")) && video.has("fpsCap")
                || !isIntegral(video.get("msaaSamples")) && video.has("msaaSamples")
                || !isIntegral(video.get("shadowMapSize")) && video.has("shadowMapSize")
                || !isIntegral(video.get("viewDistance")) && video.has("viewDistance")
                || !isNumber(video.get("brightness")) && video.has("brightness")
                || !isNumber(video.get("fieldOfView")) && video.has("fieldOfView")
                || !isNumber(video.get("renderScale")) && video.has("renderScale")
                || !isNumber(video.get("fogDensity")) && video.has("fogDensity")
                || !isBoolean(video.get("vsync")) && video.has("vsync")
                || !isBoolean(video.get("fxaa")) && video.has("fxaa")
                || !isBoolean(video.get("bloom")) && video.has("bloom")
                || !isBoolean(video.get("shadows")) && video.has("shadows")
                || !isText(video.get("displayMode")) && video.has("displayMode")
                || !isText(video.get("textureQuality")) && video.has("textureQuality")) {
            LOGGER.warn("Video settings in {} contain a value of the wrong type; "
                    + "using defaults for the whole video section", userSettingsPath);
            return new VideoSettings();
        }
        video.fieldNames().forEachRemaining(key -> {
            if (!KNOWN_KEYS.contains(key)) {
                LOGGER.warn("Unknown video setting '{}' in {}; ignoring it", key, userSettingsPath);
            }
        });

        VideoSettings settings = new VideoSettings();
        if (video.has("width")) {
            int value = video.get("width").asInt();
            settings.setWidth(value);
            warnIfClamped("video.width", value, settings.width());
        }
        if (video.has("height")) {
            int value = video.get("height").asInt();
            settings.setHeight(value);
            warnIfClamped("video.height", value, settings.height());
        }
        if (video.has("displayMode")) {
            settings.setDisplayMode(DisplayMode.byJsonName(video.get("displayMode").asText()));
        }
        if (video.has("vsync")) {
            settings.setVsync(video.get("vsync").asBoolean());
        }
        if (video.has("fpsCap")) {
            int value = video.get("fpsCap").asInt();
            settings.setFpsCap(value);
            warnIfClamped("video.fpsCap", value, settings.fpsCap());
        }
        if (video.has("msaaSamples")) {
            int value = video.get("msaaSamples").asInt();
            settings.setMsaaSamples(value);
            warnIfClamped("video.msaaSamples", value, settings.msaaSamples());
        }
        if (video.has("fxaa")) {
            settings.setFxaa(video.get("fxaa").asBoolean());
        }
        if (video.has("brightness")) {
            float value = (float) video.get("brightness").asDouble();
            settings.setBrightness(value);
            warnIfClamped("video.brightness", value, settings.brightness());
        }
        if (video.has("fieldOfView")) {
            float value = (float) video.get("fieldOfView").asDouble();
            settings.setFieldOfView(value);
            warnIfClamped("video.fieldOfView", value, settings.fieldOfView());
        }
        if (video.has("renderScale")) {
            float value = (float) video.get("renderScale").asDouble();
            settings.setRenderScale(value);
            warnIfClamped("video.renderScale", value, settings.renderScale());
        }
        if (video.has("bloom")) {
            settings.setBloom(video.get("bloom").asBoolean());
        }
        if (video.has("shadows")) {
            settings.setShadows(video.get("shadows").asBoolean());
        }
        if (video.has("shadowMapSize")) {
            int value = video.get("shadowMapSize").asInt();
            settings.setShadowMapSize(value);
            warnIfClamped("video.shadowMapSize", value, settings.shadowMapSize());
        }
        if (video.has("textureQuality")) {
            settings.setTextureQuality(TextureQuality.byJsonName(video.get("textureQuality").asText()));
        }
        if (video.has("viewDistance")) {
            int value = video.get("viewDistance").asInt();
            settings.setViewDistance(value);
            warnIfClamped("video.viewDistance", value, settings.viewDistance());
        }
        if (video.has("fogDensity")) {
            float value = (float) video.get("fogDensity").asDouble();
            settings.setFogDensity(value);
            warnIfClamped("video.fogDensity", value, settings.fogDensity());
        }
        if (settings.fxaa() && settings.msaaSamples() > 0) {
            LOGGER.warn("Video settings in {} enable both FXAA and MSAA; MSAA wins and FXAA is dropped",
                    userSettingsPath);
        }
        return settings;
    }

    private static void checkVersion(JsonNode root, Path userSettingsPath) {
        JsonNode version = root.get("settingsVersion");
        if (version == null || version.isNull()) {
            return;
        }
        if (!version.isIntegralNumber()) {
            LOGGER.warn("settingsVersion in {} is not a number; ignoring it", userSettingsPath);
            return;
        }
        int found = version.asInt();
        if (found > CURRENT_VERSION) {
            LOGGER.warn("Settings file {} is version {} (this build understands {}); "
                    + "loading what is recognised and leaving the file alone",
                    userSettingsPath, found, CURRENT_VERSION);
        }
    }

    private static ObjectNode toVideoNode(VideoSettings settings) {
        ObjectNode video = MAPPER.createObjectNode();
        video.put("width", settings.width());
        video.put("height", settings.height());
        video.put("displayMode", settings.displayMode().jsonName());
        video.put("vsync", settings.vsync());
        video.put("fpsCap", settings.fpsCap());
        video.put("msaaSamples", settings.msaaSamples());
        video.put("fxaa", settings.fxaa());
        video.put("brightness", settings.brightness());
        video.put("fieldOfView", settings.fieldOfView());
        video.put("renderScale", settings.renderScale());
        video.put("bloom", settings.bloom());
        video.put("shadows", settings.shadows());
        video.put("shadowMapSize", settings.shadowMapSize());
        video.put("textureQuality", settings.textureQuality().jsonName());
        video.put("viewDistance", settings.viewDistance());
        video.put("fogDensity", settings.fogDensity());
        return video;
    }

    private static ObjectNode readRootOrNew(Path userSettingsPath) throws IOException {
        if (Files.exists(userSettingsPath)) {
            JsonNode parsed = MAPPER.readTree(userSettingsPath.toFile());
            if (parsed != null && parsed.isObject()) {
                return (ObjectNode) parsed;
            }
        }
        return MAPPER.createObjectNode();
    }

    private static void writeAtomically(Path userSettingsPath, ObjectNode root) throws IOException {
        Files.createDirectories(userSettingsPath.toAbsolutePath().getParent());
        Path temp = userSettingsPath.resolveSibling(
                userSettingsPath.getFileName().toString() + ".tmp");
        Files.writeString(temp, MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(root));
        atomicReplace(userSettingsPath, temp);
    }

    private static void atomicReplace(Path target, Path source) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void warnIfClamped(String key, float value, float effective) {
        if (Float.compare(value, effective) != 0) {
            LOGGER.warn("Setting '{}' was {} (out of range); clamped to {}", key, value, effective);
        }
    }

    private static boolean isIntegral(JsonNode node) {
        return node == null || node.isIntegralNumber();
    }

    private static boolean isNumber(JsonNode node) {
        return node == null || node.isNumber();
    }

    private static boolean isBoolean(JsonNode node) {
        return node == null || node.isBoolean();
    }

    private static boolean isText(JsonNode node) {
        return node == null || node.isTextual();
    }

    private static String nodeKind(JsonNode node) {
        return node == null ? "missing" : node.getNodeType().toString();
    }
}
