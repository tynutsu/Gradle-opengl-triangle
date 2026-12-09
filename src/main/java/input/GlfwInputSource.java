package input;

import org.lwjgl.glfw.GLFWGamepadState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.lwjgl.glfw.GLFW.GLFW_CURSOR_DISABLED;
import static org.lwjgl.glfw.GLFW.GLFW_CURSOR_NORMAL;
import static org.lwjgl.glfw.GLFW.GLFW_HAT_CENTERED;
import static org.lwjgl.glfw.GLFW.GLFW_HAT_DOWN;
import static org.lwjgl.glfw.GLFW.GLFW_HAT_LEFT;
import static org.lwjgl.glfw.GLFW.GLFW_HAT_LEFT_DOWN;
import static org.lwjgl.glfw.GLFW.GLFW_HAT_LEFT_UP;
import static org.lwjgl.glfw.GLFW.GLFW_HAT_RIGHT;
import static org.lwjgl.glfw.GLFW.GLFW_HAT_RIGHT_DOWN;
import static org.lwjgl.glfw.GLFW.GLFW_HAT_RIGHT_UP;
import static org.lwjgl.glfw.GLFW.GLFW_HAT_UP;
import static org.lwjgl.glfw.GLFW.GLFW_JOYSTICK_1;
import static org.lwjgl.glfw.GLFW.GLFW_PRESS;
import static org.lwjgl.glfw.GLFW.GLFW_RAW_MOUSE_MOTION;
import static org.lwjgl.glfw.GLFW.GLFW_RELEASE;
import static org.lwjgl.glfw.GLFW.glfwGetCursorPos;
import static org.lwjgl.glfw.GLFW.glfwGetGamepadState;
import static org.lwjgl.glfw.GLFW.glfwGetJoystickGUID;
import static org.lwjgl.glfw.GLFW.glfwGetJoystickName;
import static org.lwjgl.glfw.GLFW.glfwJoystickIsGamepad;
import static org.lwjgl.glfw.GLFW.glfwJoystickPresent;
import static org.lwjgl.glfw.GLFW.glfwSetCursorPos;
import static org.lwjgl.glfw.GLFW.glfwSetInputMode;
import static org.lwjgl.glfw.GLFW.glfwSetJoystickCallback;
import static org.lwjgl.glfw.GLFW.glfwSetKeyCallback;
import static org.lwjgl.glfw.GLFW.glfwSetMouseButtonCallback;
import static org.lwjgl.glfw.GLFW.glfwSetScrollCallback;
import static org.lwjgl.glfw.GLFW.glfwSetWindowFocusCallback;

/**
 * The real input source (Chapter 06 §6.2): GLFW callbacks
 * into a queue, drained once per frame. GLFW's callbacks
 * fire during {@code glfwPollEvents}, which the backend runs
 * in {@code swapBuffers} at the end of the frame — so the
 * queue drained at the top of the next frame holds
 * everything that happened since the last poll, and a key
 * pressed and released between two polls is still seen
 * (§6.7a).
 *
 * <p>Gamepad buttons are the exception: GLFW has no button
 * callback, so they are polled from
 * {@code glfwGetGamepadState} and edges are computed by
 * comparing with the previous frame — a sub-frame tap on a
 * gamepad button can be missed. That is a GLFW limitation,
 * recorded in ADR 0012, not a queue bug.
 *
 * <p>Only one instance may exist per window: it installs the
 * key, mouse-button, scroll and focus callbacks. The
 * editor's {@code GlfwInputPoller} installs the scroll and
 * character callbacks, which do not overlap with these.
 */
public final class GlfwInputSource implements InputSource {

    private static final Logger LOGGER = LoggerFactory.getLogger(GlfwInputSource.class);

    private final long window;

    /** Keys pressed since the last poll (callback order preserved in the queue below). */
    private final List<InputEvent> eventQueue = new ArrayList<>();
    private final List<GamepadEvent> gamepadEvents = new ArrayList<>();
    private final Set<Integer> keysDown = new HashSet<>();
    private final Set<Integer> mouseButtonsDown = new HashSet<>();
    private float scrollAccumulated;
    private double lastCursorX;
    private double lastCursorY;
    private boolean cursorKnown;
    private boolean focusLost;
    private boolean focusGained;
    private boolean cursorCaptured;
    private boolean rumbleWarned;
    private boolean rawMouseMotion;

    /** One queued edge event, in arrival order. */
    private record InputEvent(Kind kind, int code, boolean pressed) {
        enum Kind { KEY, MOUSE_BUTTON }
    }

