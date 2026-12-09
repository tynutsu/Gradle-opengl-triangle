package input;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The input manager (Chapter 06 §6.2–§6.4): one poll per
 * frame, in one place, at the top of the frame, before any
 * system reads input — which is what makes "pressed this
 * frame" deterministic. GLFW callbacks record edge events
 * into a queue (see {@link GlfwInputSource}); this class
 * drains the queue, derives the per-action state, and
 * applies dead zones, response curves and calibration.
 *
 * <p>Per action, per frame: {@code down} (held),
 * {@code pressed} (down now, up last frame) and
 * {@code released} (up now, down last frame).
 * {@code pressed}/{@code released} are true for exactly one
 * frame. A system that reads {@code wasPressed("jump")} in
 * its update and then reads it again later in the same
 * frame gets the same answer — the state is a snapshot, not
 * a live query that changes mid-frame. A press and a
 * release of the same key within one frame still set
 * {@code wasPressed} true for exactly one frame (§6.7a):
 * the queue drains in arrival order and both edge flags are
 * latched.
 *
 * <p>Gamepad buttons are the one exception to the queue
 * guarantee: GLFW has no button callback, so they are
 * polled and their edges are computed against the previous
 * frame — a sub-frame tap on a gamepad button can be
 * missed. That is a GLFW limitation, recorded in ADR 0012.
 *
 * <p>Text input (typing a name, a save slot) suspends game
 * actions — except Pause — while a text field has focus
 * (§6.4): {@link #setTextInputActive(boolean)}. The editor
 * calls it from the focused text field.
 */
public final class InputManager {

    private static final Logger LOGGER = LoggerFactory.getLogger(InputManager.class);

    /** Radians of look per pixel of mouse movement at sensitivity 1.0. */
    public static final float MOUSE_LOOK_RADIANS_PER_PIXEL = 0.0022f;
    /** Radians of look per second at full right-stick deflection (180°/s). */
    public static final float GAMEPAD_LOOK_RADIANS_PER_SECOND = (float) Math.PI;
    /** A stick direction counts as "held" for a move key above this processed magnitude. */
    public static final float AXIS_BUTTON_THRESHOLD = 0.05f;

    /** Which device provided input most recently (the HUD/settings indicator). */
    public enum Device {
        KEYBOARD, MOUSE, GAMEPAD
    }

    private final InputSource source;
    private final ActionMap actionMap;
    private final InputSettings settings;
    private final CalibrationStore calibrations;
    private final KeyNames keyNames;

    private final Map<InputAction, Boolean> down = new EnumMap<>(InputAction.class);
    private final Map<InputAction, Boolean> pressed = new EnumMap<>(InputAction.class);
    private final Map<InputAction, Boolean> released = new EnumMap<>(InputAction.class);
    private final Map<InputAction, Float> axisMagnitude = new EnumMap<>(InputAction.class);

    private Set<GamepadButton> previousGamepadButtons = Set.of();
    private Set<HatDirection> previousHats = Set.of();
    private InputSource.GamepadState gamepad = InputSource.GamepadState.disconnected();
    private InputCalibration activeCalibration;
    private boolean gamepadWasConnected;

    private Vec2 lookDelta = Vec2.ZERO;
    private float scrollDelta;
    /** The cursor position in window pixels, y-down, at the last update (0, 0 is the top-left corner). */
    private Vec2 cursorPosition = Vec2.ZERO;
    private Device lastInputDevice = Device.KEYBOARD;
    private final List<String> toasts = new ArrayList<>();
    private final List<Runnable> focusLostListeners = new ArrayList<>();
    private final List<Runnable> focusGainedListeners = new ArrayList<>();
    private boolean textInputActive;
    private boolean sprintToggled;
    private float rumbleRemainingSeconds;
    /** The raw edges of the last update, for the rebind capture (which needs any key, not an action). */
    private Set<Integer> rawKeysPressed = Set.of();
    /** The raw keys held down at the last update (the free camera's Q/E fly keys read this). */
    private Set<Integer> rawKeysDown = Set.of();
    private Set<Integer> rawMouseButtonsPressed = Set.of();
    private Set<GamepadButton> rawGamepadButtonsPressed = Set.of();
    private Vec2 rawMouseDelta = Vec2.ZERO;

    /**
     * Creates the manager over a source. The action map is
     * usually loaded from {@code config/default-bindings.json}
     * or a profile; the settings from user settings; the
     * calibrations from {@code config/input-calibration.json}.
     */
    public InputManager(InputSource source, ActionMap actionMap,
                        InputSettings settings, CalibrationStore calibrations, KeyNames keyNames) {
        if (source == null || actionMap == null || settings == null
                || calibrations == null || keyNames == null) {
            throw new IllegalArgumentException("InputManager needs a source, action map, settings, "
                    + "calibrations and key names");
        }
        this.source = source;
        this.actionMap = actionMap;
        this.settings = settings;
        this.calibrations = calibrations;
        this.keyNames = keyNames;
    }

    /** The action map this manager reads. */
    public ActionMap actionMap() {
        return actionMap;
    }

    /** The input settings (sensitivity, dead zones, profile). */
    public InputSettings settings() {
        return settings;
    }

    /** The key-name provider (layout labels for the UI). */
    public KeyNames keyNames() {
        return keyNames;
    }

    /** True when the named action is held right now. */
    public boolean isDown(InputAction action) {
        if (textInputActive && action != InputAction.PAUSE) {
            return false;
        }
        if (action == InputAction.SPRINT && settingsSprintToggle()) {
            return sprintToggled;
        }
        return down.getOrDefault(action, false);
    }

    /** True when the named action went down this frame (exactly one frame). */
    public boolean wasPressed(InputAction action) {
        if (textInputActive && action != InputAction.PAUSE) {
            return false;
        }
        return pressed.getOrDefault(action, false);
    }

    /** True when the named action went up this frame (exactly one frame). */
    public boolean wasReleased(InputAction action) {
        if (textInputActive && action != InputAction.PAUSE) {
            return false;
        }
        return released.getOrDefault(action, false);
    }

    /**
     * The analogue value of an action, −1..1: for a button
     * action 1 while held and 0 otherwise; for {@code LOOK}
     * the horizontal look delta this frame. The combined
     * move vector is {@link #moveVector()}, the full look
     * delta {@link #lookDelta()}.
     */
    public float axisValue(InputAction action) {
        if (action == InputAction.LOOK) {
            return lookDelta.x();
        }
        return axisMagnitude.getOrDefault(action, isDown(action) ? 1f : 0f);
    }

    /** The combined move vector this frame: x = right − left, y = forward − back, normalised. */
    public Vec2 moveVector() {
        // The per-action magnitude already takes the max
        // across bindings — 1 for a held digital key, the
        // dead-zoned analogue value for a stick — so the
        // vector is the analogue value when a stick drives
        // it, never the digital 1 over the top of it.
        float right = axisMagnitude.getOrDefault(InputAction.MOVE_RIGHT, 0f);
        float left = axisMagnitude.getOrDefault(InputAction.MOVE_LEFT, 0f);
        float forward = axisMagnitude.getOrDefault(InputAction.MOVE_FORWARD, 0f);
        float back = axisMagnitude.getOrDefault(InputAction.MOVE_BACK, 0f);
        Vec2 vector = new Vec2(right - left, forward - back);
        return vector.magnitude() > 1 ? vector.normalised() : vector;
    }

    /** This frame's look delta in radians (x = yaw, y = pitch), after sensitivity and invert-Y. */
    public Vec2 lookDelta() {
        return lookDelta;
    }

    /** The cursor position in window pixels, y-down, at the last update (0, 0 is the top-left corner). */
    public Vec2 cursorPosition() {
        return cursorPosition;
    }

    /** This frame's scroll wheel delta. */
    public float scrollDelta() {
        return scrollDelta;
    }

    /** The device that provided input most recently. */
    public Device lastInputDevice() {
        return lastInputDevice;
    }

    /** True when the player-1 gamepad is connected. */
    public boolean gamepadConnected() {
        return gamepad.connected();
    }

    /** The connected gamepad's name, or null. */
    public String gamepadName() {
        return gamepad.name();
    }

    /** The connected gamepad's GUID, or null. */
    public String gamepadGuid() {
        return gamepad.guid();
    }

    /** Toasts queued since the last drain (hot-plug messages). */
    public List<String> drainToasts() {
        List<String> drained = new ArrayList<>(toasts);
        toasts.clear();
        return drained;
    }

    /** Registers a listener run when the window loses focus (the game auto-pauses there). */
    public void addFocusLostListener(Runnable listener) {
        focusLostListeners.add(listener);
    }

    /** Registers a listener run when the window gains focus (a focus-loss pause resumes there). */
    public void addFocusGainedListener(Runnable listener) {
        focusGainedListeners.add(listener);
    }

    /** The GLFW key codes pressed this frame (any key — the rebind capture reads this). */
    public Set<Integer> rawKeysPressed() {
        return rawKeysPressed;
    }

    /** The GLFW key codes held down at the last update (any key — the free camera's fly keys read this). */
    public Set<Integer> rawKeysDown() {
        return rawKeysDown;
    }

    /** The mouse buttons pressed this frame (the rebind capture reads this). */
    public Set<Integer> rawMouseButtonsPressed() {
        return rawMouseButtonsPressed;
    }

    /** The gamepad buttons pressed this frame (the rebind capture reads this). */
    public Set<GamepadButton> rawGamepadButtonsPressed() {
        return rawGamepadButtonsPressed;
    }

    /** This frame's raw mouse movement in pixels (the rebind capture reads this). */
    public Vec2 rawMouseDelta() {
        return rawMouseDelta;
    }

    /** The left stick's raw value this frame (−1..1, uncalibrated — the calibration UI reads this). */
    public Vec2 leftStickRaw() {
        return new Vec2(
                gamepad.axes().getOrDefault(GamepadAxis.LEFT_X, 0f),
                gamepad.axes().getOrDefault(GamepadAxis.LEFT_Y, 0f));
    }

    /** The right stick's raw value this frame (−1..1, uncalibrated — the calibration UI reads this). */
    public Vec2 rightStickRaw() {
        return new Vec2(
                gamepad.axes().getOrDefault(GamepadAxis.RIGHT_X, 0f),
                gamepad.axes().getOrDefault(GamepadAxis.RIGHT_Y, 0f));
    }

    /** Whether a text field has focus: game actions (except Pause) are suspended while true. */
    public boolean isTextInputActive() {
        return textInputActive;
    }

    /** Sets whether a text field has focus (see §6.4). */
    public void setTextInputActive(boolean active) {
        textInputActive = active;
    }

    /** Captures the cursor (gameplay) or releases it (menus). */
    public void setCursorCaptured(boolean captured) {
        source.setCursorCaptured(captured);
    }

    /** True when the cursor is currently captured. */
    public boolean isCursorCaptured() {
        return source.isCursorCaptured();
    }

    /** True when this platform can vibrate a gamepad. */
    public boolean rumbleSupported() {
        return source.rumbleSupported();
    }

    /**
     * Vibrates the gamepad for {@code seconds} at
     * {@code strength} 0..1 (Chapter 06 §6.9: one call, tuned
     * per event later). A second call while rumbling
     * replaces the first. On a platform without rumble the
     * source logs once and ignores the call.
     */
    public void rumble(float strength, float seconds) {
        if (strength <= 0 || seconds <= 0) {
            return;
        }
        source.rumble(Math.min(1, strength), seconds);
        rumbleRemainingSeconds = seconds;
    }

    /** True while a rumble started by {@link #rumble(float, float)} is still running. */
    public boolean isRumbling() {
        return rumbleRemainingSeconds > 0;
    }

    /**
     * One frame of input: drains the source's queue and
     * derives the per-action state. Call once per frame, at
     * the top of the frame, before any system reads input.
     */
    public void update(float deltaSeconds) {
        InputSource.RawFrame frame = source.poll();
        rumbleRemainingSeconds = Math.max(0, rumbleRemainingSeconds - deltaSeconds);
        scrollDelta = frame.scrollDelta();
        cursorPosition = frame.cursorPosition();
        rawKeysPressed = frame.keysPressed();
        rawKeysDown = frame.keysDown();
        rawMouseButtonsPressed = frame.mouseButtonsPressed();
        rawMouseDelta = frame.mouseDelta();

        if (frame.focusLost()) {
            onFocusLost();
        }
        if (frame.focusGained()) {
            for (Runnable listener : focusGainedListeners) {
                listener.run();
            }
        }
        handleGamepadEvents(frame);
        gamepad = frame.gamepad();
        rawGamepadButtonsPressed = new HashSet<>(gamepad.buttonsDown());
        rawGamepadButtonsPressed.removeAll(previousGamepadButtons);
        if (gamepad.connected() && !gamepadWasConnected) {
            // Connected between polls (the callback fired
            // after the last poll, or the gamepad was already
            // there at startup): the same handling as the
            // event, so a controller plugged in before launch
            // still gets its calibration.
            onGamepadConnected(gamepad);
        } else if (!gamepad.connected() && gamepadWasConnected) {
            onGamepadDisconnected();
        }
        gamepadWasConnected = gamepad.connected();

        computeActionStates(frame);
        computeLook(frame, deltaSeconds);
        updateLastInputDevice(frame);
        previousGamepadButtons = gamepad.buttonsDown();
        previousHats = gamepad.hatsDown();
    }

    /** Focus loss: every held key is released in the input state, and the listeners run. */
    private void onFocusLost() {
        down.clear();
        pressed.clear();
        released.clear();
        axisMagnitude.clear();
        previousGamepadButtons = Set.of();
        previousHats = Set.of();
        if (isCursorCaptured()) {
            source.setCursorCaptured(false);
        }
        for (Runnable listener : focusLostListeners) {
            listener.run();
        }
        LOGGER.info("Window lost focus: held keys released, cursor released");
    }

    private void handleGamepadEvents(InputSource.RawFrame frame) {
        for (InputSource.GamepadEvent event : frame.gamepadEvents()) {
            // Player 1 only: a second controller's events are
            // listed in settings, never toasted here.
            if (event.joystickId() != 0) {
                continue;
            }
            if (event.connected()) {
                LOGGER.info("Controller connected: {} ({})", event.name(), event.guid());
                toasts.add("Controller connected: " + event.name());
            }
            // A disconnect toast comes from
            // onGamepadDisconnected (the state change), not
            // from the event — one toast per disconnect.
        }
    }

    private void onGamepadConnected(InputSource.GamepadState state) {
        activeCalibration = state.guid() == null ? null : calibrations.forGuid(state.guid());
        if (activeCalibration != null) {
            LOGGER.info("Applied calibration for controller '{}' ({})", state.name(), state.guid());
            if (activeCalibration.heavilyWorn()) {
                toasts.add("Controller stick heavily worn — consider increasing dead zone");
            }
        }
    }

    private void onGamepadDisconnected() {
        activeCalibration = null;
        // The keyboard bindings are untouched: unplugging
        // the gamepad never unbinds the keyboard (§6.6).
        if (lastInputDevice == Device.GAMEPAD) {
            lastInputDevice = Device.KEYBOARD;
        }
        toasts.add("Controller disconnected — keyboard active");
    }

    /** The per-action held/pressed/released state from this frame's raw input. */
    private void computeActionStates(InputSource.RawFrame frame) {
        for (InputAction action : InputAction.values()) {
            if (action == InputAction.LOOK) {
                continue;
            }
            boolean wasDown = down.getOrDefault(action, false);
            boolean nowDown = false;
            boolean edgePressed = false;
            boolean edgeReleased = false;
            float magnitude = 0;
            for (InputBinding binding : actionMap.bindingsFor(action)) {
                BindingState state = bindingState(binding, frame);
                nowDown |= state.held();
                edgePressed |= state.pressed();
                edgeReleased |= state.released();
                magnitude = Math.max(magnitude, state.magnitude());
            }
            boolean nowPressed;
            boolean nowReleased;
            if (textInputActive && action != InputAction.PAUSE) {
                nowDown = false;
                nowPressed = false;
                nowReleased = false;
                magnitude = 0;
            } else {
                // §6.7a: the latched edges come from the queue,
                // so a press and a release of the same key
                // within one frame set wasPressed AND
                // wasReleased true for exactly that one frame —
                // `down` is the physical held state, so the
                // next frame sees wasDown false and reports
                // neither edge again.
                nowPressed = edgePressed || (!wasDown && nowDown);
                nowReleased = edgeReleased || (wasDown && !nowDown);
            }
            down.put(action, nowDown);
            pressed.put(action, nowPressed);
            released.put(action, nowReleased);
            axisMagnitude.put(action, magnitude);
        }
        // Sprint-as-toggle (Accessible profile): each press flips the held state.
        if (settingsSprintToggle() && pressed.getOrDefault(InputAction.SPRINT, false)) {
            sprintToggled = !sprintToggled;
        }
    }

    /** Whether the active profile makes sprint a toggle (the Accessible profile does). */
    private boolean settingsSprintToggle() {
        return settings.sprintToggle();
    }

    /**
     * One binding's state this frame: physically held, and
     * the latched edges. Keyboard and mouse edges come from
     * the callback queue (so a sub-frame tap is kept);
     * gamepad button edges are computed against the previous
     * frame's polled state (GLFW has no button callback).
     */
    private BindingState bindingState(InputBinding binding, InputSource.RawFrame frame) {
        return switch (binding) {
            case InputBinding.KeyBinding key -> new BindingState(
                    frame.keysDown().contains(key.glfwKeyCode()),
                    frame.keysPressed().contains(key.glfwKeyCode()),
                    frame.keysReleased().contains(key.glfwKeyCode()),
                    frame.keysDown().contains(key.glfwKeyCode()) ? 1f : 0f);
            case InputBinding.MouseButtonBinding mouse -> new BindingState(
                    frame.mouseButtonsDown().contains(mouse.glfwButton()),
                    frame.mouseButtonsPressed().contains(mouse.glfwButton()),
                    frame.mouseButtonsReleased().contains(mouse.glfwButton()),
                    frame.mouseButtonsDown().contains(mouse.glfwButton()) ? 1f : 0f);
            case InputBinding.MouseAxisBinding ignored -> new BindingState(false, false, false, 0);
            case InputBinding.GamepadButtonBinding gamepadButton -> {
                boolean held = gamepad.buttonsDown().contains(gamepadButton.button());
                yield new BindingState(held,
                        held && !previousGamepadButtons.contains(gamepadButton.button()),
                        !held && previousGamepadButtons.contains(gamepadButton.button()),
                        held ? 1f : 0f);
            }
            case InputBinding.GamepadAxisBinding gamepadAxis -> {
                float value = gamepadAxisValue(gamepadAxis);
                yield new BindingState(Math.abs(value) > AXIS_BUTTON_THRESHOLD,
                        false, false, Math.abs(value));
            }
            case InputBinding.GamepadHatBinding hat -> {
                boolean held = gamepad.hatsDown().contains(hat.direction());
                yield new BindingState(held,
                        held && !previousHats.contains(hat.direction()),
                        !held && previousHats.contains(hat.direction()),
                        0);
            }
        };
    }

    /**
     * A gamepad axis's processed value this frame: trigger
     * normalised to 0..1 with the trigger dead zone, stick
     * calibrated then dead-zoned and curved, direction
     * applied (POSITIVE keeps the positive half, NEGATIVE
     * the negative half, FULL the whole axis).
     */
    private float gamepadAxisValue(InputBinding.GamepadAxisBinding binding) {
        Float raw = gamepad.axes().get(binding.axis());
        if (raw == null) {
            return 0;
        }
        float value = raw;
        if (binding.axis().isTrigger()) {
            // GLFW triggers rest at −1; normalise to 0..1.
            value = (value + 1) / 2;
            value = DeadZone.trigger(value, settings.triggerDeadZone());
        } else {
            value = calibratedStickValue(binding.axis(), value);
            value = DeadZone.radial(value, settings.deadZone());
            value = Math.copySign(settings.responseCurve().apply(Math.abs(value)), value);
        }
        return switch (binding.direction()) {
            case FULL -> value;
            case POSITIVE -> Math.max(0, value);
            case NEGATIVE -> Math.min(0, value);
        };
    }

    /** One stick axis with its device's calibration applied (rest offset removed). */
    private float calibratedStickValue(GamepadAxis axis, float raw) {
        if (activeCalibration == null) {
            return raw;
        }
        Vec2 left = new Vec2(
                gamepad.axes().getOrDefault(GamepadAxis.LEFT_X, 0f),
                gamepad.axes().getOrDefault(GamepadAxis.LEFT_Y, 0f));
        Vec2 right = new Vec2(
                gamepad.axes().getOrDefault(GamepadAxis.RIGHT_X, 0f),
                gamepad.axes().getOrDefault(GamepadAxis.RIGHT_Y, 0f));
        return switch (axis) {
            case LEFT_X -> activeCalibration.applyLeft(left).x();
            case LEFT_Y -> activeCalibration.applyLeft(left).y();
            case RIGHT_X -> activeCalibration.applyRight(right).x();
            case RIGHT_Y -> activeCalibration.applyRight(right).y();
            default -> raw;
        };
    }

    /** This frame's look delta: mouse movement plus the right stick, after sensitivity and invert-Y. */
    private void computeLook(InputSource.RawFrame frame, float deltaSeconds) {
        float mouseX = 0;
        float mouseY = 0;
        float stickYaw = 0;
        float stickPitch = 0;
        for (InputBinding binding : actionMap.bindingsFor(InputAction.LOOK)) {
            if (binding instanceof InputBinding.MouseAxisBinding mouseAxis) {
                if (mouseAxis.axis() == InputBinding.MouseAxisBinding.Axis.X) {
                    mouseX += frame.mouseDelta().x();
                } else {
                    mouseY += frame.mouseDelta().y();
                }
            } else if (binding instanceof InputBinding.GamepadAxisBinding gamepadAxis) {
                // The stick is a rate: full deflection turns
                // at GAMEPAD_LOOK_RADIANS_PER_SECOND.
                float rate = gamepadAxisValue(gamepadAxis)
                        * GAMEPAD_LOOK_RADIANS_PER_SECOND * deltaSeconds;
                if (gamepadAxis.axis() == GamepadAxis.RIGHT_X) {
                    stickYaw += rate;
                } else if (gamepadAxis.axis() == GamepadAxis.RIGHT_Y) {
                    stickPitch += rate;
                }
            }
        }
        float sensitivity = settings.mouseSensitivity();
        float yaw = mouseX * MOUSE_LOOK_RADIANS_PER_PIXEL * sensitivity + stickYaw * sensitivity;
        float pitch = mouseY * MOUSE_LOOK_RADIANS_PER_PIXEL * sensitivity + stickPitch * sensitivity;
        if (settings.invertY()) {
            pitch = -pitch;
        }
        lookDelta = new Vec2(yaw, pitch);
    }

    /** The last-input device: whichever device actually moved something this frame. */
    private void updateLastInputDevice(InputSource.RawFrame frame) {
        if (!frame.keysPressed().isEmpty() || !frame.keysDown().isEmpty()) {
            lastInputDevice = Device.KEYBOARD;
        }
        if (!frame.mouseButtonsPressed().isEmpty()
                || frame.mouseDelta().magnitude() > 0
                || Math.abs(frame.scrollDelta()) > 0) {
            lastInputDevice = Device.MOUSE;
        }
        if (gamepad.connected()
                && (!gamepad.buttonsDown().isEmpty() || stickMoved())) {
            lastInputDevice = Device.GAMEPAD;
        }
    }

    /** True when a stick is deflected past the dead zone this frame. */
    private boolean stickMoved() {
        for (GamepadAxis axis : GamepadAxis.values()) {
            if (axis.isStick()) {
                Float value = gamepad.axes().get(axis);
                if (value != null && Math.abs(value) > settings.deadZone()) {
                    return true;
                }
            }
        }
        return false;
    }

    /** One binding's state this frame: held, latched edges, analogue magnitude. */
    private record BindingState(boolean held, boolean pressed, boolean released, float magnitude) {
    }
}
