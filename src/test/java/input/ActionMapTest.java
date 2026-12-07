package input;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the action map (Chapter 06 §6.3, §6.6) — the
 * shipped default map loads, a remap replaces a binding,
 * conflicts are reported with no silent steal, and an
 * unknown key name leaves the action unbound with a WARN
 * instead of a crash.
 */
@Tag("unit")
public class ActionMapTest {

    private static final Path DEFAULT_BINDINGS = Paths.get("config", "default-bindings.json");

    @Test
    void defaultMapLoadsEveryLanternHallAction() {
        ActionMap map = ActionMap.load(DEFAULT_BINDINGS);
        assertEquals("Default", map.profileName());
        for (InputAction action : InputAction.values()) {
            assertFalse(map.isUnbound(action), action.id() + " should be bound by the default map");
        }
        assertEquals("Space", map.describe(InputAction.JUMP, KeyNameProviders.qwerty()));
        assertEquals("E", map.describe(InputAction.INTERACT, KeyNameProviders.qwerty()));
        assertEquals("Mouse X", map.describe(InputAction.LOOK, KeyNameProviders.qwerty()));
    }

    @Test
    void defaultMapHasKeyboardAndGamepadBindings() {
        ActionMap map = ActionMap.load(DEFAULT_BINDINGS);
        assertTrue(map.bindingsFor(InputAction.JUMP).stream()
                .anyMatch(b -> b instanceof InputBinding.KeyBinding));
        assertTrue(map.bindingsFor(InputAction.JUMP).stream()
                .anyMatch(b -> b instanceof InputBinding.GamepadButtonBinding));
        assertTrue(map.bindingsFor(InputAction.MOVE_FORWARD).stream()
                .anyMatch(b -> b instanceof InputBinding.GamepadAxisBinding));
    }

    @Test
    void bindReplacesSameKindBindingOnTheSameAction() {
        ActionMap map = ActionMap.load(DEFAULT_BINDINGS);
        assertNull(map.bind(InputAction.JUMP, new InputBinding.KeyBinding(
                org.lwjgl.glfw.GLFW.GLFW_KEY_J)));
        assertEquals("J", map.describe(InputAction.JUMP, KeyNameProviders.qwerty()));
        // The gamepad binding survives a keyboard rebind: the two columns are independent.
        assertTrue(map.bindingsFor(InputAction.JUMP).stream()
                .anyMatch(b -> b instanceof InputBinding.GamepadButtonBinding));
    }

    @Test
    void conflictIsReportedNotStolen() {
        ActionMap map = ActionMap.load(DEFAULT_BINDINGS);
        ActionMap.Conflict conflict = map.conflictFor(InputAction.INTERACT,
                new InputBinding.KeyBinding(org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE));
        assertNotNull(conflict);
        assertEquals(InputAction.JUMP, conflict.otherAction());
        // Nothing changed: Jump still owns Space.
        assertEquals("Space", map.describe(InputAction.JUMP, KeyNameProviders.qwerty()));
        assertEquals("E", map.describe(InputAction.INTERACT, KeyNameProviders.qwerty()));
    }

    @Test
    void sameBindingOnSameActionIsNotAConflict() {
        ActionMap map = ActionMap.load(DEFAULT_BINDINGS);
        assertNull(map.conflictFor(InputAction.JUMP,
                new InputBinding.KeyBinding(org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE)));
    }

    @Test
    void gamepadAxisFullOverlapsADirection() {
        ActionMap map = new ActionMap();
        map.bind(InputAction.LOOK, new InputBinding.GamepadAxisBinding(GamepadAxis.RIGHT_X,
                InputBinding.GamepadAxisBinding.Direction.FULL));
        assertNotNull(map.conflictFor(InputAction.MOVE_RIGHT,
                new InputBinding.GamepadAxisBinding(GamepadAxis.RIGHT_X,
                        InputBinding.GamepadAxisBinding.Direction.POSITIVE)));
    }

    @Test
    void unknownKeyNameLeavesTheActionUnbound() throws Exception {
        Path temp = java.nio.file.Files.createTempFile("bindings", ".json");
        try {
            java.nio.file.Files.writeString(temp, """
                    {"format": "engine-bindings", "formatVersion": 1, "profile": "Test",
                     "actions": {"jump": {"primary": {"type": "key", "code": "NOT_A_KEY"}},
                                 "interact": {"primary": {"type": "key", "code": "E"}}}}
                    """);
            ActionMap map = ActionMap.load(temp);
            assertTrue(map.isUnbound(InputAction.JUMP));
            assertEquals("Unbound", map.describe(InputAction.JUMP, KeyNameProviders.qwerty()));
            assertEquals("E", map.describe(InputAction.INTERACT, KeyNameProviders.qwerty()));
        } finally {
            java.nio.file.Files.deleteIfExists(temp);
        }
    }

    @Test
    void roundTripPreservesBindings() throws Exception {
        ActionMap map = ActionMap.load(DEFAULT_BINDINGS);
        Path temp = java.nio.file.Files.createTempFile("bindings", ".json");
        try {
            map.save(temp);
            ActionMap reloaded = ActionMap.load(temp);
            for (InputAction action : InputAction.values()) {
                assertEquals(map.bindingsFor(action), reloaded.bindingsFor(action),
                        action.id() + " should survive a save/load round trip");
            }
            assertEquals(map.profileName(), reloaded.profileName());
        } finally {
            java.nio.file.Files.deleteIfExists(temp);
        }
    }
}
