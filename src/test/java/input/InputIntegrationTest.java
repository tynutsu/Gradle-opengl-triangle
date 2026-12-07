package input;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import scene.Scene;
import scene.Vec3;

import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_W;

/**
 * Integration layer: a scripted 10-second walk (Chapter
 * 06 §6.8) — forward + look + jump + interact through the
 * fake input source, asserting the player ends at the
 * expected position. No real keyboard, no window.
 */
@Tag("integration")
public class InputIntegrationTest {

    private static final float DT = 1 / 60f;

    @Test
    void scriptedWalkEndsAtTheExpectedPosition(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = new InputManager(source,
                ActionMap.load(Paths.get("config", "default-bindings.json")),
                new InputSettings(), new CalibrationStore(temp.resolve("calibration.json")),
                KeyNameProviders.qwerty());
        PlayerController controller = new PlayerController();
        controller.spawn(new Vec3(0, PlayerController.EYE_HEIGHT, 0), new Vec3(0, 0, -1));
        Scene scene = new Scene("Walk");

        // 2 s forward: 8 m at walk speed.
        source.pressKey(GLFW_KEY_W);
        for (int i = 0; i < 120; i++) {
            input.update(DT);
            controller.update(input, DT, scene);
        }
        assertEquals(-8f, controller.position().z(), 0.05f);

        // Look right 90° (yaw −π/2): forward is now +X. Release W first so the turn frame moves nothing.
        source.releaseKey(GLFW_KEY_W);
        source.setMouseDelta((float) (Math.PI / 2 / InputManager.MOUSE_LOOK_RADIANS_PER_PIXEL), 0);
        input.update(DT);
        controller.update(input, DT, scene);
        assertEquals(-(float) Math.PI / 2, controller.yawRadians(), 0.01f);

        // 2 s forward in the new direction: +X.
        source.pressKey(GLFW_KEY_W);
        for (int i = 0; i < 120; i++) {
            input.update(DT);
            controller.update(input, DT, scene);
        }
        assertEquals(8f, controller.position().x(), 0.05f);
        assertEquals(-8f, controller.position().z(), 0.05f);

        // Jump, then interact: the edges fire once each.
        source.pressAndReleaseKey(GLFW_KEY_SPACE);
        input.update(DT);
        assertTrue(input.wasPressed(InputAction.JUMP));
        controller.update(input, DT, scene);
        assertFalse(controller.isGrounded());
        for (int i = 0; i < 120; i++) {
            input.update(DT);
            controller.update(input, DT, scene);
        }
        assertTrue(controller.isGrounded());
        assertEquals(PlayerController.EYE_HEIGHT, controller.position().y(), 1e-3f);

        source.releaseKey(GLFW_KEY_W);
        input.update(DT);
        assertEquals(new Vec2(0, 0), input.moveVector());
    }
}
