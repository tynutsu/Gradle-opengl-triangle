package input;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import scene.Vec3;

import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_W;

/**
 * Unit layer: the first-person controller (Chapter 15 §15.3) —
 * the eye pose, the centre interaction ray, and the optional
 * head bob (off by default). Pure logic over a fake input
 * source; no GL context.
 */
@Tag("unit")
class FirstPersonCameraControllerTest {

    private static final float EPSILON = 1e-3f;
    private static final float DT = 1 / 60f;

    private static InputManager manager(FakeInputSource source, Path calibrationFile) {
        return new InputManager(source, ActionMap.load(Paths.get("config", "default-bindings.json")),
                new InputSettings(), new CalibrationStore(calibrationFile),
                KeyNameProviders.qwerty());
    }

    private static PlayerController controllerAtOrigin() {
        PlayerController controller = new PlayerController();
        controller.spawn(new Vec3(0, PlayerController.EYE_HEIGHT, 0), new Vec3(0, 0, -1));
        return controller;
    }

    @Test
    void poseIsTheEyeLookingForward() {
        PlayerController player = controllerAtOrigin();
        FirstPersonCameraController controller = new FirstPersonCameraController(player);
        assertTrue(controller.pose().position()
                .epsilonEquals(new Vec3(0, PlayerController.EYE_HEIGHT, 0), EPSILON));
        assertTrue(controller.pose().forward().epsilonEquals(new Vec3(0, 0, -1), EPSILON));
    }

    @Test
    void interactionRayFiresFromTheEyeThroughTheCentre() {
        PlayerController player = controllerAtOrigin();
        FirstPersonCameraController controller = new FirstPersonCameraController(player);
        var ray = controller.interactionRay();
        assertTrue(ray.origin().epsilonEquals(new Vec3(0, PlayerController.EYE_HEIGHT, 0), EPSILON));
        assertTrue(ray.direction().epsilonEquals(new Vec3(0, 0, -1), EPSILON));
    }

    @Test
    void headBobIsOffByDefault(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        PlayerController player = controllerAtOrigin();
        assertFalse(player.headBobEnabled());

        source.pressKey(GLFW_KEY_W);
        for (int i = 0; i < 120; i++) {
            input.update(DT);
            player.update(input, DT, null);
        }
        assertEquals(player.position(), player.eyePosition());
    }

    @Test
    void headBobOscillatesWithinTwoCentimetresWhileWalking(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        PlayerController player = controllerAtOrigin();
        player.setHeadBobEnabled(true);
        assertTrue(player.headBobEnabled());

        source.pressKey(GLFW_KEY_W);
        float maxDeviation = 0;
        for (int i = 0; i < 180; i++) {
            input.update(DT);
            player.update(input, DT, null);
            maxDeviation = Math.max(maxDeviation,
                    Math.abs(player.eyePosition().y() - PlayerController.EYE_HEIGHT));
        }
        // The bob reaches the 0.02 m amplitude (within a
        // frame's sampling), and never exceeds it.
        assertTrue(maxDeviation > 0.015f);
        assertTrue(maxDeviation <= PlayerController.HEAD_BOB_AMPLITUDE + EPSILON);
        // The physics position is untouched by the bob.
        assertEquals(PlayerController.EYE_HEIGHT, player.position().y(), EPSILON);
    }

    @Test
    void headBobSettlesWhenThePlayerStops(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        PlayerController player = controllerAtOrigin();
        player.setHeadBobEnabled(true);

        source.pressKey(GLFW_KEY_W);
        for (int i = 0; i < 120; i++) {
            input.update(DT);
            player.update(input, DT, null);
        }
        source.releaseKey(GLFW_KEY_W);
        for (int i = 0; i < 60; i++) {
            input.update(DT);
            player.update(input, DT, null);
        }
        assertEquals(player.position(), player.eyePosition());
    }
}
