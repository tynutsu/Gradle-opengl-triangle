package input;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The raw input source (Chapter 06 §6.8): the design must
 * allow a fake input source to be injected, so tests do not
 * need a real keyboard. {@link GlfwInputSource} is the real
 * one; tests use a fake that scripts key presses, stick
 * positions and hot-plug events frame by frame.
 *
 * <p>One {@link #poll()} call is one frame: it drains the
 * queued edge events (GLFW callbacks fire during the
 * previous frame's {@code swapBuffers}, so the queue holds
 * everything that happened since the last poll) and returns
 * a snapshot. A key pressed and released between two polls
 * is still seen: both edges are in the latched sets.
 */
public interface InputSource {

    /** A gamepad's state in one frame, from GLFW's standard gamepad mapping. */
    record GamepadState(
            /** True when a gamepad is connected in slot 1 (player 1). */
            boolean connected,
            /** The gamepad's name, or null when none is connected. */
            String name,
            /** The GLFW joystick GUID, or null when none is connected. */
            String guid,
            /** The gamepad buttons held right now. */
            Set<GamepadButton> buttonsDown,
            /** The raw axis values, −1..1 (triggers −1..1, rest −1). */
            Map<GamepadAxis, Float> axes,
            /** The hat (D-pad) directions held right now. */
            Set<HatDirection> hatsDown) {
        /** No gamepad connected. */
        public static GamepadState disconnected() {
            return new GamepadState(false, null, null, Set.of(), Map.of(), Set.of());
        }
    }

    /** A gamepad connect or disconnect event, from GLFW's joystick callback. */
    record GamepadEvent(
            /** The GLFW joystick id (0 is player 1). */
            int joystickId,
            /** True on connect, false on disconnect. */
            boolean connected,
            /** The joystick's name, or null on disconnect. */
            String name,
            /** The joystick's GUID, or null on disconnect. */
            String guid) {
    }

    /** One frame of raw input: the held sets, the latched edges, and the gamepad. */
    record RawFrame(
            /** GLFW key codes held right now. */
            Set<Integer> keysDown,
            /** Keys that went down since the last poll (latched — see §6.7a). */
            Set<Integer> keysPressed,
            /** Keys that went up since the last poll (latched — see §6.7a). */
            Set<Integer> keysReleased,
            /** GLFW mouse buttons held right now. */
            Set<Integer> mouseButtonsDown,
            /** Mouse buttons that went down since the last poll. */
            Set<Integer> mouseButtonsPressed,
            /** Mouse buttons that went up since the last poll. */
            Set<Integer> mouseButtonsReleased,
            /** Mouse movement since the last poll, in pixels (0, 0 when the cursor is captured and the window lost focus). */
            Vec2 mouseDelta,
            /** Scroll wheel movement since the last poll. */
            float scrollDelta,
            /** The player-1 gamepad's state. */
            GamepadState gamepad,
            /** Gamepad connect/disconnect events since the last poll. */
            List<GamepadEvent> gamepadEvents,
            /** True when the window lost focus since the last poll. */
            boolean focusLost,
            /** True when the window gained focus since the last poll. */
            boolean focusGained,
            /** The cursor position in window pixels, y-down (0, 0 is the top-left corner). */
            Vec2 cursorPosition) {
    }

    /** Drains the queued events and returns one frame of raw input. */
    RawFrame poll();

    /** Captures the cursor (hidden, locked to the window centre) or releases it. */
    void setCursorCaptured(boolean captured);

    /** True when the cursor is currently captured. */
    boolean isCursorCaptured();

    /**
     * Vibrates the gamepad for {@code seconds} at
     * {@code strength} 0..1 (Chapter 06 §6.9: a one-call API,
     * tuned per event later). A source that cannot rumble
     * reports {@code false} from {@link #rumbleSupported()}
     * and ignores the call.
     */
    void rumble(float strength, float seconds);

    /** True when this source can vibrate a gamepad. */
    boolean rumbleSupported();

    /** Enables raw mouse motion where the OS provides it (a no-op where it does not). */
    void setRawMouseMotion(boolean enabled);

    /** True when raw mouse motion is available on this OS. */
    boolean rawMouseMotionAvailable();
}
