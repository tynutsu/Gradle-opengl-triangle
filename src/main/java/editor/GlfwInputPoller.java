package editor;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.lwjgl.glfw.GLFW.GLFW_KEY_A;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_C;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_D;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_DELETE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_E;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_F;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_F2;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_F5;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_HOME;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_KP_ENTER;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_ALT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_BRACKET;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_CONTROL;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_SHIFT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_Q;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_R;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_ALT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_BRACKET;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_CONTROL;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_SHIFT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_S;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_TAB;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_UP;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_W;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_Y;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_Z;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_MIDDLE;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_RIGHT;
import static org.lwjgl.glfw.GLFW.GLFW_PRESS;
import static org.lwjgl.glfw.GLFW.glfwGetCursorPos;
import static org.lwjgl.glfw.GLFW.glfwGetKey;
import static org.lwjgl.glfw.GLFW.glfwGetMouseButton;
import static org.lwjgl.glfw.GLFW.glfwSetCharCallback;
import static org.lwjgl.glfw.GLFW.glfwSetScrollCallback;

/**
 * Translates GLFW state into {@link InputSnapshot}s (Chapter 04
 * §4.3). The fly camera reads GLFW input directly in Phase 3 —
 * action maps arrive in Phase 5 - and this class is the one place
 * that does so, so the rest of the editor stays GLFW-free and
 * unit-testable.
 *
 * <p>Scroll and typed characters arrive through GLFW callbacks,
 * which fire during {@code glfwPollEvents} (called by the
 * context's {@code swapBuffers}); they are accumulated here and
 * handed out on the next {@link #poll()}, so a scroll or a
 * keystroke is never lost between frames. Key edges are computed
 * by comparing each frame's held set with the previous frame's.
 */
public final class GlfwInputPoller {

    /** GLFW key code → the name {@link InputSnapshot} uses for it. */
    private static final Map<Integer, String> KEY_NAMES = Map.ofEntries(
            Map.entry(GLFW_KEY_W, "W"),
            Map.entry(GLFW_KEY_A, "A"),
            Map.entry(GLFW_KEY_S, "S"),
            Map.entry(GLFW_KEY_D, "D"),
            Map.entry(GLFW_KEY_Q, "Q"),
            Map.entry(GLFW_KEY_E, "E"),
            Map.entry(GLFW_KEY_R, "R"),
            Map.entry(GLFW_KEY_Z, "Z"),
            Map.entry(GLFW_KEY_Y, "Y"),
            Map.entry(GLFW_KEY_C, "C"),
            Map.entry(GLFW_KEY_F2, "F2"),
            Map.entry(GLFW_KEY_F5, "F5"),
            Map.entry(GLFW_KEY_F, "F"),
            Map.entry(GLFW_KEY_HOME, "HOME"),
            Map.entry(GLFW_KEY_LEFT_BRACKET, "LEFT_BRACKET"),
            Map.entry(GLFW_KEY_RIGHT_BRACKET, "RIGHT_BRACKET"),
            Map.entry(GLFW_KEY_BACKSPACE, "BACKSPACE"),
            Map.entry(GLFW_KEY_ENTER, "ENTER"),
            Map.entry(GLFW_KEY_KP_ENTER, "ENTER"),
            Map.entry(GLFW_KEY_ESCAPE, "ESCAPE"),
            Map.entry(GLFW_KEY_DELETE, "DELETE"),
            Map.entry(GLFW_KEY_LEFT, "LEFT"),
            Map.entry(GLFW_KEY_RIGHT, "RIGHT"),
            // Chapter 08 (Issue 17): the focus model navigates
            // on Up/Down/Tab/Space, so the poller must report them.
            Map.entry(GLFW_KEY_UP, "UP"),
            Map.entry(GLFW_KEY_DOWN, "DOWN"),
            Map.entry(GLFW_KEY_TAB, "TAB"),
            Map.entry(GLFW_KEY_SPACE, "SPACE"));

    private final long window;
    private final StringBuilder typedText = new StringBuilder();
    private float scrollAccumulated;
    private Set<String> previousKeysDown = Set.of();
    private boolean previousLeftDown;
    private boolean previousMiddleDown;
    private boolean previousRightDown;

    public GlfwInputPoller(long window) {
        if (window == 0) {
            throw new IllegalArgumentException("The editor needs a real window handle for input");
        }
        this.window = window;
        glfwSetScrollCallback(window, (w, xOffset, yOffset) -> scrollAccumulated += (float) yOffset);
        glfwSetCharCallback(window, (w, codePoint) -> typedText.appendCodePoint(codePoint));
    }

    /** Reads the current input state. Call once per frame. */
    public InputSnapshot poll() {
        double[] x = new double[1];
        double[] y = new double[1];
        glfwGetCursorPos(window, x, y);
        boolean leftDown = glfwGetMouseButton(window, GLFW_MOUSE_BUTTON_LEFT) == GLFW_PRESS;
        boolean middleDown = glfwGetMouseButton(window, GLFW_MOUSE_BUTTON_MIDDLE) == GLFW_PRESS;
        boolean rightDown = glfwGetMouseButton(window, GLFW_MOUSE_BUTTON_RIGHT) == GLFW_PRESS;

        Set<String> keysDown = new HashSet<>();
        for (Map.Entry<Integer, String> entry : KEY_NAMES.entrySet()) {
            if (glfwGetKey(window, entry.getKey()) == GLFW_PRESS) {
                keysDown.add(entry.getValue());
            }
        }
        Set<String> keysPressed = new HashSet<>(keysDown);
        keysPressed.removeAll(previousKeysDown);

        boolean shiftDown = glfwGetKey(window, GLFW_KEY_LEFT_SHIFT) == GLFW_PRESS
                || glfwGetKey(window, GLFW_KEY_RIGHT_SHIFT) == GLFW_PRESS;
        boolean ctrlDown = glfwGetKey(window, GLFW_KEY_LEFT_CONTROL) == GLFW_PRESS
                || glfwGetKey(window, GLFW_KEY_RIGHT_CONTROL) == GLFW_PRESS;
        boolean altDown = glfwGetKey(window, GLFW_KEY_LEFT_ALT) == GLFW_PRESS
                || glfwGetKey(window, GLFW_KEY_RIGHT_ALT) == GLFW_PRESS;

        InputSnapshot snapshot = new InputSnapshot(
                (float) x[0], (float) y[0],
                leftDown, leftDown && !previousLeftDown, previousLeftDown && !leftDown,
                middleDown, middleDown && !previousMiddleDown,
                rightDown, rightDown && !previousRightDown,
                scrollAccumulated,
                keysDown, keysPressed, typedText.toString(),
                shiftDown, ctrlDown, altDown);

        previousKeysDown = keysDown;
        previousLeftDown = leftDown;
        previousMiddleDown = middleDown;
        previousRightDown = rightDown;
        scrollAccumulated = 0;
        typedText.setLength(0);
        return snapshot;
    }

    /** The window this poller reads. */
    public long window() {
        return window;
    }
}
