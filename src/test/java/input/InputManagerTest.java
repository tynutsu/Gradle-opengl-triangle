package input;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_A;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_D;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_SHIFT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_W;

/**
 * Unit layer: the input manager (Chapter 06 §6.4, §6.7,
 * §6.7a) over a fake source — edges last exactly one
 * frame, a press+release in one frame is not lost, the
 * move vector normalises, dead zones and calibration stop
 * drift, focus loss releases held keys, and an unplugged
 * gamepad falls back to the keyboard without a crash.
 */
@Tag("unit")
public class InputManagerTest {

    private static final float EPSILON = 1e-4f;
    private static final float DT = 1 / 60f;

    private static InputManager manager(FakeInputSource source, Path calibrationFile) {
        return new InputManager(source, ActionMap.load(Paths.get("config", "default-bindings.json")),
                new InputSettings(), new CalibrationStore(calibrationFile),
                KeyNameProviders.qwerty());
    }

    @Test
    void pressedIsTrueForExactlyOneFrame(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager manager = manager(source, temp.resolve("calibration.json"));
        source.pressKey(GLFW_KEY_W);
        manager.update(DT);
        assertTrue(manager.isDown(InputAction.MOVE_FORWARD));
        assertTrue(manager.wasPressed(InputAction.MOVE_FORWARD));
        assertFalse(manager.wasReleased(InputAction.MOVE_FORWARD));

        manager.update(DT);
        assertTrue(manager.isDown(InputAction.MOVE_FORWARD));
        assertFalse(manager.wasPressed(InputAction.MOVE_FORWARD));

        source.releaseKey(GLFW_KEY_W);
        manager.update(DT);
        assertFalse(manager.isDown(InputAction.MOVE_FORWARD));
        assertTrue(manager.wasReleased(InputAction.MOVE_FORWARD));

        manager.update(DT);
        assertFalse(manager.wasReleased(InputAction.MOVE_FORWARD));
    }

    @Test
    void pressAndReleaseInOneFrameIsNotLost(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager manager = manager(source, temp.resolve("calibration.json"));
        source.pressAndReleaseKey(GLFW_KEY_SPACE);
        manager.update(DT);
        // §6.7a: both edge flags are true for exactly this one frame.
        assertTrue(manager.wasPressed(InputAction.JUMP));
        assertTrue(manager.wasReleased(InputAction.JUMP));
        assertFalse(manager.isDown(InputAction.JUMP));

        manager.update(DT);
        assertFalse(manager.wasPressed(InputAction.JUMP));
        assertFalse(manager.wasReleased(InputAction.JUMP));
    }

    @Test
    void diagonalMoveNormalisesToOne(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager manager = manager(source, temp.resolve("calibration.json"));
        source.pressKey(GLFW_KEY_W);
        source.pressKey(GLFW_KEY_D);
        manager.update(DT);
        Vec2 move = manager.moveVector();
        assertEquals(1f, move.magnitude(), EPSILON);
        assertEquals(0.7071f, move.x(), 1e-3f);
        assertEquals(0.7071f, move.y(), 1e-3f);
    }

    @Test
    void stickBelowDeadZoneIsIgnoredAboveItRescaled(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager manager = manager(source, temp.resolve("calibration.json"));
        source.connectGamepad("Test Pad", "guid-1");
        manager.update(DT);
        source.setGamepadAxis(GamepadAxis.LEFT_X, 0.10f);
        manager.update(DT);
        assertEquals(0, manager.moveVector().x(), EPSILON);

        source.setGamepadAxis(GamepadAxis.LEFT_X, 0.50f);
        manager.update(DT);
        assertEquals(0.4118f, manager.moveVector().x(), 1e-3f);
    }

    @Test
    void injectedStickOffsetIsCancelledByCalibration(@TempDir Path temp) throws Exception {
        Path calibrationFile = temp.resolve("calibration.json");
        CalibrationStore store = new CalibrationStore(calibrationFile);
        store.put(new InputCalibration("guid-worn", new Vec2(0.12f, 0), Vec2.ZERO, 0.8f, 1f));
        store.save();

        FakeInputSource source = new FakeInputSource();
        InputManager manager = new InputManager(source,
                ActionMap.load(Paths.get("config", "default-bindings.json")),
                new InputSettings(), new CalibrationStore(calibrationFile),
                KeyNameProviders.qwerty());
        source.connectGamepad("Worn Pad", "guid-worn");
        manager.update(DT);
        // The stick rests at its offset: calibration cancels it, so the player does not drift.
        source.setGamepadAxis(GamepadAxis.LEFT_X, 0.12f);
        manager.update(DT);
        assertEquals(0, manager.moveVector().x(), EPSILON);
        // A real deflection past the offset still moves the player.
        source.setGamepadAxis(GamepadAxis.LEFT_X, 0.62f);
        manager.update(DT);
        assertTrue(manager.moveVector().x() > 0.4f);
    }

