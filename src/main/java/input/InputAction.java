package input;

/**
 * The game's actions (Chapter 06 §6.3): the game never asks "is
 * Space pressed?", it asks "is Jump pressed?". The mapping from
 * physical inputs to these actions is data, in {@link ActionMap}.
 *
 * <p>The four move actions are buttons (WASD, or a stick
 * direction); {@link InputManager#moveVector()} combines them
 * into one normalised 2D vector. {@code LOOK} is the only 2D
 * axis action (mouse movement, or the right stick).
 */
public enum InputAction {

    /** Forward: W, or left stick up. */
    MOVE_FORWARD("move_forward", "Move Forward", Type.BUTTON),
    /** Back: S, or left stick down. */
    MOVE_BACK("move_back", "Move Back", Type.BUTTON),
    /** Strafe left: A, or left stick left. */
    MOVE_LEFT("move_left", "Move Left", Type.BUTTON),
    /** Strafe right: D, or left stick right. */
    MOVE_RIGHT("move_right", "Move Right", Type.BUTTON),
    /** Look: mouse movement, or the right stick. */
    LOOK("look", "Look", Type.AXIS_2D),
    /** Jump: Space, or gamepad A. Edge-triggered; holding does not re-jump. */
    JUMP("jump", "Jump", Type.BUTTON),
    /** Interact: E, or gamepad X. Edge-triggered; the prompt shows the bound key. */
    INTERACT("interact", "Interact", Type.BUTTON),
    /** Sprint: Shift (hold), or left stick click. Hold, not toggle, by default. */
    SPRINT("sprint", "Sprint", Type.BUTTON),
    /** Pause: Escape / P, or gamepad Start. Edge-triggered; Escape also closes menus. */
    PAUSE("pause", "Pause", Type.BUTTON),
    /** Toggle the flashlight: F, or gamepad Y. Edge-triggered. */
    TOGGLE_FLASHLIGHT("toggle_flashlight", "Toggle Flashlight", Type.BUTTON);

    /** Whether an action is a button (edge + held) or an axis (analogue value). */
    public enum Type {
        BUTTON, AXIS_2D
    }

    private final String id;
    private final String displayName;
    private final Type type;

    InputAction(String id, String displayName, Type type) {
        this.id = id;
        this.displayName = displayName;
        this.type = type;
    }

    /** The id used in bindings JSON, e.g. {@code "jump"}. */
    public String id() {
        return id;
    }

    /** The name shown in the Controls UI. */
    public String displayName() {
        return displayName;
    }

    /** Whether this action is a button or a 2D axis. */
    public Type type() {
        return type;
    }

    /** True for the four move actions, which combine into one 2D vector. */
    public boolean isMoveAction() {
        return this == MOVE_FORWARD || this == MOVE_BACK || this == MOVE_LEFT || this == MOVE_RIGHT;
    }

    /** The action with this JSON id, or null when no action has it. */
    public static InputAction byId(String id) {
        for (InputAction action : values()) {
            if (action.id.equals(id)) {
                return action;
            }
        }
        return null;
    }
}
