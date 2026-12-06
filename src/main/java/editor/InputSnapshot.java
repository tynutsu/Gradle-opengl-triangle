package editor;

import java.util.Set;

/**
 * One frame of raw input for the editor (Chapter 04 §4.3).
 * Plain data, no GLFW: {@link GlfwInputPoller} translates GLFW
 * state into this record, and tests construct it directly to
 * drive the camera, picking and outliner without a window.
 * Mouse coordinates are window pixels, y-down from the top-left.
 *
 * <p>Key names are strings ({@code "W"}, {@code "F"},
 * {@code "HOME"}, {@code "BACKSPACE"}, {@code "LEFT_BRACKET"},
 * …) so the editor logic never imports GLFW constants.
 * {@code keysPressed} are edges - keys that went down this
 * frame - while {@code keysDown} are held keys.
 */
public record InputSnapshot(
        float mouseX,
        float mouseY,
        boolean leftDown,
        boolean leftClicked,
        boolean leftReleased,
        boolean middleDown,
        boolean middleClicked,
        boolean rightDown,
        boolean rightClicked,
        float scrollY,
        Set<String> keysDown,
        Set<String> keysPressed,
        String typedText,
        boolean shiftDown,
        boolean ctrlDown,
        boolean altDown) {

    public InputSnapshot {
        keysDown = keysDown == null ? Set.of() : Set.copyOf(keysDown);
        keysPressed = keysPressed == null ? Set.of() : Set.copyOf(keysPressed);
        typedText = typedText == null ? "" : typedText;
    }

    /** An idle frame: no mouse, no keys, nothing typed. */
    public static InputSnapshot idle() {
        return new InputSnapshot(0, 0, false, false, false, false, false, false, false, 0,
                Set.of(), Set.of(), "", false, false, false);
    }

    /** This snapshot with the mouse moved to (x, y), everything else unchanged. */
    public InputSnapshot withMouse(float x, float y) {
        return new InputSnapshot(x, y, leftDown, leftClicked, leftReleased, middleDown,
                middleClicked, rightDown, rightClicked, scrollY, keysDown, keysPressed,
                typedText, shiftDown, ctrlDown, altDown);
    }
}
