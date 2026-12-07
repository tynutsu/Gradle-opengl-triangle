package input;

import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_MIDDLE;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_RIGHT;

/**
 * One physical input bound to an action (Chapter 06 §6.3).
 * A binding is data: the same action can hold a keyboard
 * binding and a gamepad binding at once, and the UI shows
 * both columns.
 *
 * <p>JSON form (see {@code config/default-bindings.json}):
 * {@code {"type": "key", "code": "SPACE"}},
 * {@code {"type": "mouse_button", "button": "LEFT"}},
 * {@code {"type": "mouse_axis", "axis": "X"}},
 * {@code {"type": "gamepad_button", "button": "A"}},
 * {@code {"type": "gamepad_axis", "axis": "LEFT_X", "direction": "FULL"}},
 * {@code {"type": "gamepad_hat", "hat": 0, "direction": "UP"}}.
 * A gamepad axis binding carries a direction: {@code FULL}
 * for a whole axis (look), {@code POSITIVE}/{@code NEGATIVE}
 * for one direction of it (a move key on a stick).
 */
public sealed interface InputBinding permits InputBinding.KeyBinding,
        InputBinding.MouseButtonBinding, InputBinding.MouseAxisBinding,
        InputBinding.GamepadButtonBinding, InputBinding.GamepadAxisBinding,
        InputBinding.GamepadHatBinding {

    /** The JSON {@code "type"} value for this binding. */
    String type();

    /** The label shown in the UI, e.g. {@code "Space"} or {@code "Gamepad A"}. */
    String describe(KeyNames keyNames);

    /** True for bindings that read an analogue axis (mouse movement, a stick). */
    boolean isAxis();

    /** A keyboard key, by physical GLFW key code (never by character — see §6.7). */
    record KeyBinding(int glfwKeyCode) implements InputBinding {
        @Override
        public String type() {
            return "key";
        }

        @Override
        public String describe(KeyNames keyNames) {
            return keyNames.nameFor(glfwKeyCode);
        }

        @Override
        public boolean isAxis() {
            return false;
        }
    }

    /** A mouse button, by GLFW mouse button index. */
    record MouseButtonBinding(int glfwButton) implements InputBinding {
        @Override
        public String type() {
            return "mouse_button";
        }

        @Override
        public String describe(KeyNames keyNames) {
            return switch (glfwButton) {
                case GLFW_MOUSE_BUTTON_LEFT -> "Left Mouse";
                case GLFW_MOUSE_BUTTON_RIGHT -> "Right Mouse";
                case GLFW_MOUSE_BUTTON_MIDDLE -> "Middle Mouse";
                default -> "Mouse Button " + (glfwButton + 1);
            };
        }

        @Override
        public boolean isAxis() {
            return false;
        }
    }

    /** Mouse movement on one axis: the look input. */
    record MouseAxisBinding(Axis axis) implements InputBinding {
        /** Which mouse axis: horizontal or vertical movement. */
        public enum Axis {
            X, Y
        }

        @Override
        public String type() {
            return "mouse_axis";
        }

        @Override
        public String describe(KeyNames keyNames) {
            return axis == Axis.X ? "Mouse X" : "Mouse Y";
        }

        @Override
        public boolean isAxis() {
            return true;
        }
    }

    /** A gamepad face/shoulder/D-pad button, in the standard mapping. */
    record GamepadButtonBinding(GamepadButton button) implements InputBinding {
        @Override
        public String type() {
            return "gamepad_button";
        }

        @Override
        public String describe(KeyNames keyNames) {
            return "Gamepad " + button.displayName();
        }

        @Override
        public boolean isAxis() {
            return false;
        }
    }

    /** A gamepad axis, whole or one direction of it. */
    record GamepadAxisBinding(GamepadAxis axis, Direction direction) implements InputBinding {
        /** Which part of the axis this binding reads. */
        public enum Direction {
            /** The whole axis, −1..1 (look). */
            FULL,
            /** Only the positive half (a move key on a stick). */
            POSITIVE,
            /** Only the negative half (a move key on a stick). */
            NEGATIVE
        }

        @Override
        public String type() {
            return "gamepad_axis";
        }

        @Override
        public String describe(KeyNames keyNames) {
            return switch (direction) {
                case FULL -> "Gamepad " + axis.displayName();
                case POSITIVE -> "Gamepad " + axis.displayName() + " +";
                case NEGATIVE -> "Gamepad " + axis.displayName() + " −";
            };
        }

        @Override
        public boolean isAxis() {
            return true;
        }
    }

    /** A gamepad hat (D-pad) switch direction. */
    record GamepadHatBinding(int hat, HatDirection direction) implements InputBinding {
        @Override
        public String type() {
            return "gamepad_hat";
        }

        @Override
        public String describe(KeyNames keyNames) {
            return "Gamepad Hat " + hat + " " + direction.displayName();
        }

        @Override
        public boolean isAxis() {
            return false;
        }
    }

    /** The GLFW mouse button index for a name in a bindings file, or −1 when unknown. */
    static int mouseButtonForName(String name) {
        if (name == null) {
            return -1;
        }
        return switch (name.toUpperCase(java.util.Locale.ROOT)) {
            case "LEFT" -> GLFW_MOUSE_BUTTON_LEFT;
            case "RIGHT" -> GLFW_MOUSE_BUTTON_RIGHT;
            case "MIDDLE" -> GLFW_MOUSE_BUTTON_MIDDLE;
            case "BUTTON_4" -> 3;
            case "BUTTON_5" -> 4;
            default -> -1;
        };
    }

    /** The name for a GLFW mouse button index, for writing bindings JSON. */
    static String nameForMouseButton(int glfwButton) {
        return switch (glfwButton) {
            case GLFW_MOUSE_BUTTON_LEFT -> "LEFT";
            case GLFW_MOUSE_BUTTON_RIGHT -> "RIGHT";
            case GLFW_MOUSE_BUTTON_MIDDLE -> "MIDDLE";
            case 3 -> "BUTTON_4";
            case 4 -> "BUTTON_5";
            default -> "BUTTON_" + (glfwButton + 1);
        };
    }
}