    /** Installs the GLFW callbacks on {@code window}. */
    public GlfwInputSource(long window) {
        if (window == 0) {
            throw new IllegalArgumentException("Input needs a real window handle");
        }
        this.window = window;
        glfwSetKeyCallback(window, (w, key, scancode, action, mods) -> {
            synchronized (eventQueue) {
                if (action == GLFW_PRESS) {
                    keysDown.add(key);
                    eventQueue.add(new InputEvent(InputEvent.Kind.KEY, key, true));
                } else if (action == GLFW_RELEASE) {
                    keysDown.remove(key);
                    eventQueue.add(new InputEvent(InputEvent.Kind.KEY, key, false));
                }
                // GLFW_REPEAT is not an edge: holding a key
                // must not re-trigger wasPressed.
            }
        });
        glfwSetMouseButtonCallback(window, (w, button, action, mods) -> {
            synchronized (eventQueue) {
                if (action == GLFW_PRESS) {
                    mouseButtonsDown.add(button);
                    eventQueue.add(new InputEvent(InputEvent.Kind.MOUSE_BUTTON, button, true));
                } else if (action == GLFW_RELEASE) {
                    mouseButtonsDown.remove(button);
                    eventQueue.add(new InputEvent(InputEvent.Kind.MOUSE_BUTTON, button, false));
                }
            }
        });
        glfwSetScrollCallback(window, (w, xOffset, yOffset) -> scrollAccumulated += (float) yOffset);
        glfwSetJoystickCallback((jid, event) -> {
            synchronized (gamepadEvents) {
                boolean connected = event == org.lwjgl.glfw.GLFW.GLFW_CONNECTED;
                gamepadEvents.add(new GamepadEvent(jid, connected,
                        connected ? glfwGetJoystickName(jid) : null,
                        connected ? glfwGetJoystickGUID(jid) : null));
            }
        });
        glfwSetWindowFocusCallback(window, (w, focused) -> {
            if (!focused) {
                // §6.7: a key held during Alt-Tab must not be
                // stuck down when the user returns — the
                // release event goes to the newly focused
                // window, so GLFW never sees it. The held
                // sets are cleared here, at the source, so
                // the next poll reports nothing held.
                keysDown.clear();
                mouseButtonsDown.clear();
                focusLost = true;
            } else {
                focusGained = true;
            }
        });
    }

    @Override
    public RawFrame poll() {
        List<InputEvent> events;
        List<GamepadEvent> padEvents;
        synchronized (eventQueue) {
            events = new ArrayList<>(eventQueue);
            eventQueue.clear();
        }
        synchronized (gamepadEvents) {
            padEvents = new ArrayList<>(gamepadEvents);
            gamepadEvents.clear();
        }
        // §6.7a: the queue drains in arrival order and both
        // edge flags are latched per frame — a press and a
        // release of the same key within one frame still set
        // wasPressed true for exactly one frame.
        Set<Integer> pressed = new HashSet<>();
        Set<Integer> released = new HashSet<>();
        Set<Integer> mousePressed = new HashSet<>();
        Set<Integer> mouseReleased = new HashSet<>();
        for (InputEvent event : events) {
            if (event.kind() == InputEvent.Kind.KEY) {
                (event.pressed() ? pressed : released).add(event.code());
            } else {
                (event.pressed() ? mousePressed : mouseReleased).add(event.code());
            }
        }
        double[] x = new double[1];
        double[] y = new double[1];
        glfwGetCursorPos(window, x, y);
        Vec2 mouseDelta = Vec2.ZERO;
        if (cursorKnown) {
            mouseDelta = new Vec2((float) (x[0] - lastCursorX), (float) (y[0] - lastCursorY));
        }
        lastCursorX = x[0];
        lastCursorY = y[0];
        cursorKnown = true;
        float scroll = scrollAccumulated;
        scrollAccumulated = 0;
        boolean lostFocus = focusLost;
        focusLost = false;
        boolean gainedFocus = focusGained;
        focusGained = false;
        return new RawFrame(Set.copyOf(keysDown), pressed, released,
                Set.copyOf(mouseButtonsDown), mousePressed, mouseReleased,
                mouseDelta, scroll, readGamepad(), padEvents, lostFocus, gainedFocus,
                new Vec2((float) x[0], (float) y[0]));
    }

