package input;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * The calibration store (Chapter 06 §6.5): reads and writes
 * {@code config/input-calibration.json}, one calibration per
 * device by GLFW joystick GUID. A missing or corrupt file
 * means "no calibrations" with a WARN — never a crash on
 * first run. Writes are atomic (temp file + rename), like
 * every other settings write.
 */
public final class CalibrationStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(CalibrationStore.class);

    /** The calibration file format. */
    public static final String FORMAT = "engine-calibration";
    /** The calibration file format version. */
    public static final int FORMAT_VERSION = 1;

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final Path path;
    private final Map<String, InputCalibration> byGuid = new HashMap<>();

    /** Loads the calibrations from {@code path} (empty when the file is missing or corrupt). */
    public CalibrationStore(Path path) {
        this.path = path;
        load();
    }

    /** The calibration for a device GUID, or null when the device has never been calibrated. */
    public InputCalibration forGuid(String guid) {
        return byGuid.get(guid);
    }

    /** All stored calibrations, by GUID. */
    public Map<String, InputCalibration> all() {
        return Map.copyOf(byGuid);
    }

    /** Stores (or replaces) a calibration in memory; call {@link #save()} to persist it. */
    public void put(InputCalibration calibration) {
        byGuid.put(calibration.guid(), calibration);
    }

    /** Removes a device's calibration from memory; call {@link #save()} to persist it. */
    public void remove(String guid) {
        byGuid.remove(guid);
    }

    /** Persists the calibrations atomically (temp file + rename). */
    public void save() throws IOException {
        ObjectNode root = MAPPER.createObjectNode();
        root.put("format", FORMAT);
        root.put("formatVersion", FORMAT_VERSION);
        ObjectNode devices = MAPPER.createObjectNode();
        for (InputCalibration calibration : byGuid.values()) {
            ObjectNode node = MAPPER.createObjectNode();
            node.set("leftRestOffset", vec(calibration.leftRestOffset()));
            node.set("rightRestOffset", vec(calibration.rightRestOffset()));
            node.put("leftMaxDeflection", calibration.leftMaxDeflection());
            node.put("rightMaxDeflection", calibration.rightMaxDeflection());
            devices.set(calibration.guid(), node);
        }
        root.set("devices", devices);
        Path parent = path.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temp = path.resolveSibling(path.getFileName() + ".tmp");
        Files.writeString(temp, MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(root));
        Files.move(temp, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                java.nio.file.StandardCopyOption.ATOMIC_MOVE);
    }

    private void load() {
        if (path == null || !Files.exists(path)) {
            return;
        }
        try {
            JsonNode root = MAPPER.readTree(path.toFile());
            if (root == null || !root.isObject()) {
                LOGGER.warn("Calibration file {} is not a JSON object; ignoring it", path);
                return;
            }
            JsonNode devices = root.get("devices");
            if (devices == null || !devices.isObject()) {
                return;
            }
            devices.fields().forEachRemaining(entry -> {
                JsonNode node = entry.getValue();
                if (!node.isObject()) {
                    LOGGER.warn("Calibration for device '{}' is not an object; ignoring it",
                            entry.getKey());
                    return;
                }
                byGuid.put(entry.getKey(), new InputCalibration(
                        entry.getKey(),
                        vec(node.get("leftRestOffset")),
                        vec(node.get("rightRestOffset")),
                        (float) node.path("leftMaxDeflection").asDouble(1),
                        (float) node.path("rightMaxDeflection").asDouble(1)));
            });
        } catch (IOException e) {
            LOGGER.warn("Could not read calibrations from {} ({}); using none", path, e.getMessage());
        }
    }

    private static ArrayNode vec(Vec2 value) {
        ArrayNode node = MAPPER.createArrayNode();
        node.add(value.x());
        node.add(value.y());
        return node;
    }

    private static Vec2 vec(JsonNode node) {
        if (node == null || !node.isArray() || node.size() < 2) {
            return Vec2.ZERO;
        }
        return new Vec2((float) node.get(0).asDouble(0), (float) node.get(1).asDouble(0));
    }
}
