package input;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: profiles (Chapter 06 §6.6) — Default and
 * Accessible ship, custom profiles can be created,
 * duplicated and deleted, and 'Left-handed' loads as a
 * saved remap over the Default settings.
 */
@Tag("unit")
public class ProfileStoreTest {

    private static final Path SHIPPED = Path.of("config", "input-profiles");

    @Test
    void shippedProfilesLoad() throws Exception {
        ProfileStore store = new ProfileStore(SHIPPED);
        assertTrue(store.list().contains("default"));
        assertTrue(store.list().contains("accessible"));
        assertTrue(store.list().contains("left-handed"));

        InputProfile def = store.load("default");
        assertEquals("Default", def.name());
        assertEquals("Space", def.actionMap().describe(InputAction.JUMP, KeyNameProviders.qwerty()));
        assertEquals(0.15f, def.settings().deadZone(), 1e-6f);
        assertFalse(def.settings().sprintToggle());

        InputProfile accessible = store.load("accessible");
        assertEquals("Accessible", accessible.name());
        assertEquals(0.25f, accessible.settings().deadZone(), 1e-6f);
        assertEquals(0.6f, accessible.settings().mouseSensitivity(), 1e-6f);
        assertTrue(accessible.settings().sprintToggle());
        // Interact's primary is the single large gamepad button.
        assertEquals("Gamepad B", accessible.actionMap().describe(
                InputAction.INTERACT, KeyNameProviders.qwerty()));
    }

    @Test
    void leftHandedIsARemapNotAProfile(@TempDir Path temp) throws Exception {
        ProfileStore store = new ProfileStore(SHIPPED);
        InputProfile left = store.loadRemap("left-handed");
        assertEquals("Left-handed", left.name());
        // Movement moved to the arrow keys (right hand).
        assertEquals("Up", left.actionMap().describe(InputAction.MOVE_FORWARD, KeyNameProviders.qwerty()));
        assertEquals("Right", left.actionMap().describe(InputAction.MOVE_RIGHT, KeyNameProviders.qwerty()));
        // And the settings are the Default settings, not a profile's own.
        assertEquals(0.15f, left.settings().deadZone(), 1e-6f);
        assertEquals(1.0f, left.settings().mouseSensitivity(), 1e-6f);
        assertFalse(left.settings().sprintToggle());
    }

    @Test
    void customProfilesRoundTrip(@TempDir Path temp) throws Exception {
        ProfileStore shipped = new ProfileStore(SHIPPED);
        ProfileStore store = new ProfileStore(temp);
        InputProfile created = shipped.load("default");
        InputProfile custom = new InputProfile("My Layout", created.actionMap(), created.settings());
        custom.actionMap().bind(InputAction.JUMP, new InputBinding.KeyBinding(
                org.lwjgl.glfw.GLFW.GLFW_KEY_J));
        store.save(custom);
        assertTrue(store.list().contains("my-layout"));

        InputProfile reloaded = store.load("my-layout");
        assertEquals("J", reloaded.actionMap().describe(InputAction.JUMP, KeyNameProviders.qwerty()));

        InputProfile copy = store.duplicate("my-layout", "My Layout Copy");
        assertEquals("My Layout Copy", copy.name());
        assertTrue(store.list().contains("my-layout-copy"));

        store.delete("my-layout");
        assertFalse(store.list().contains("my-layout"));
    }

    @Test
    void shippedProfilesCannotBeDeleted(@TempDir Path temp) {
        ProfileStore store = new ProfileStore(temp);
        assertThrows(Exception.class, () -> store.delete("Default"));
        assertThrows(Exception.class, () -> store.delete("Accessible"));
    }

    @Test
    void missingProfileThrows() {
        ProfileStore store = new ProfileStore(Path.of("config", "input-profiles"));
        assertThrows(Exception.class, () -> store.load("no-such-profile"));
    }
}
