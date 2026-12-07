package input;

import java.util.HashMap;
import java.util.Map;

import static org.lwjgl.glfw.GLFW.GLFW_KEY_0;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_1;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_2;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_3;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_4;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_5;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_6;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_7;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_8;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_9;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_A;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_APOSTROPHE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_B;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSLASH;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_C;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_CAPS_LOCK;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_COMMA;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_D;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_DELETE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_E;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_END;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_EQUAL;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_F;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_F1;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_F10;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_F11;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_F12;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_F2;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_F3;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_F4;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_F5;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_F6;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_F7;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_F8;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_F9;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_G;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_GRAVE_ACCENT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_H;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_HOME;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_I;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_INSERT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_J;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_K;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_KP_0;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_KP_1;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_KP_2;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_KP_3;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_KP_4;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_KP_5;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_KP_6;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_KP_7;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_KP_8;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_KP_9;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_KP_ADD;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_KP_DECIMAL;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_KP_DIVIDE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_KP_ENTER;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_KP_EQUAL;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_KP_MULTIPLY;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_KP_SUBTRACT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_L;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_ALT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_BRACKET;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_CONTROL;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_SHIFT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_SUPER;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_M;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_MENU;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_MINUS;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_N;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_NUM_LOCK;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_O;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_P;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_PAGE_DOWN;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_PAGE_UP;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_PAUSE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_PERIOD;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_PRINT_SCREEN;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_Q;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_R;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_ALT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_BRACKET;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_CONTROL;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_SHIFT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_SUPER;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_S;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_SCROLL_LOCK;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_SEMICOLON;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_SLASH;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_T;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_TAB;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_U;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_UP;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_V;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_W;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_X;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_Y;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_Z;
import static org.lwjgl.glfw.GLFW.glfwGetKeyName;

/**
 * Key-name providers and the code/name tables (Chapter 06
 * §6.7): bindings are stored by physical GLFW key code, and
 * the UI shows the key by its current layout label. The live
 * provider asks GLFW for the layout label and falls back to
 * the static QWERTY table when GLFW is not initialised or
 * has no name for the key. A mocked {@link KeyNames} is how
 * the AZERTY behaviour is tested — the binding still holds
 * the physical code, only the label changes.
 */
public final class KeyNameProviders {

    private KeyNameProviders() {
    }

    /** The QWERTY label table, used as the fallback and for file names. */
    static final Map<Integer, String> QWERTY = new HashMap<>();

    static {
        QWERTY.put(GLFW_KEY_SPACE, "Space");
        QWERTY.put(GLFW_KEY_APOSTROPHE, "'");
        QWERTY.put(GLFW_KEY_COMMA, ",");
        QWERTY.put(GLFW_KEY_MINUS, "-");
        QWERTY.put(GLFW_KEY_PERIOD, ".");
        QWERTY.put(GLFW_KEY_SLASH, "/");
        for (int digit = 0; digit <= 9; digit++) {
            QWERTY.put(GLFW_KEY_0 + digit, String.valueOf(digit));
        }
        QWERTY.put(GLFW_KEY_SEMICOLON, ";");
        QWERTY.put(GLFW_KEY_EQUAL, "=");
        for (int letter = 0; letter < 26; letter++) {
            QWERTY.put(GLFW_KEY_A + letter, String.valueOf((char) ('A' + letter)));
        }
        QWERTY.put(GLFW_KEY_LEFT_BRACKET, "[");
        QWERTY.put(GLFW_KEY_BACKSLASH, "\\");
        QWERTY.put(GLFW_KEY_RIGHT_BRACKET, "]");
        QWERTY.put(GLFW_KEY_GRAVE_ACCENT, "`");
        QWERTY.put(GLFW_KEY_ESCAPE, "Escape");
        QWERTY.put(GLFW_KEY_ENTER, "Enter");
        QWERTY.put(GLFW_KEY_TAB, "Tab");
        QWERTY.put(GLFW_KEY_BACKSPACE, "Backspace");
        QWERTY.put(GLFW_KEY_INSERT, "Insert");
        QWERTY.put(GLFW_KEY_DELETE, "Delete");
        QWERTY.put(GLFW_KEY_RIGHT, "Right");
        QWERTY.put(GLFW_KEY_LEFT, "Left");
        QWERTY.put(GLFW_KEY_DOWN, "Down");
        QWERTY.put(GLFW_KEY_UP, "Up");
        QWERTY.put(GLFW_KEY_PAGE_UP, "Page Up");
        QWERTY.put(GLFW_KEY_PAGE_DOWN, "Page Down");
        QWERTY.put(GLFW_KEY_HOME, "Home");
        QWERTY.put(GLFW_KEY_END, "End");
        QWERTY.put(GLFW_KEY_CAPS_LOCK, "Caps Lock");
        QWERTY.put(GLFW_KEY_SCROLL_LOCK, "Scroll Lock");
        QWERTY.put(GLFW_KEY_NUM_LOCK, "Num Lock");
        QWERTY.put(GLFW_KEY_PRINT_SCREEN, "Print Screen");
        QWERTY.put(GLFW_KEY_PAUSE, "Pause");
        QWERTY.put(GLFW_KEY_F1, "F1");
        QWERTY.put(GLFW_KEY_F2, "F2");
        QWERTY.put(GLFW_KEY_F3, "F3");
        QWERTY.put(GLFW_KEY_F4, "F4");
        QWERTY.put(GLFW_KEY_F5, "F5");
        QWERTY.put(GLFW_KEY_F6, "F6");
        QWERTY.put(GLFW_KEY_F7, "F7");
        QWERTY.put(GLFW_KEY_F8, "F8");
        QWERTY.put(GLFW_KEY_F9, "F9");
        QWERTY.put(GLFW_KEY_F10, "F10");
        QWERTY.put(GLFW_KEY_F11, "F11");
        QWERTY.put(GLFW_KEY_F12, "F12");
        QWERTY.put(GLFW_KEY_KP_0, "Num 0");
        QWERTY.put(GLFW_KEY_KP_1, "Num 1");
        QWERTY.put(GLFW_KEY_KP_2, "Num 2");
        QWERTY.put(GLFW_KEY_KP_3, "Num 3");
        QWERTY.put(GLFW_KEY_KP_4, "Num 4");
        QWERTY.put(GLFW_KEY_KP_5, "Num 5");
        QWERTY.put(GLFW_KEY_KP_6, "Num 6");
        QWERTY.put(GLFW_KEY_KP_7, "Num 7");
        QWERTY.put(GLFW_KEY_KP_8, "Num 8");
        QWERTY.put(GLFW_KEY_KP_9, "Num 9");
        QWERTY.put(GLFW_KEY_KP_DECIMAL, "Num .");
        QWERTY.put(GLFW_KEY_KP_DIVIDE, "Num /");
        QWERTY.put(GLFW_KEY_KP_MULTIPLY, "Num *");
        QWERTY.put(GLFW_KEY_KP_SUBTRACT, "Num -");
        QWERTY.put(GLFW_KEY_KP_ADD, "Num +");
        QWERTY.put(GLFW_KEY_KP_ENTER, "Num Enter");
        QWERTY.put(GLFW_KEY_KP_EQUAL, "Num =");
        QWERTY.put(GLFW_KEY_LEFT_SHIFT, "Left Shift");
        QWERTY.put(GLFW_KEY_LEFT_CONTROL, "Left Ctrl");
        QWERTY.put(GLFW_KEY_LEFT_ALT, "Left Alt");
        QWERTY.put(GLFW_KEY_LEFT_SUPER, "Left Super");
        QWERTY.put(GLFW_KEY_RIGHT_SHIFT, "Right Shift");
        QWERTY.put(GLFW_KEY_RIGHT_CONTROL, "Right Ctrl");
        QWERTY.put(GLFW_KEY_RIGHT_ALT, "Right Alt");
        QWERTY.put(GLFW_KEY_RIGHT_SUPER, "Right Super");
        QWERTY.put(GLFW_KEY_MENU, "Menu");
    }