    /** The player-1 gamepad's state, from GLFW's standard gamepad mapping. */
    private GamepadState readGamepad() {
        if (!glfwJoystickPresent(GLFW_JOYSTICK_1) || !glfwJoystickIsGamepad(GLFW_JOYSTICK_1)) {
            return GamepadState.disconnected();
        }
        GLFWGamepadState state = GLFWGamepadState.calloc();
        try {
            if (!glfwGetGamepadState(GLFW_JOYSTICK_1, state)) {
                return GamepadState.disconnected();
            }
            Set<GamepadButton> buttons = EnumSet.noneOf(GamepadButton.class);
            ByteBuffer rawButtons = state.buttons();
            for (GamepadButton button : GamepadButton.values()) {
                if (button.glfwButton() < rawButtons.capacity()
                        && rawButtons.get(button.glfwButton()) == GLFW_PRESS) {
                    buttons.add(button);
                }
            }
            Map<GamepadAxis, Float> axes = new EnumMap<>(GamepadAxis.class);
            FloatBuffer rawAxes = state.axes();
            for (GamepadAxis axis : GamepadAxis.values()) {
                if (axis.glfwAxis() < rawAxes.capacity()) {
                    axes.put(axis, rawAxes.get(axis.glfwAxis()));
                }
            }
            Set<HatDirection> hats = new HashSet<>();
            // The standard gamepad mapping exposes the D-pad
            // as buttons; the raw hats are read from the
            // joystick directly, so a hat binding works too.
            ByteBuffer rawHats = org.lwjgl.glfw.GLFW.glfwGetJoystickHats(GLFW_JOYSTICK_1);
            if (rawHats != null && rawHats.capacity() > 0) {
                hats.addAll(hatDirections(rawHats.get(0)));
            }
            return new GamepadState(true, glfwGetJoystickName(GLFW_JOYSTICK_1),
                    glfwGetJoystickGUID(GLFW_JOYSTICK_1), buttons, axes, hats);
        } finally {
            state.free();
        }
    }

    @Override
    public void setCursorCaptured(boolean captured) {
        cursorCaptured = captured;
        glfwSetInputMode(window, org.lwjgl.glfw.GLFW.GLFW_CURSOR,
                captured ? GLFW_CURSOR_DISABLED : GLFW_CURSOR_NORMAL);
        if (captured) {
            // Recentring avoids a jump in the first delta
            // after capture: the cursor is locked to the
            // window centre, so the next delta starts at 0.
            double[] x = new double[1];
            double[] y = new double[1];
            glfwGetCursorPos(window, x, y);
            lastCursorX = x[0];
            lastCursorY = y[0];
            cursorKnown = true;
        }
    }

    @Override
    public boolean isCursorCaptured() {
        return cursorCaptured;
    }

    @Override
    public void rumble(float strength, float seconds) {
        // GLFW 3.4 (the LWJGL 3.4.1 binding) exposes no
        // joystick rumble API — the one-call API exists in
        // InputManager, but on this platform it cannot
        // vibrate. One WARN, then silence: a game that
        // spams the log every collect would be worse than a
        // game that does not rumble.
        if (!rumbleWarned) {
            rumbleWarned = true;
            LOGGER.warn("Rumble is not supported by this GLFW build (no rumble API); "
                    + "rumble(strength, seconds) is a no-op");
        }
    }

    @Override
    public boolean rumbleSupported() {
        return false;
    }

    @Override
    public void setRawMouseMotion(boolean enabled) {
        if (!rawMouseMotionAvailable()) {
            if (enabled) {
                LOGGER.info("Raw mouse motion is not available on this OS; using cooked mouse motion");
            }
            rawMouseMotion = false;
            return;
        }
        glfwSetInputMode(window, GLFW_RAW_MOUSE_MOTION, enabled ? 1 : 0);
        rawMouseMotion = enabled;
    }

    @Override
    public boolean rawMouseMotionAvailable() {
        return org.lwjgl.glfw.GLFW.glfwRawMouseMotionSupported();
    }

    /** The directions a raw GLFW hat value holds. */
    private static Set<HatDirection> hatDirections(int hatValue) {
        return switch (hatValue) {
            case GLFW_HAT_CENTERED -> Set.of();
            case GLFW_HAT_UP -> Set.of(HatDirection.UP);
            case GLFW_HAT_RIGHT -> Set.of(HatDirection.RIGHT);
            case GLFW_HAT_DOWN -> Set.of(HatDirection.DOWN);
            case GLFW_HAT_LEFT -> Set.of(HatDirection.LEFT);
            case GLFW_HAT_RIGHT_UP -> Set.of(HatDirection.RIGHT, HatDirection.UP, HatDirection.RIGHT_UP);
            case GLFW_HAT_RIGHT_DOWN -> Set.of(HatDirection.RIGHT, HatDirection.DOWN, HatDirection.RIGHT_DOWN);
            case GLFW_HAT_LEFT_UP -> Set.of(HatDirection.LEFT, HatDirection.UP, HatDirection.LEFT_UP);
            case GLFW_HAT_LEFT_DOWN -> Set.of(HatDirection.LEFT, HatDirection.DOWN, HatDirection.LEFT_DOWN);
            default -> Set.of();
        };
    }
}
