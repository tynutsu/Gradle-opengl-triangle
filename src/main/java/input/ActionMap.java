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
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The action map (Chapter 06 §6.3): actions, not keys. The
 * game asks "is Jump pressed?", and this map says which
 * physical inputs answer that. Every action can hold a
 * keyboard binding and a gamepad binding at once — the UI
 * shows both columns — and unplugging the gamepad never
 * unbinds the keyboard.
 *
 * <p>Bindings are data, in {@code config/default-bindings.json}
 * and in profile files: {@code {"format":
 * "engine-bindings", "formatVersion": 1, "profile":
 * "Default", "actions": {"jump": {"primary": {"type":
 * "key", "code": "SPACE"}, "secondary": {"type":
 * "gamepad_button", "button": "A"}}}}}. A bindings file with
 * an unknown key name loads with a WARN naming the action
 * and leaves that action unbound rather than crashing — and
 * the UI shows it in red so the user can rebind it in
 * seconds.
 *
 * <p>This class holds bindings only. The per-frame state
 * (held, pressed this frame, released this frame) lives in
 * {@link InputManager}, which reads this map once per frame.
 */
public final class ActionMap {

    private static final Logger LOGGER = LoggerFactory.getLogger(ActionMap.class);

    /** The bindings file format. */
    public static final String FORMAT = "engine-bindings";
    /** The bindings file format version. */
    public static final int FORMAT_VERSION = 1;

    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** A binding already used by another action. */
    public record Conflict(InputAction otherAction, InputBinding binding) {
    }

    private final Map<InputAction, List<InputBinding>> bindings = new EnumMap<>(InputAction.class);
    private String profileName = InputSettings.DEFAULT_PROFILE;

    /** An empty map: no action is bound until bindings are loaded or added. */
    public ActionMap() {
    }

    /** The profile this map came from (shown in the Controls UI). */
    public String profileName() {
        return profileName;
    }

    /** Sets the profile name (used when a profile is loaded). */
    public void setProfileName(String profileName) {
        this.profileName = profileName == null || profileName.isBlank()
                ? InputSettings.DEFAULT_PROFILE : profileName;
    }

    /** Replaces every binding with another map's (profile application — the map stays one object). */
    public void replaceWith(ActionMap other) {
        bindings.clear();
        for (Map.Entry<InputAction, List<InputBinding>> entry : other.bindings.entrySet()) {
            bindings.put(entry.getKey(), new ArrayList<>(entry.getValue()));
        }
        profileName = other.profileName;
    }

    /** All bindings for an action, primary first; empty when the action is unbound. */
    public List<InputBinding> bindingsFor(InputAction action) {
        return List.copyOf(bindings.getOrDefault(action, List.of()));
    }

    /** The primary binding for an action, or null when it is unbound. */
    public InputBinding primaryBinding(InputAction action) {
        List<InputBinding> list = bindings.get(action);
        return list == null || list.isEmpty() ? null : list.get(0);
    }

    /** True when the action has no bindings at all (shown in red in the UI). */
    public boolean isUnbound(InputAction action) {
        List<InputBinding> list = bindings.get(action);
        return list == null || list.isEmpty();
    }

    /**
     * Binds an input to an action, replacing any binding of
     * the same kind already on that action — in the same
     * slot, so a rebound key stays the primary binding and
     * the HUD prompt shows it. Returns the conflict when
     * another action already uses this input — the caller
     * resolves it (Swap / Replace / Cancel) rather than
     * this method stealing silently.
     */
    public Conflict bind(InputAction action, InputBinding binding) {
        Conflict conflict = conflictFor(action, binding);
        if (conflict != null) {
            return conflict;
        }
        List<InputBinding> list = bindings.computeIfAbsent(action, a -> new ArrayList<>());
        int slot = -1;
        for (int i = 0; i < list.size(); i++) {
            if (sameKind(list.get(i), binding)) {
                slot = i;
                break;
            }
        }
        if (slot >= 0) {
            list.set(slot, binding);
        } else {
            list.add(binding);
        }
        return null;
    }

    /** Removes a binding from an action (a no-op when it was not bound there). */
    public void unbind(InputAction action, InputBinding binding) {
        List<InputBinding> list = bindings.get(action);
        if (list != null) {
            list.remove(binding);
            if (list.isEmpty()) {
                bindings.remove(action);
            }
        }
    }

