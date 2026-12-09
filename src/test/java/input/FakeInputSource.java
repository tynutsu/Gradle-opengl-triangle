package input;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A scriptable input source for tests (Chapter 06 §6.8):
 * the design must allow a fake input source to be
 * injected, so tests do not need a real keyboard. Each
 * method scripts what the next {@link #poll()} returns;
 * the latched edge sets are cleared by each poll, while
 * the held sets persist until released.
 */
public final class FakeInputSource implements InputSource {

    /** One recorded rumble call. */
    public record RumbleCall(float strength, float seconds) {
    }

    private final Set<Integer> keysDown = new HashSet<>();
    private final Set<Integer> keysPressed = new HashSet<>();
    private final Set<Integer> keysReleased = new HashSet<>();
    private final Set<Integer> mouseButtonsDown = new HashSet<>();
    private final Set<Integer> mouseButtonsPressed = new HashSet<>();
    private final Set<Integer> mouseButtonsReleased = new HashSet<>();
    private Vec2 mouseDelta = Vec2.ZERO;
    private float scrollDelta;
    /** The cursor position in window pixels, y-down (0, 0 is the top-left corner). */
    private Vec2 cursorPosition = Vec2.ZERO;
    private GamepadState gamepad = GamepadState.disconnected();
    private final List<GamepadEvent> gamepadEvents = new ArrayList<>();
    private boolean focusLost;
    private boolean focusGained;
    private boolean cursorCaptured;
    private boolean rawMouseMotionAvailable = true;
    private final List<RumbleCall> rumbleCalls = new ArrayList<>();

    /** Presses a key (held until {@link #releaseKey(int)}). */
    public void pressKey(int glfwKeyCode) {
        keysDown.add(glfwKeyCode);
        keysPressed.add(glfwKeyCode);
    }

    /** Releases a key. */
    public void releaseKey(int glfwKeyCode) {
        keysDown.remove(glfwKeyCode);
        keysReleased.add(glfwKeyCode);
    }

    /**
     * Presses and releases a key within one frame (§6.7a):
     * both edges are latched for the next poll, and the key
     * is never in the held set.
     */
    public void pressAndReleaseKey(int glfwKeyCode) {
        keysPressed.add(glfwKeyCode);
        keysReleased.add(glfwKeyCode);
    }

    /** Presses a mouse button (held until released). */
    public void pressMouseButton(int glfwButton) {
        mouseButtonsDown.add(glfwButton);
        mouseButtonsPressed.add(glfwButton);
    }

    /** Releases a mouse button. */
    public void releaseMouseButton(int glfwButton) {
        mouseButtonsDown.remove(glfwButton);
        mouseButtonsReleased.add(glfwButton);
    }

    /** Presses and releases a mouse button within one frame. */
    public void pressAndReleaseMouseButton(int glfwButton) {
        mouseButtonsPressed.add(glfwButton);
        mouseButtonsReleased.add(glfwButton);
    }

    /** Sets the mouse movement the next poll reports, in pixels. */
    public void setMouseDelta(float x, float y) {
        mouseDelta = new Vec2(x, y);
    }

    /** Sets the scroll wheel movement the next poll reports. */
    public void setScrollDelta(float scroll) {
        scrollDelta = scroll;
    }

    /** Sets the cursor position in window pixels, y-down, that the next poll reports. */
    public void setCursorPosition(float x, float y) {
        cursorPosition = new Vec2(x, y);
    }

    /** Replaces the gamepad state wholesale. */
    public void setGamepad(GamepadState state) {
        gamepad = state;
    }

    /** Connects a gamepad with no buttons held and centred sticks. */
    public void connectGamepad(String name, String guid) {
        Map<GamepadAxis, Float> axes = new EnumMap<>(GamepadAxis.class);
        for (GamepadAxis axis : GamepadAxis.values()) {
            axes.put(axis, axis.isTrigger() ? -1f : 0f);
        }
        gamepad = new GamepadState(true, name, guid, Set.of(), axes, Set.of());
        gamepadEvents.add(new GamepadEvent(0, true, name, guid));
    }

    /** Sets one gamepad axis value (sticks −1..1, triggers −1..1 with rest −1). */
    public void setGamepadAxis(GamepadAxis axis, float value) {
        Map<GamepadAxis, Float> axes = new HashMap<>(gamepad.axes());
        axes.put(axis, value);
        gamepad = new GamepadState(gamepad.connected(), gamepad.name(), gamepad.guid(),
                gamepad.buttonsDown(), axes, gamepad.hatsDown());
    }

    /** Sets the gamepad buttons held right now. */
    public void setGamepadButtons(Set<GamepadButton> buttons) {
        gamepad = new GamepadState(gamepad.connected(), gamepad.name(), gamepad.guid(),
                Set.copyOf(buttons), gamepad.axes(), gamepad.hatsDown());
    }

    /** Sets the hat directions held right now. */
    public void setGamepadHats(Set<HatDirection> hats) {
        gamepad = new GamepadState(gamepad.connected(), gamepad.name(), gamepad.guid(),
                gamepad.buttonsDown(), gamepad.axes(), Set.copyOf(hats));
    }

    /** Disconnects the gamepad. */
    public void disconnectGamepad() {
        gamepadEvents.add(new GamepadEvent(0, false, null, null));
        gamepad = GamepadState.disconnected();
    }

    /**
     * Reports a window focus loss on the next poll. Held keys
     * and mouse buttons are released (with edges), as the
     * real source does: a key held during Alt-Tab must not
     * be stuck down when the user returns.
     */
    public void loseFocus() {
        for (int key : new HashSet<>(keysDown)) {
            keysReleased.add(key);
        }
        keysDown.clear();
        for (int button : new HashSet<>(mouseButtonsDown)) {
            mouseButtonsReleased.add(button);
        }
        mouseButtonsDown.clear();
        focusLost = true;
    }

    /** Reports a window focus gain on the next poll. */
    public void gainFocus() {
        focusGained = true;
    }

    /** The rumble calls recorded so far. */
    public List<RumbleCall> rumbleCalls() {
        return List.copyOf(rumbleCalls);
    }

    /** Whether raw mouse motion is reported as available. */
    public void setRawMouseMotionAvailable(boolean available) {
        rawMouseMotionAvailable = available;
    }

    @Override
    public RawFrame poll() {
        RawFrame frame = new RawFrame(Set.copyOf(keysDown), Set.copyOf(keysPressed),
                Set.copyOf(keysReleased), Set.copyOf(mouseButtonsDown),
                Set.copyOf(mouseButtonsPressed), Set.copyOf(mouseButtonsReleased),
                mouseDelta, scrollDelta, gamepad, List.copyOf(gamepadEvents), focusLost, focusGained,
                cursorPosition);
        keysPressed.clear();
        keysReleased.clear();
        mouseButtonsPressed.clear();
        mouseButtonsReleased.clear();
        mouseDelta = Vec2.ZERO;
        scrollDelta = 0;
        gamepadEvents.clear();
        focusLost = false;
        focusGained = false;
        return frame;
    }

    @Override
    public void setCursorCaptured(boolean captured) {
        cursorCaptured = captured;
    }

    @Override
    public boolean isCursorCaptured() {
        return cursorCaptured;
    }

    @Override
    public void rumble(float strength, float seconds) {
        rumbleCalls.add(new RumbleCall(strength, seconds));
    }

    @Override
    public boolean rumbleSupported() {
        return true;
    }

    @Override
    public void setRawMouseMotion(boolean enabled) {
        // Recorded nowhere: the fake always "supports" it when flagged.
    }

    @Override
    public boolean rawMouseMotionAvailable() {
        return rawMouseMotionAvailable;
    }
}
