package input;

/**
 * A direction on a gamepad hat (D-pad) switch, for
 * {@link InputBinding.GamepadHatBinding}. Hat values come from
 * GLFW as one of the {@code GLFW_HAT_*} constants; a binding
 * names one of the eight directions.
 */
public enum HatDirection {

    UP("Up"),
    RIGHT("Right"),
    DOWN("Down"),
    LEFT("Left"),
    RIGHT_UP("Right-Up"),
    RIGHT_DOWN("Right-Down"),
    LEFT_UP("Left-Up"),
    LEFT_DOWN("Left-Down");

    private final String displayName;

    HatDirection(String displayName) {
        this.displayName = displayName;
    }

    /** The display name, e.g. "Right-Up". */
    public String displayName() {
        return displayName;
    }

    /** The direction with this JSON/display name, or null when no direction has it. */
    public static HatDirection byName(String name) {
        for (HatDirection direction : values()) {
            if (direction.name().equalsIgnoreCase(name)
                    || direction.displayName.equalsIgnoreCase(name)) {
                return direction;
            }
        }
        return null;
    }
}
