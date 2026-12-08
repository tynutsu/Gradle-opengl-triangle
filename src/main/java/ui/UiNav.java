package ui;

import input.InputAction;
import input.InputManager;

/**
 * One frame of menu navigation (Chapter 08 §8.2): the edges
 * the focus model consumes — from the keyboard (arrow keys /
 * Tab / Enter), the gamepad (D-pad or left stick / A / B) or
 * the mouse wheel. The game builds one from the
 * {@link input.InputManager} (move actions navigate, Jump
 * confirms, Pause goes back); the editor leaves it idle and
 * navigates from {@link UiInput#keysPressed()} alone. Plain
 * data, like {@link UiInput}; all six are edges, never held.
 */
public record UiNav(boolean up, boolean down, boolean left, boolean right,
                    boolean confirm, boolean back) {

    /** No navigation input this frame. */
    public static UiNav idle() {
        return new UiNav(false, false, false, false, false, false);
    }

    /**
     * Navigation from the action map: the move actions steer
     * (WASD on keyboard, the left stick on a gamepad), Jump
     * confirms (Space / gamepad A) and Pause goes back
     * (Esc / P / gamepad Start). Arrow keys and Tab arrive
     * through {@link UiInput#keysPressed()} as well, so a
     * keyboard works either way.
     */
    public static UiNav fromInput(InputManager input) {
        if (input == null) {
            return idle();
        }
        return new UiNav(
                input.wasPressed(InputAction.MOVE_FORWARD),
                input.wasPressed(InputAction.MOVE_BACK),
                input.wasPressed(InputAction.MOVE_LEFT),
                input.wasPressed(InputAction.MOVE_RIGHT),
                input.wasPressed(InputAction.JUMP),
                input.wasPressed(InputAction.PAUSE));
    }

    /** True when any navigation edge fired this frame. */
    public boolean any() {
        return up || down || left || right || confirm || back;
    }
}
