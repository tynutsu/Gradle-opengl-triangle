package input;

import static org.lwjgl.glfw.GLFW.GLFW_GAMEPAD_BUTTON_A;
import static org.lwjgl.glfw.GLFW.GLFW_GAMEPAD_BUTTON_B;
import static org.lwjgl.glfw.GLFW.GLFW_GAMEPAD_BUTTON_BACK;
import static org.lwjgl.glfw.GLFW.GLFW_GAMEPAD_BUTTON_DPAD_DOWN;
import static org.lwjgl.glfw.GLFW.GLFW_GAMEPAD_BUTTON_DPAD_LEFT;
import static org.lwjgl.glfw.GLFW.GLFW_GAMEPAD_BUTTON_DPAD_RIGHT;
import static org.lwjgl.glfw.GLFW.GLFW_GAMEPAD_BUTTON_DPAD_UP;
import static org.lwjgl.glfw.GLFW.GLFW_GAMEPAD_BUTTON_GUIDE;
import static org.lwjgl.glfw.GLFW.GLFW_GAMEPAD_BUTTON_LEFT_BUMPER;
import static org.lwjgl.glfw.GLFW.GLFW_GAMEPAD_BUTTON_LEFT_THUMB;
import static org.lwjgl.glfw.GLFW.GLFW_GAMEPAD_BUTTON_RIGHT_BUMPER;
import static org.lwjgl.glfw.GLFW.GLFW_GAMEPAD_BUTTON_RIGHT_THUMB;
import static org.lwjgl.glfw.GLFW.GLFW_GAMEPAD_BUTTON_START;
import static org.lwjgl.glfw.GLFW.GLFW_GAMEPAD_BUTTON_X;
import static org.lwjgl.glfw.GLFW.GLFW_GAMEPAD_BUTTON_Y;

/**
 * The standard gamepad buttons (Chapter 06 §6.2): GLFW's gamepad
 * API maps many controllers to one Xbox-like layout, so bindings
 * name these buttons, not raw joystick buttons.
 *
 * <p>PlayStation-style controllers use the same slots through
 * the mapping table (documented in {@code docs/input.md}):
 * Cross is A, Circle is B, Square is X, Triangle is Y, L1/R1
 * are the bumpers, L3/R3 are the stick clicks, Options is
 * Start, Share is Back, the PlayStation button is Guide.
 * Binding JSON therefore always writes {@code "button": "A"},
 * never a PlayStation name.
 */
public enum GamepadButton {

    /** Bottom face button: A on Xbox, Cross on PlayStation. */
    A("A", GLFW_GAMEPAD_BUTTON_A),
    /** Right face button: B on Xbox, Circle on PlayStation. */
    B("B", GLFW_GAMEPAD_BUTTON_B),
    /** Left face button: X on Xbox, Square on PlayStation. */
    X("X", GLFW_GAMEPAD_BUTTON_X),
    /** Top face button: Y on Xbox, Triangle on PlayStation. */
    Y("Y", GLFW_GAMEPAD_BUTTON_Y),
    /** Left bumper: LB on Xbox, L1 on PlayStation. */
    LEFT_BUMPER("LB", GLFW_GAMEPAD_BUTTON_LEFT_BUMPER),
    /** Right bumper: RB on Xbox, R1 on PlayStation. */
    RIGHT_BUMPER("RB", GLFW_GAMEPAD_BUTTON_RIGHT_BUMPER),
    /** Back: Xbox Back, PlayStation Share. */
    BACK("Back", GLFW_GAMEPAD_BUTTON_BACK),
    /** Start: Xbox Start, PlayStation Options. */
    START("Start", GLFW_GAMEPAD_BUTTON_START),
    /** Guide: Xbox button, PlayStation button. */
    GUIDE("Guide", GLFW_GAMEPAD_BUTTON_GUIDE),
    /** Left stick click: Xbox LS, PlayStation L3. */
    LEFT_STICK("Left Stick", GLFW_GAMEPAD_BUTTON_LEFT_THUMB),
    /** Right stick click: Xbox RS, PlayStation R3. */
    RIGHT_STICK("Right Stick", GLFW_GAMEPAD_BUTTON_RIGHT_THUMB),
    /** D-pad up. */
    DPAD_UP("D-Pad Up", GLFW_GAMEPAD_BUTTON_DPAD_UP),
    /** D-pad right. */
    DPAD_RIGHT("D-Pad Right", GLFW_GAMEPAD_BUTTON_DPAD_RIGHT),
    /** D-pad down. */
    DPAD_DOWN("D-Pad Down", GLFW_GAMEPAD_BUTTON_DPAD_DOWN),
    /** D-pad left. */
    DPAD_LEFT("D-Pad Left", GLFW_GAMEPAD_BUTTON_DPAD_LEFT);

    private final String name;
    private final int glfwButton;

    GamepadButton(String name, int glfwButton) {
        this.name = name;
        this.glfwButton = glfwButton;
    }

    /** The name used in bindings JSON: the enum name, e.g. {@code "LEFT_STICK"}. */
    public String jsonName() {
        return name();
    }

    /** The display name, e.g. "Left Stick". */
    public String displayName() {
        return name;
    }

    /** The GLFW gamepad button index. */
    public int glfwButton() {
        return glfwButton;
    }

    /** The button with this JSON/display name, or null when no button has it. */
    public static GamepadButton byName(String name) {
        for (GamepadButton button : values()) {
            if (button.name().equalsIgnoreCase(name) || button.name.equalsIgnoreCase(name)) {
                return button;
            }
        }
        return null;
    }

    /** The button with this GLFW gamepad button index, or null when no button has it. */
    public static GamepadButton byGlfwButton(int glfwButton) {
        for (GamepadButton button : values()) {
            if (button.glfwButton == glfwButton) {
                return button;
            }
        }
        return null;
    }
}
