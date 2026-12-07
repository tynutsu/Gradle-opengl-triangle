package input;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_E;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_J;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE;

/**
 * Unit layer: remapping (Chapter 06 §6.6) — click to
 * rebind, Escape cancels and is never bindable, a conflict
 * offers Swap / Replace / Cancel, and the capture filters
 * by the action's type.
 */
@Tag("unit")
public class RemappingSessionTest {

    private static final Path DEFAULT_BINDINGS = Paths.get("config", "default-bindings.json");

    private static ActionMap defaultMap() {
        return ActionMap.load(DEFAULT_BINDINGS);
    }

    @Test
    void captureAppliesABindingWithNoConflict() {
        ActionMap map = defaultMap();
        RemappingSession session = new RemappingSession(map);
        session.start(InputAction.JUMP);
        assertEquals(RemappingSession.Outcome.APPLIED, session.captureKey(GLFW_KEY_J));
        assertEquals("J", map.describe(InputAction.JUMP, KeyNameProviders.qwerty()));
        assertFalse(session.isCapturing());
    }

    @Test
    void escapeCancelsAndIsNeverBindable() {
        ActionMap map = defaultMap();
        RemappingSession session = new RemappingSession(map);
        session.start(InputAction.JUMP);
        assertEquals(RemappingSession.Outcome.CANCELLED, session.captureKey(GLFW_KEY_ESCAPE));
        assertEquals("Space", map.describe(InputAction.JUMP, KeyNameProviders.qwerty()));
        assertFalse(session.isCapturing());
        // Even a direct capture of Escape is refused: it cancels instead of binding.
        session.start(InputAction.INTERACT);
        session.captureKey(GLFW_KEY_ESCAPE);
        assertEquals("E", map.describe(InputAction.INTERACT, KeyNameProviders.qwerty()));
    }

    @Test
    void conflictOffersSwapReplaceCancel() {
        ActionMap map = defaultMap();
        RemappingSession session = new RemappingSession(map);
        session.start(InputAction.INTERACT);
        assertEquals(RemappingSession.Outcome.CONFLICT, session.captureKey(GLFW_KEY_SPACE));
        assertEquals(InputAction.JUMP, session.pendingConflict().otherAction());

        assertTrue(session.resolve(RemappingSession.Resolution.CANCEL));
        assertEquals("Space", map.describe(InputAction.JUMP, KeyNameProviders.qwerty()));
        assertEquals("E", map.describe(InputAction.INTERACT, KeyNameProviders.qwerty()));
        assertFalse(session.isCapturing());
    }

    @Test
    void conflictReplaceUnbindsTheOtherAction() {
        ActionMap map = defaultMap();
        RemappingSession session = new RemappingSession(map);
        session.start(InputAction.INTERACT);
        session.captureKey(GLFW_KEY_SPACE);
        assertTrue(session.resolve(RemappingSession.Resolution.REPLACE));
        assertEquals("Space", map.describe(InputAction.INTERACT, KeyNameProviders.qwerty()));
        // Jump lost its keyboard binding and is shown unbound in red; its gamepad binding survives.
        assertEquals("Gamepad A", map.describe(InputAction.JUMP, KeyNameProviders.qwerty()));
        assertTrue(map.bindingsFor(InputAction.JUMP).stream()
                .noneMatch(b -> b instanceof InputBinding.KeyBinding));
    }

    @Test
    void conflictSwapExchangesTheBindings() {
        ActionMap map = defaultMap();
        RemappingSession session = new RemappingSession(map);
        session.start(InputAction.INTERACT);
        session.captureKey(GLFW_KEY_SPACE);
        assertTrue(session.resolve(RemappingSession.Resolution.SWAP));
        assertEquals("Space", map.describe(InputAction.INTERACT, KeyNameProviders.qwerty()));
        assertEquals("E", map.describe(InputAction.JUMP, KeyNameProviders.qwerty()));
    }

    @Test
    void captureFiltersByActionType() {
        ActionMap map = defaultMap();
        RemappingSession session = new RemappingSession(map);
        // A button cannot be bound to the look axis.
        session.start(InputAction.LOOK);
        assertEquals(RemappingSession.Outcome.IGNORED, session.captureKey(GLFW_KEY_J));
        assertTrue(session.isCapturing());
        // A mouse axis can.
        assertEquals(RemappingSession.Outcome.APPLIED, session.captureMouseAxis(
                InputBinding.MouseAxisBinding.Axis.X));
        // An axis cannot be bound to a button action.
        session.start(InputAction.JUMP);
        assertEquals(RemappingSession.Outcome.IGNORED,
                session.captureGamepadAxis(GamepadAxis.RIGHT_X));
        assertTrue(session.isCapturing());
    }

    @Test
    void resolveWithNoConflictReturnsFalse() {
        RemappingSession session = new RemappingSession(defaultMap());
        assertFalse(session.resolve(RemappingSession.Resolution.CANCEL));
        assertNull(session.pendingConflict());
    }
}