    /** Removes every binding from an action. */
    public void unbindAll(InputAction action) {
        bindings.remove(action);
    }

    /** Replaces an action's whole binding list (the Swap resolution rebuilds both lists this way). */
    void setBindings(InputAction action, List<InputBinding> newBindings) {
        if (newBindings == null || newBindings.isEmpty()) {
            bindings.remove(action);
        } else {
            bindings.put(action, new ArrayList<>(newBindings));
        }
    }

    /**
     * The conflict a binding would cause: the other action
     * already using this physical input, or null when there
     * is none. The same binding on the same action is not a
     * conflict.
     */
    public Conflict conflictFor(InputAction action, InputBinding binding) {
        for (Map.Entry<InputAction, List<InputBinding>> entry : bindings.entrySet()) {
            if (entry.getKey() == action) {
                continue;
            }
            for (InputBinding existing : entry.getValue()) {
                if (overlaps(existing, binding)) {
                    return new Conflict(entry.getKey(), binding);
                }
            }
        }
        return null;
    }

    /** Two bindings overlap when they read the same physical input. */
    static boolean overlaps(InputBinding a, InputBinding b) {
        if (a instanceof InputBinding.KeyBinding ka && b instanceof InputBinding.KeyBinding kb) {
            return ka.glfwKeyCode() == kb.glfwKeyCode();
        }
        if (a instanceof InputBinding.MouseButtonBinding ma && b instanceof InputBinding.MouseButtonBinding mb) {
            return ma.glfwButton() == mb.glfwButton();
        }
        if (a instanceof InputBinding.MouseAxisBinding ma && b instanceof InputBinding.MouseAxisBinding mb) {
            return ma.axis() == mb.axis();
        }
        if (a instanceof InputBinding.GamepadButtonBinding ga && b instanceof InputBinding.GamepadButtonBinding gb) {
            return ga.button() == gb.button();
        }
        if (a instanceof InputBinding.GamepadAxisBinding ga && b instanceof InputBinding.GamepadAxisBinding gb) {
            if (ga.axis() != gb.axis()) {
                return false;
            }
            // FULL overlaps both directions; a direction overlaps itself and FULL.
            return ga.direction() == InputBinding.GamepadAxisBinding.Direction.FULL
                    || gb.direction() == InputBinding.GamepadAxisBinding.Direction.FULL
                    || ga.direction() == gb.direction();
        }
        if (a instanceof InputBinding.GamepadHatBinding ha && b instanceof InputBinding.GamepadHatBinding hb) {
            return ha.hat() == hb.hat() && ha.direction() == hb.direction();
        }
        return false;
    }

    /**
     * Two bindings are the same kind when a rebind of one
     * replaces the other on the same action: one key slot,
     * one mouse-button slot, one slot per mouse axis (look
     * needs X and Y together), one slot per gamepad button,
     * one slot per gamepad axis, one slot per hat direction.
     */
    private static boolean sameKind(InputBinding a, InputBinding b) {
        if (a instanceof InputBinding.KeyBinding && b instanceof InputBinding.KeyBinding) {
            return true;
        }
        if (a instanceof InputBinding.MouseButtonBinding && b instanceof InputBinding.MouseButtonBinding) {
            return true;
        }
        if (a instanceof InputBinding.MouseAxisBinding ma && b instanceof InputBinding.MouseAxisBinding mb) {
            return ma.axis() == mb.axis();
        }
        if (a instanceof InputBinding.GamepadButtonBinding && b instanceof InputBinding.GamepadButtonBinding) {
            return true;
        }
        if (a instanceof InputBinding.GamepadAxisBinding ga && b instanceof InputBinding.GamepadAxisBinding gb) {
            return ga.axis() == gb.axis();
        }
        return a instanceof InputBinding.GamepadHatBinding && b instanceof InputBinding.GamepadHatBinding;
    }

    /** The label for an action's primary binding, or {@code "Unbound"}. */
    public String describe(InputAction action, KeyNames keyNames) {
        InputBinding primary = primaryBinding(action);
        return primary == null ? "Unbound" : primary.describe(keyNames);
    }

