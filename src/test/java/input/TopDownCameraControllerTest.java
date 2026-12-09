package input;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import scene.Vec3;

import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_E;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_Q;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_W;

/**
 * Unit layer: the top-down controller (Chapter 15 §15.5) —
 * orthographic, pitch 90° (straight down), screen-up world
 * −Z. The pan / zoom / follow machine is the shared
 * orthographic controller (covered by
 * {@link IsometricCameraControllerTest}); this pins the
 * top-down geometry and that the shared machine works
 * through it. Pure logic over a fake input source; no GL
 * context.
 */
@Tag("unit")
class TopDownCameraControllerTest {

    private static final float EPSILON = 1e-3f;
    private static final float DT = 1 / 60f;

    private static InputManager manager(FakeInputSource source, Path calibrationFile) {
        return new InputManager(source, ActionMap.load(Paths.get("config", "default-bindings.json")),
                new InputSettings(), new CalibrationStore(calibrationFile),
                KeyNameProviders.qwerty());
    }

    private static TopDownCameraController controllerAtOrigin() {
        PlayerController player = new PlayerController();
        player.spawn(new Vec3(0, PlayerController.EYE_HEIGHT, 0), new Vec3(0, 0, -1));
        TopDownCameraController controller = new TopDownCameraController(player);
        controller.snapToPlayer();
        return controller;
    }

    private static void step(InputManager input, TopDownCameraController controller, float seconds) {
        int frames = Math.max(1, Math.round(seconds / DT));
        for (int i = 0; i < frames; i++) {
            input.update(DT);
            controller.updateLook(input, DT);
            controller.updateMovement(input, DT, null);
        }
    }

    @Test
    void cameraLooksStraightDownFiftyMetresAboveTheFocus() {
        TopDownCameraController controller = controllerAtOrigin();
        assertTrue(controller.pose().forward().epsilonEquals(new Vec3(0, -1, 0), EPSILON));
        // The up is (0, 0, -1), not world up: world up is
        // parallel to a straight-down view, and a lookAt with
        // a parallel up is undefined.
        assertTrue(controller.pose().up().epsilonEquals(new Vec3(0, 0, -1), EPSILON));
        assertTrue(controller.pose().position().epsilonEquals(new Vec3(0, 50, 0), EPSILON));
    }

    @Test
    void baseYawZeroMeansScreenUpIsWorldMinusZ() {
        TopDownCameraController controller = controllerAtOrigin();
        // Right is +X, so W (up-screen) pans toward -Z.
        assertTrue(controller.right().epsilonEquals(new Vec3(1, 0, 0), EPSILON));
    }

    @Test
    void wasdPansAndWheelZooms(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        TopDownCameraController controller = controllerAtOrigin();
        controller.setViewportSize(1280, 720);
        source.setCursorPosition(640, 360);

        source.pressKey(GLFW_KEY_W);
        step(input, controller, 0.5f);
        source.releaseKey(GLFW_KEY_W);
        // W pans up-screen (-Z) at 8 m/s for 0.5 s.
        assertTrue(controller.focus().epsilonEquals(new Vec3(0, 0, -4), 0.05f),
                "focus: " + controller.focus());

        source.setScrollDelta(1);
        step(input, controller, DT);
        assertEquals(9.0f, controller.orthoHalfHeight(), EPSILON);
    }

    @Test
    void qAndERotateInNinetyDegreeSteps(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        TopDownCameraController controller = controllerAtOrigin();

        source.pressAndReleaseKey(GLFW_KEY_Q);
        step(input, controller, 0.6f);
        assertEquals(1, controller.yawSteps());
        // Q orbits left: the forward stays straight down, but
        // the right vector turns with the yaw (from +X to -Z).
        assertTrue(controller.right().epsilonEquals(new Vec3(0, 0, -1), EPSILON),
                "right: " + controller.right());

        source.pressAndReleaseKey(GLFW_KEY_E);
        step(input, controller, 0.6f);
        assertEquals(0, controller.yawSteps());
        assertTrue(controller.right().epsilonEquals(new Vec3(1, 0, 0), EPSILON));
    }
}