    @Test
    void focusLossReleasesHeldKeys(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager manager = manager(source, temp.resolve("calibration.json"));
        boolean[] listenerRan = {false};
        manager.addFocusLostListener(() -> listenerRan[0] = true);
        source.pressKey(GLFW_KEY_W);
        manager.update(DT);
        assertTrue(manager.isDown(InputAction.MOVE_FORWARD));

        source.loseFocus();
        manager.update(DT);
        assertFalse(manager.isDown(InputAction.MOVE_FORWARD));
        assertFalse(manager.wasPressed(InputAction.MOVE_FORWARD));
        assertTrue(listenerRan[0]);
    }

    @Test
    void unplugMidGameFallsBackToKeyboardWithoutACrash(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager manager = manager(source, temp.resolve("calibration.json"));
        source.connectGamepad("Test Pad", "guid-1");
        manager.update(DT);
        source.setGamepadButtons(Set.of(GamepadButton.A));
        manager.update(DT);
        assertTrue(manager.isDown(InputAction.JUMP));
        assertEquals(InputManager.Device.GAMEPAD, manager.lastInputDevice());

        source.disconnectGamepad();
        manager.update(DT);
        assertFalse(manager.isDown(InputAction.JUMP));
        assertTrue(manager.drainToasts().stream()
                .anyMatch(toast -> toast.contains("keyboard active")));

        source.pressKey(GLFW_KEY_SPACE);
        manager.update(DT);
        assertTrue(manager.isDown(InputAction.JUMP));
        assertEquals(InputManager.Device.KEYBOARD, manager.lastInputDevice());
    }

    @Test
    void hotPlugConnectShowsAToastAndAppliesNoCalibration(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager manager = manager(source, temp.resolve("calibration.json"));
        source.connectGamepad("Test Pad", "guid-1");
        manager.update(DT);
        assertTrue(manager.gamepadConnected());
        assertEquals("Test Pad", manager.gamepadName());
        assertTrue(manager.drainToasts().stream()
                .anyMatch(toast -> toast.contains("Controller connected: Test Pad")));
        assertTrue(manager.drainToasts().isEmpty());
    }

    @Test
    void rumbleIsRecordedByTheSource(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager manager = manager(source, temp.resolve("calibration.json"));
        assertTrue(manager.rumbleSupported());
        manager.rumble(0.8f, 0.5f);
        assertEquals(1, source.rumbleCalls().size());
        assertEquals(0.8f, source.rumbleCalls().get(0).strength(), EPSILON);
        assertTrue(manager.isRumbling());
        manager.update(0.6f);
        assertFalse(manager.isRumbling());
    }

    @Test
    void lookDeltaAppliesSensitivityAndInvertY(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager manager = manager(source, temp.resolve("calibration.json"));
        source.setMouseDelta(100, -50);
        manager.update(DT);
        assertEquals(0.22f, manager.lookDelta().x(), 1e-3f);
        assertEquals(-0.11f, manager.lookDelta().y(), 1e-3f);

        manager.settings().setInvertY(true);
        source.setMouseDelta(0, -50);
        manager.update(DT);
        assertEquals(0.11f, manager.lookDelta().y(), 1e-3f);
    }

    @Test
    void textInputSuspendsGameActionsExceptPause(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager manager = manager(source, temp.resolve("calibration.json"));
        manager.setTextInputActive(true);
        source.pressKey(GLFW_KEY_W);
        source.pressKey(GLFW_KEY_ESCAPE);
        manager.update(DT);
        assertFalse(manager.isDown(InputAction.MOVE_FORWARD));
        assertFalse(manager.wasPressed(InputAction.MOVE_FORWARD));
        assertTrue(manager.wasPressed(InputAction.PAUSE));
    }

    @Test
    void sprintToggleFlipsOnEachPress(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager manager = manager(source, temp.resolve("calibration.json"));
        manager.settings().setSprintToggle(true);
        source.pressAndReleaseKey(GLFW_KEY_LEFT_SHIFT);
        manager.update(DT);
        assertTrue(manager.isDown(InputAction.SPRINT));
        manager.update(DT);
        assertTrue(manager.isDown(InputAction.SPRINT));
        source.pressAndReleaseKey(GLFW_KEY_LEFT_SHIFT);
        manager.update(DT);
        assertFalse(manager.isDown(InputAction.SPRINT));
    }

    @Test
    void focusGainRunsItsListeners(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager manager = manager(source, temp.resolve("calibration.json"));
        boolean[] lostRan = {false};
        boolean[] gainedRan = {false};
        manager.addFocusLostListener(() -> lostRan[0] = true);
        manager.addFocusGainedListener(() -> gainedRan[0] = true);
        source.loseFocus();
        manager.update(DT);
        assertTrue(lostRan[0]);
        assertFalse(gainedRan[0]);

        source.gainFocus();
        manager.update(DT);
        assertTrue(gainedRan[0]);
    }

    @Test
    void cursorCaptureDelegatesToTheSource(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager manager = manager(source, temp.resolve("calibration.json"));
        manager.setCursorCaptured(true);
        assertTrue(manager.isCursorCaptured());
        manager.setCursorCaptured(false);
        assertFalse(manager.isCursorCaptured());
    }
}
