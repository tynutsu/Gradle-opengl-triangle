package input;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_J;

/**
 * Unit layer: the HUD prompt (Chapter 08 §8.3, read from
 * the action map) — remapping Jump to J changes the prompt
 * to J.
 */
@Tag("unit")
public class HudPromptTest {

    private static final Path DEFAULT_BINDINGS = Paths.get("config", "default-bindings.json");

    @Test
    void remapChangesThePrompt() {
        ActionMap map = ActionMap.load(DEFAULT_BINDINGS);
        HudPrompt prompt = new HudPrompt(map, KeyNameProviders.qwerty());
        assertEquals("Press E — Interact", prompt.promptFor(InputAction.INTERACT));
        assertEquals("Press Space — Jump", prompt.promptFor(InputAction.JUMP));

        map.bind(InputAction.JUMP, new InputBinding.KeyBinding(GLFW_KEY_J));
        assertEquals("Press J — Jump", prompt.promptFor(InputAction.JUMP));
        // The other prompts are untouched.
        assertEquals("Press E — Interact", prompt.promptFor(InputAction.INTERACT));
    }

    @Test
    void unboundActionSaysSo() {
        ActionMap map = new ActionMap();
        HudPrompt prompt = new HudPrompt(map, KeyNameProviders.qwerty());
        assertEquals("Press Unbound — Jump", prompt.promptFor(InputAction.JUMP));
    }

    @Test
    void customVerb() {
        ActionMap map = ActionMap.load(DEFAULT_BINDINGS);
        HudPrompt prompt = new HudPrompt(map, KeyNameProviders.qwerty());
        assertEquals("Hold Left Shift — Sprint", prompt.promptFor(InputAction.SPRINT, "Hold"));
    }

    @Test
    void interactPromptReadsTheMode() {
        ActionMap map = ActionMap.load(DEFAULT_BINDINGS);
        HudPrompt prompt = new HudPrompt(map, KeyNameProviders.qwerty());
        assertEquals("Press E — Interact",
                prompt.promptFor(InputAction.INTERACT, scene.CameraMode.FIRST_PERSON));
        assertEquals("Press E — Interact",
                prompt.promptFor(InputAction.INTERACT, scene.CameraMode.THIRD_PERSON));
        assertEquals("Click to interact",
                prompt.promptFor(InputAction.INTERACT, scene.CameraMode.ISOMETRIC));
        assertEquals("Click to interact",
                prompt.promptFor(InputAction.INTERACT, scene.CameraMode.TOP_DOWN));
        assertNull(prompt.promptFor(InputAction.INTERACT, scene.CameraMode.FREE));
        // Other actions are mode-independent.
        assertEquals("Press Space — Jump",
                prompt.promptFor(InputAction.JUMP, scene.CameraMode.ISOMETRIC));
    }
}
