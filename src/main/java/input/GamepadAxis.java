package input;

import static org.lwjgl.glfw.GLFW.GLFW_GAMEPAD_AXIS_LEFT_TRIGGER;
import static org.lwjgl.glfw.GLFW.GLFW_GAMEPAD_AXIS_LEFT_X;
import static org.lwjgl.glfw.GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y;
import static org.lwjgl.glfw.GLFW.GLFW_GAMEPAD_AXIS_RIGHT_TRIGGER;
import static org.lwjgl.glfw.GLFW.GLFW_GAMEPAD_AXIS_RIGHT_X;
import static org.lwjgl.glfw.GLFW.GLFW_GAMEPAD_AXIS_RIGHT_Y;

/**
 * The standard gamepad axes (Chapter 06 §6.2), from GLFW's
 * gamepad API. Sticks rest at 0 and range −1..1; triggers rest
 * at −1 and range −1..1 in GLFW's gamepad state (the engine
 * normalises a trigger to 0..1 when it reads it).
 */
public enum GamepadAxis {

    /** Left stick, horizontal. */
    LEFT_X("Left Stick X", GLFW_GAMEPAD_AXIS_LEFT_X, false),
    /** Left stick, vertical. */
    LEFT_Y("Left Stick Y", GLFW_GAMEPAD_AXIS_LEFT_Y, false),
    /** Right stick, horizontal. */
    RIGHT_X("Right Stick X", GLFW_GAMEPAD_AXIS_RIGHT_X, false),
    /** Right stick, vertical. */
    RIGHT_Y("Right Stick Y", GLFW_GAMEPAD_AXIS_RIGHT_Y, false),
    /** Left trigger (LT / L2). Rests at −1 in GLFW; read as 0..1. */
    LEFT_TRIGGER("Left Trigger", GLFW_GAMEPAD_AXIS_LEFT_TRIGGER, true),
    /** Right trigger (RT / R2). Rests at −1 in GLFW; read as 0..1. */
    RIGHT_TRIGGER("Right Trigger", GLFW_GAMEPAD_AXIS_RIGHT_TRIGGER, true);

    private final String displayName;
    private final int glfwAxis;
    private final boolean trigger;

    GamepadAxis(String displayName, int glfwAxis, boolean trigger) {
        this.displayName = displayName;
        this.glfwAxis = glfwAxis;
        this.trigger = trigger;
    }

    /** The name used in bindings JSON: the enum name, e.g. {@code "LEFT_X"}. */
    public String jsonName() {
        return name();
    }

    /** The display name, e.g. "Left Stick X". */
    public String displayName() {
        return displayName;
    }

    /** The GLFW gamepad axis index. */
    public int glfwAxis() {
        return glfwAxis;
    }

    /** True for triggers, which rest at −1 rather than at centre. */
    public boolean isTrigger() {
        return trigger;
    }

    /** True for the two sticks' axes (the ones calibration covers). */
    public boolean isStick() {
        return !trigger;
    }

    /** The axis with this JSON/display name, or null when no axis has it. */
    public static GamepadAxis byName(String name) {
        for (GamepadAxis axis : values()) {
            if (axis.name().equalsIgnoreCase(name) || axis.displayName.equalsIgnoreCase(name)) {
                return axis;
            }
        }
        return null;
    }

    /** The axis with this GLFW gamepad axis index, or null when no axis has it. */
    public static GamepadAxis byGlfwAxis(int glfwAxis) {
        for (GamepadAxis axis : values()) {
            if (axis.glfwAxis == glfwAxis) {
                return axis;
            }
        }
        return null;
    }
}
