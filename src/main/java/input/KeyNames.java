package input;

/**
 * How a physical key is displayed (Chapter 06 §6.7): bindings
 * are stored by physical GLFW key code, never by character, so
 * an AZERTY user pressing the key labelled Z (where W is on
 * QWERTY) still moves forward — and the UI shows the key by
 * its current layout label, so the display matches the user's
 * keyboard. A mocked layout is how the AZERTY behaviour is
 * tested.
 */
public interface KeyNames {

    /**
     * The layout label for a GLFW key code, e.g. {@code "W"} on
     * QWERTY or {@code "Z"} on AZERTY for
     * {@code GLFW_KEY_W}. Never null: an unknown code falls
     * back to a {@code "KEY_<code>"} label.
     */
    String nameFor(int glfwKeyCode);
}
