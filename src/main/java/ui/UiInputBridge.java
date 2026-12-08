package ui;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.lwjgl.glfw.GLFW;

import input.InputManager;

/**
 * Translates GLFW state into {@link UiInput} for the game
 * window (Chapter 08 §8.2) — the game's counterpart to the
 * editor's {@code GlfwInputPoller}. It polls keys and mouse
 * buttons with {@code glfwGetKey} / {@code glfwGetMouseButton}
 * (edges from the previous frame's held set) and sets only
 * the char callback, which the {@link input.InputManager}'s
 * source does not use — it never replaces the source's key,
 * mouse-button, scroll or focus callbacks, so gameplay input
 * keeps working while a menu is open. The wheel comes from
 * {@link InputManager#scrollDelta()}, which the source
 * already drains.
 */
public final class UiInputBridge {

    /** GLFW key code → the name {@link UiInput} uses for it. */
    private static final Map<Integer, String> KEY_NAMES = Map.ofEntries(
            Map.entry(GLFW.GLFW_KEY_BACKSPACE, "BACKSPACE"),
            Map.entry(GLFW.GLFW_KEY_ENTER, "ENTER"),
            Map.entry(GLFW.GLFW_KEY_KP_ENTER, "ENTER"),
            Map.entry(GLFW.GLFW_KEY_ESCAPE, "ESCAPE"),
            Map.entry(GLFW.GLFW_KEY_DELETE, "DELETE"),
            Map.entry(GLFW.GLFW_KEY_HOME, "HOME"),
            Map.entry(GLFW.GLFW_KEY_END, "END"),
            Map.entry(GLFW.GLFW_KEY_LEFT, "LEFT"),
            Map.entry(GLFW.GLFW_KEY_RIGHT, "RIGHT"),
            Map.entry(GLFW.GLFW_KEY_UP, "UP"),
            Map.entry(GLFW.GLFW_KEY_DOWN, "DOWN"),
            Map.entry(GLFW.GLFW_KEY_TAB, "TAB"),
            Map.entry(GLFW.GLFW_KEY_SPACE, "SPACE"));

    private final long window;
    private final StringBuilder typedText = new StringBuilder();
    private Set<String> previousKeysDown = Set.of();
    private boolean previousLeftDown;
    private boolean previousMiddleDown;
    private boolean previousRightDown;

    /** Attaches to a window; sets the char callback only. */
    public UiInputBridge(long window) {
        if (window == 0) {
            throw new IllegalArgumentException("The UI input bridge needs a real window handle");
        }
        this.window = window;
        GLFW.glfwSetCharCallback(window, (w, codePoint) -> typedText.appendCodePoint(codePoint));
    }

    /** Reads the current input state. Call once per frame, after {@link InputManager#update(float)}. */
    public UiInput poll(InputManager inputManager) {
        double[] x = new double[1];
        double[] y = new double[1];
        GLFW.glfwGetCursorPos(window, x, y);
        boolean leftDown = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean middleDown = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_MIDDLE) == GLFW.GLFW_PRESS;
        boolean rightDown = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;

        Set<String> keysDown = new HashSet<>();
        for (Map.Entry<Integer, String> entry : KEY_NAMES.entrySet()) {
            if (GLFW.glfwGetKey(window, entry.getKey()) == GLFW.GLFW_PRESS) {
                keysDown.add(entry.getValue());
            }
        }
        Set<String> keysPressed = new HashSet<>(keysDown);
        keysPressed.removeAll(previousKeysDown);
        previousKeysDown = keysDown;

        boolean leftClicked = leftDown && !previousLeftDown;
        boolean leftReleased = !leftDown && previousLeftDown;
        previousLeftDown = leftDown;
        previousMiddleDown = middleDown;
        previousRightDown = rightDown;

        boolean shiftDown = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
        boolean ctrlDown = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_CONTROL) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_CONTROL) == GLFW.GLFW_PRESS;

        String typed = typedText.toString();
        typedText.setLength(0);
        float scrollY = inputManager == null ? 0 : inputManager.scrollDelta();
        return new UiInput((float) x[0], (float) y[0], leftDown, leftClicked, leftReleased,
                middleDown, rightDown, scrollY, keysDown, keysPressed, typed, shiftDown, ctrlDown);
    }
}