    /**
     * The GLFW key code for a name written in a bindings file
     * ({@code "W"}, {@code "SPACE"}, {@code "LEFT_SHIFT"}):
     * the single-character label, the multi-word label with
     * spaces or underscores, or the GLFW constant name.
     * Returns −1 when the name is unknown — the caller logs a
     * WARN and leaves the action unbound rather than crashing.
     */
    public static int codeForName(String name) {
        if (name == null || name.isBlank()) {
            return -1;
        }
        String upper = name.toUpperCase(java.util.Locale.ROOT);
        for (Map.Entry<Integer, String> entry : QWERTY.entrySet()) {
            String labelUpper = entry.getValue().toUpperCase(java.util.Locale.ROOT);
            if (labelUpper.equals(upper) || labelUpper.replace(' ', '_').equals(upper)) {
                return entry.getKey();
            }
        }
        if (upper.length() == 1) {
            char c = upper.charAt(0);
            if (c >= 'A' && c <= 'Z') {
                return GLFW_KEY_A + (c - 'A');
            }
            if (c >= '0' && c <= '9') {
                return GLFW_KEY_0 + (c - '0');
            }
        }
        return -1;
    }

    /**
     * The canonical name for a GLFW key code, for writing
     * bindings JSON: the single letter/digit, or the label
     * with spaces turned to underscores (e.g. {@code "SPACE"},
     * {@code "LEFT_SHIFT"}).
     */
    public static String nameForCode(int code) {
        String label = QWERTY.get(code);
        if (label == null) {
            return "KEY_" + code;
        }
        if (label.length() == 1) {
            return label;
        }
        return label.toUpperCase(java.util.Locale.ROOT).replace(' ', '_');
    }

    /** The live layout provider: GLFW's name when it has one, the QWERTY table otherwise. */
    public static KeyNames glfw() {
        return code -> {
            String glfwName = null;
            try {
                glfwName = glfwGetKeyName(code, 0);
            } catch (IllegalStateException | NullPointerException e) {
                // GLFW not initialised (unit tests, headless
                // runs): the table is the answer.
                glfwName = null;
            }
            if (glfwName != null && !glfwName.isBlank()) {
                return glfwName.length() == 1
                        ? glfwName.toUpperCase(java.util.Locale.ROOT) : glfwName;
            }
            return QWERTY.getOrDefault(code, "KEY_" + code);
        };
    }

    /** The static QWERTY table as a provider (tests, and headless runs). */
    public static KeyNames qwerty() {
        return code -> QWERTY.getOrDefault(code, "KEY_" + code);
    }
}