    /** Loads the bindings from a bindings file (defaults when the file is missing or corrupt). */
    public static ActionMap load(Path path) {
        ActionMap map = new ActionMap();
        if (path == null || !Files.exists(path)) {
            return map;
        }
        try {
            JsonNode root = MAPPER.readTree(path.toFile());
            map.loadFrom(root, path);
        } catch (IOException e) {
            LOGGER.warn("Could not read bindings from {} ({}); using an empty map", path, e.getMessage());
        }
        return map;
    }

    /** Loads the bindings from a parsed JSON tree (the file's profile name is kept). */
    void loadFrom(JsonNode root, Path path) {
        if (root == null || !root.isObject()) {
            LOGGER.warn("Bindings in {} are not a JSON object; ignoring them", path);
            return;
        }
        JsonNode profile = root.get("profile");
        if (profile != null && profile.isTextual()) {
            setProfileName(profile.asText());
        }
        JsonNode actions = root.get("actions");
        if (actions == null || !actions.isObject()) {
            return;
        }
        actions.fields().forEachRemaining(entry -> {
            InputAction action = InputAction.byId(entry.getKey());
            if (action == null) {
                LOGGER.warn("Unknown action '{}' in {}; ignoring it", entry.getKey(), path);
                return;
            }
            JsonNode node = entry.getValue();
            if (!node.isObject()) {
                LOGGER.warn("Bindings for action '{}' in {} are not an object; ignoring them",
                        entry.getKey(), path);
                return;
            }
            List<InputBinding> parsed = new ArrayList<>();
            addBinding(parsed, node.get("primary"), action, path);
            addBinding(parsed, node.get("secondary"), action, path);
            JsonNode extra = node.get("extra");
            if (extra != null && extra.isArray()) {
                extra.forEach(item -> addBinding(parsed, item, action, path));
            }
            JsonNode bindings = node.get("bindings");
            if (bindings != null && bindings.isArray()) {
                bindings.forEach(item -> addBinding(parsed, item, action, path));
            }
            if (!parsed.isEmpty()) {
                this.bindings.put(action, parsed);
            }
        });
    }

    private void addBinding(List<InputBinding> into, JsonNode node, InputAction action, Path path) {
        if (node == null || node.isNull()) {
            return;
        }
        InputBinding binding = parseBinding(node, action, path);
        if (binding != null) {
            into.add(binding);
        }
    }

    /** Parses one binding node, or null (with a WARN) when it cannot be understood. */
    static InputBinding parseBinding(JsonNode node, InputAction action, Path path) {
        if (node == null || !node.isObject()) {
            LOGGER.warn("A binding for action '{}' in {} is not an object; ignoring it",
                    action.id(), path);
            return null;
        }
        String type = node.path("type").asText("");
        return switch (type) {
            case "key" -> {
                int code = KeyNameProviders.codeForName(node.path("code").asText(""));
                if (code < 0) {
                    LOGGER.warn("Unknown key '{}' for action '{}' in {}; leaving it unbound",
                            node.path("code").asText(""), action.id(), path);
                    yield null;
                }
                yield new InputBinding.KeyBinding(code);
            }
            case "mouse_button" -> {
                int button = InputBinding.mouseButtonForName(node.path("button").asText(""));
                if (button < 0) {
                    LOGGER.warn("Unknown mouse button '{}' for action '{}' in {}; leaving it unbound",
                            node.path("button").asText(""), action.id(), path);
                    yield null;
                }
                yield new InputBinding.MouseButtonBinding(button);
            }
            case "mouse_axis" -> {
                String axis = node.path("axis").asText("");
                if (axis.equalsIgnoreCase("X")) {
                    yield new InputBinding.MouseAxisBinding(InputBinding.MouseAxisBinding.Axis.X);
                } else if (axis.equalsIgnoreCase("Y")) {
                    yield new InputBinding.MouseAxisBinding(InputBinding.MouseAxisBinding.Axis.Y);
                }
                LOGGER.warn("Unknown mouse axis '{}' for action '{}' in {}; leaving it unbound",
                        axis, action.id(), path);
                yield null;
            }
            case "gamepad_button" -> {
                GamepadButton button = GamepadButton.byName(node.path("button").asText(""));
                if (button == null) {
                    LOGGER.warn("Unknown gamepad button '{}' for action '{}' in {}; leaving it unbound",
                            node.path("button").asText(""), action.id(), path);
                    yield null;
                }
                yield new InputBinding.GamepadButtonBinding(button);
            }
            case "gamepad_axis" -> {
                GamepadAxis axis = GamepadAxis.byName(node.path("axis").asText(""));
                if (axis == null) {
                    LOGGER.warn("Unknown gamepad axis '{}' for action '{}' in {}; leaving it unbound",
                            node.path("axis").asText(""), action.id(), path);
                    yield null;
                }
                String direction = node.path("direction").asText("FULL");
                InputBinding.GamepadAxisBinding.Direction dir;
                try {
                    dir = InputBinding.GamepadAxisBinding.Direction.valueOf(
                            direction.toUpperCase(java.util.Locale.ROOT));
                } catch (IllegalArgumentException e) {
                    LOGGER.warn("Unknown gamepad axis direction '{}' for action '{}' in {}; using FULL",
                            direction, action.id(), path);
                    dir = InputBinding.GamepadAxisBinding.Direction.FULL;
                }
                yield new InputBinding.GamepadAxisBinding(axis, dir);
            }
            case "gamepad_hat" -> {
                HatDirection direction = HatDirection.byName(node.path("direction").asText(""));
                if (direction == null) {
                    LOGGER.warn("Unknown gamepad hat direction '{}' for action '{}' in {}; leaving it unbound",
                            node.path("direction").asText(""), action.id(), path);
                    yield null;
                }
                yield new InputBinding.GamepadHatBinding(node.path("hat").asInt(0), direction);
            }
            default -> {
                LOGGER.warn("Unknown binding type '{}' for action '{}' in {}; leaving it unbound",
                        type, action.id(), path);
                yield null;
            }
        };
    }

