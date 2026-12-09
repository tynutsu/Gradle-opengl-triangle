package input;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import scene.Scene;
import scene.Vec3;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_D;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_SHIFT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_W;

/**
 * Unit layer: the player controller (Chapter 06 §6.1) —
 * walk, look, jump, sprint and footsteps, over a fake
 * input source. The controller is the Phase 5 walker: a
 * flat floor, no collision — Chapter 09's capsule
 * controller replaces the movement, not the input.
 */
@Tag("unit")
public class PlayerControllerTest {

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
    void spawnFacesMinusZAtEyeHeight() {
        PlayerController controller = controllerAtOrigin();
        assertEquals(0, controller.yawRadians(), EPSILON);
        assertEquals(0, controller.pitchRadians(), EPSILON);
        assertEquals(new Vec3(0, 0, -1), controller.forward());
        assertTrue(controller.isGrounded());
    }

    @Test
    void walkingForwardMovesAtWalkSpeed(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        PlayerController controller = controllerAtOrigin();
        source.pressKey(GLFW_KEY_W);
        for (int i = 0; i < 60; i++) {
            input.update(DT);
            controller.update(input, DT, null);
        }
        assertEquals(0, controller.position().x(), EPSILON);
        assertEquals(PlayerController.EYE_HEIGHT, controller.position().y(), EPSILON);
        assertEquals(-4f, controller.position().z(), 0.01f);
    }

    @Test
    void sprintMovesAtSprintSpeed(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        PlayerController controller = controllerAtOrigin();
        source.pressKey(GLFW_KEY_W);
        source.pressKey(GLFW_KEY_LEFT_SHIFT);
        for (int i = 0; i < 60; i++) {
            input.update(DT);
            controller.update(input, DT, null);
        }
        assertEquals(-7f, controller.position().z(), 0.01f);
    }

    @Test
    void lookTurnsYawAndPitch(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        PlayerController controller = controllerAtOrigin();
        // Mouse right turns right (yaw decreases); mouse up (negative dy) looks up.
        source.setMouseDelta(100, -100);
        input.update(DT);
        controller.update(input, DT, null);
        assertEquals(-0.22f, controller.yawRadians(), 1e-3f);
        assertEquals(0.22f, controller.pitchRadians(), 1e-3f);
    }

    @Test
    void pitchClampsAtEightyNineDegrees(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        PlayerController controller = controllerAtOrigin();
        source.setMouseDelta(0, -10000);
        input.update(DT);
        controller.update(input, DT, null);
        assertEquals((float) Math.toRadians(89), controller.pitchRadians(), 1e-3f);
    }

    @Test
    void updateLookTurnsWithoutMoving(@TempDir Path temp) {
        // The director's split (Chapter 15 §15.4a): look stays
        // live while blending, movement does not — so look alone
        // must turn the view and never move the feet.
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        PlayerController controller = controllerAtOrigin();
        source.setMouseDelta(100, -100);
        input.update(DT);
        controller.updateLook(input.lookDelta());
        assertEquals(-0.22f, controller.yawRadians(), 1e-3f);
        assertEquals(0.22f, controller.pitchRadians(), 1e-3f);
        assertEquals(new Vec3(0, PlayerController.EYE_HEIGHT, 0), controller.position());
    }

    @Test
    void updateMovementMovesWithoutTurning(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        PlayerController controller = controllerAtOrigin();
        source.pressKey(GLFW_KEY_W);
        for (int i = 0; i < 60; i++) {
            input.update(DT);
            controller.updateMovement(input, DT, null);
        }
        assertEquals(0, controller.yawRadians(), EPSILON);
        assertEquals(0, controller.pitchRadians(), EPSILON);
        assertEquals(-4f, controller.position().z(), 0.01f);
    }

    @Test
    void jumpRisesAndLands(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        PlayerController controller = controllerAtOrigin();
        source.pressAndReleaseKey(GLFW_KEY_SPACE);
        input.update(DT);
        controller.update(input, DT, null);
        assertFalse(controller.isGrounded());
        float highest = controller.position().y();
        for (int i = 0; i < 120; i++) {
            input.update(DT);
            controller.update(input, DT, null);
            highest = Math.max(highest, controller.position().y());
        }
        // Jump velocity 5 m/s against gravity 12 m/s²: ≈ 1.04 m above the eye height.
        assertEquals(PlayerController.EYE_HEIGHT + 1.04f, highest, 0.05f);
        assertTrue(controller.isGrounded());
        assertEquals(PlayerController.EYE_HEIGHT, controller.position().y(), EPSILON);
    }

    @Test
    void holdingJumpDoesNotReJump(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        PlayerController controller = controllerAtOrigin();
        source.pressKey(GLFW_KEY_SPACE);
        for (int i = 0; i < 180; i++) {
            input.update(DT);
            controller.update(input, DT, null);
        }
        // One jump, landed, still holding Space: still grounded, no second jump.
        assertTrue(controller.isGrounded());
    }

    @Test
    void footstepsFireOncePerStride(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        PlayerController controller = controllerAtOrigin();
        List<Vec3> steps = new ArrayList<>();
        controller.setStepListener(steps::add);
        source.pressKey(GLFW_KEY_W);
        for (int i = 0; i < 60; i++) {
            input.update(DT);
            controller.update(input, DT, null);
        }
        // 4 m in 1 s at a 1.6 m stride: 2 steps (at 1.6 m and 3.2 m).
        assertEquals(2, steps.size());
    }

    @Test
    void attachFindsTheMainCameraAndSpawnsThere() {
        Scene scene = new Scene("Test");
        scene.Entity camera = scene.createEntity("Main Camera");
        scene.addComponent(camera, new scene.Camera());
        scene.addComponent(camera, new scene.Transform(
                new Vec3(2, 1.6f, 3), new Vec3(0, 90, 0), Vec3.ONE));
        PlayerController controller = new PlayerController();
        assertTrue(controller.attach(scene));
        assertEquals(camera, controller.driveEntity());
        assertEquals(2f, controller.position().x(), EPSILON);
        assertEquals(3f, controller.position().z(), EPSILON);
        // Yaw 90° faces −X.
        assertEquals((float) Math.PI / 2, controller.yawRadians(), 1e-3f);
    }

    @Test
    void attachWithNoCameraAndNoMarkerDoesNothing() {
        Scene scene = new Scene("Empty");
        PlayerController controller = new PlayerController();
        assertFalse(controller.attach(scene));
        assertEquals(null, controller.driveEntity());
    }
}
