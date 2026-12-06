package ui.minimal;

import java.util.Set;

/**
 * One frame of input for the immediate-mode UI (Chapter 04 §4.2).
 * Plain data, no GLFW: the editor translates GLFW state into this
 * record, and tests construct it directly to script clicks, drags
 * and keystrokes. Coordinates are window pixels, y-down from the
 * top-left — the same space {@link UiRect} lives in.
 *
 * <p>Key names are strings ({@code "BACKSPACE"}, {@code "ENTER"},
 * {@code "ESCAPE"}, {@code "LEFT"}, {@code "RIGHT"}, {@code "DELETE"},
 * {@code "HOME"}, {@code "END"}) so this package never imports GLFW.
 * {@code keysPressed} are edges — keys that went down this frame —
 * while {@code keysDown} are held keys. {@code typedText} is the
 * printable text typed this frame (from the OS char callback), used
 * by text fields.
 */
public record UiInput(
        float mouseX,
        float mouseY,
        boolean leftDown,
        boolean leftClicked,
        boolean leftReleased,
        boolean middleDown,
        boolean rightDown,
        float scrollY,
        Set<String> keysDown,
        Set<String> keysPressed,
        String typedText,
        boolean shiftDown,
        boolean ctrlDown) {

    public UiInput {
        keysDown = keysDown == null ? Set.of() : Set.copyOf(keysDown);
        keysPressed = keysPressed == null ? Set.of() : Set.copyOf(keysPressed);
        typedText = typedText == null ? "" : typedText;
    }

    /** An idle frame: no mouse, no keys, nothing typed. */
    public static UiInput idle() {
        return new UiInput(0, 0, false, false, false, false, false, 0,
                Set.of(), Set.of(), "", false, false);
    }

    /** This input with the mouse moved to (x, y), everything else unchanged. */
    public UiInput withMouse(float x, float y) {
        return new UiInput(x, y, leftDown, leftClicked, leftReleased, middleDown, rightDown,
                scrollY, keysDown, keysPressed, typedText, shiftDown, ctrlDown);
    }
}