    /** The map as a bindings file tree (profile name included), for saving. */
    public ObjectNode toJson() {
        ObjectNode root = MAPPER.createObjectNode();
        root.put("format", FORMAT);
        root.put("formatVersion", FORMAT_VERSION);
        root.put("profile", profileName);
        ObjectNode actions = MAPPER.createObjectNode();
        for (Map.Entry<InputAction, List<InputBinding>> entry : bindings.entrySet()) {
            ObjectNode actionNode = MAPPER.createObjectNode();
            List<InputBinding> list = entry.getValue();
            if (!list.isEmpty()) {
                actionNode.set("primary", bindingJson(list.get(0)));
            }
            if (list.size() > 1) {
                actionNode.set("secondary", bindingJson(list.get(1)));
            }
            if (list.size() > 2) {
                ArrayNode extra = MAPPER.createArrayNode();
                for (int i = 2; i < list.size(); i++) {
                    extra.add(bindingJson(list.get(i)));
                }
                actionNode.set("extra", extra);
            }
            actions.set(entry.getKey().id(), actionNode);
        }
        root.set("actions", actions);
        return root;
    }

    /** Writes the map to a bindings file atomically (temp file + rename). */
    public void save(Path path) throws IOException {
        Path parent = path.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temp = path.resolveSibling(path.getFileName() + ".tmp");
        Files.writeString(temp, MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(toJson()));
        Files.move(temp, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                java.nio.file.StandardCopyOption.ATOMIC_MOVE);
    }

    /** One binding as JSON. */
    static ObjectNode bindingJson(InputBinding binding) {
        ObjectNode node = MAPPER.createObjectNode();
        node.put("type", binding.type());
        switch (binding) {
            case InputBinding.KeyBinding key -> node.put("code", KeyNameProviders.nameForCode(key.glfwKeyCode()));
            case InputBinding.MouseButtonBinding mouse ->
                    node.put("button", InputBinding.nameForMouseButton(mouse.glfwButton()));
            case InputBinding.MouseAxisBinding mouseAxis -> node.put("axis", mouseAxis.axis().name());
            case InputBinding.GamepadButtonBinding gamepad ->
                    node.put("button", gamepad.button().jsonName());
            case InputBinding.GamepadAxisBinding gamepadAxis -> {
                node.put("axis", gamepadAxis.axis().jsonName());
                node.put("direction", gamepadAxis.direction().name());
            }
            case InputBinding.GamepadHatBinding hat -> {
                node.put("hat", hat.hat());
                node.put("direction", hat.direction().name());
            }
        }
        return node;
    }
}
