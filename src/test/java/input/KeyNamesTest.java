package input;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_A;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_SHIFT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_W;

/**
 * Unit layer: key names (Chapter 06 §6.7) — bindings are
 * stored by physical key code, and the UI shows the key by
 * its current layout label. The AZERTY case is a mocked
 * layout: the binding still holds GLFW_KEY_W, only the
 * label changes to "Z".
 */
@Tag("unit")
public class KeyNamesTest {

    @Test
    void codeForNameUnderstandsLabelsAndConstantNames() {
        assertEquals(GLFW_KEY_W, KeyNameProviders.codeForName("W"));
        assertEquals(GLFW_KEY_W, KeyNameProviders.codeForName("w"));
        assertEquals(GLFW_KEY_SPACE, KeyNameProviders.codeForName("SPACE"));
        assertEquals(GLFW_KEY_SPACE, KeyNameProviders.codeForName("Space"));
        assertEquals(GLFW_KEY_LEFT_SHIFT, KeyNameProviders.codeForName("LEFT_SHIFT"));
        assertEquals(GLFW_KEY_LEFT_SHIFT, KeyNameProviders.codeForName("Left Shift"));
        assertEquals(GLFW_KEY_ESCAPE, KeyNameProviders.codeForName("ESCAPE"));
        assertEquals(-1, KeyNameProviders.codeForName("NOT_A_KEY"));
        assertEquals(-1, KeyNameProviders.codeForName(null));
    }

    @Test
    void nameForCodeRoundTrips() {
        assertEquals("W", KeyNameProviders.nameForCode(GLFW_KEY_W));
        assertEquals("SPACE", KeyNameProviders.nameForCode(GLFW_KEY_SPACE));
        assertEquals("LEFT_SHIFT", KeyNameProviders.nameForCode(GLFW_KEY_LEFT_SHIFT));
    }

    @Test
    void qwertyProviderLabelsPhysicalKeys() {
        KeyNames qwerty = KeyNameProviders.qwerty();
        assertEquals("W", qwerty.nameFor(GLFW_KEY_W));
        assertEquals("Space", qwerty.nameFor(GLFW_KEY_SPACE));
        assertEquals("Left Shift", qwerty.nameFor(GLFW_KEY_LEFT_SHIFT));
    }

    @Test
    void mockedAzertyLayoutChangesTheLabelNotTheBinding() {
        // AZERTY: the key in the W position is labelled Z.
        KeyNames azerty = code -> code == GLFW_KEY_W ? "Z"
                : code == GLFW_KEY_A ? "Q" : KeyNameProviders.qwerty().nameFor(code);
        InputBinding binding = new InputBinding.KeyBinding(GLFW_KEY_W);
        assertEquals("Z", binding.describe(azerty));
        assertEquals("W", binding.describe(KeyNameProviders.qwerty()));
        // The binding itself is unchanged: it is the physical code, not the label.
        assertEquals(GLFW_KEY_W, ((InputBinding.KeyBinding) binding).glfwKeyCode());
    }

    @Test
    void unknownCodeFallsBackToAStableLabel() {
        assertEquals("KEY_9999", KeyNameProviders.qwerty().nameFor(9999));
    }
}
