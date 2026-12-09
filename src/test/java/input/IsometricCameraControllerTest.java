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
import static org.lwjgl.glfw.GLFW.GLFW_KEY_D;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_E;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_Q;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_S;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_W;

/**
 * Unit layer: the isometric controller (Chapter 15 §15.4) —
 * yaw 45° / pitch 35.264°, the 50 m camera, ortho zoom 4–30 m
 * centred on the cursor's ground point, Q/E 90° steps with a
 * 0.5 s animation, WASD pan, and the 1 m dead-zone follow
 * with look-ahead. Pure logic over a fake input source; no GL
 * context.
 */
@Tag("unit")
class IsometricCameraControllerTest {

    private static final float EPSILON = 1e-3f;
    private static final float DT = 1 / 60f;

    private static InputManager manager(FakeInputSource source, Path calibrationFile) {
        return new InputManager(source, ActionMap.load(Paths.get("config", "default-bindings.json")),
                new InputSettings(), new CalibrationStore(calibrationFile),
                KeyNameProviders.qwerty());
    }

    private static IsometricCameraController controllerAtOrigin() {
        PlayerController player = new PlayerController();
        player.spawn(new Vec3(0, PlayerController.EYE_HEIGHT, 0), new Vec3(0, 0, -1));
        IsometricCameraController controller = new IsometricCameraController(player);
        controller.snapToPlayer();
        return controller;
    }

    private static void step(InputManager input, IsometricCameraController controller, float seconds) {
        int frames = Math.max(1, Math.round(seconds / DT));
        for (int i = 0; i < frames; i++) {
            input.update(DT);
            controller.updateLook(input, DT);
            controller.updateMovement(input, DT, null);
        }
    }

    @Test
    void cameraSitsFiftyMetresOutAtYaw45Pitch35264LookingAtTheFocus() {
        IsometricCameraController controller = controllerAtOrigin();
        // Forward: (-sin45·cos35.264°, -sin35.264°, -cos45·cos35.264°).
        assertTrue(controller.pose().forward()
                .epsilonEquals(new Vec3(-0.57735027f, -0.57735027f, -0.57735027f), EPSILON));
        assertTrue(controller.pose().up().epsilonEquals(new Vec3(0, 1, 0), EPSILON));
        // Focus (0, 0, 0), 50 m back along the view direction.
        assertTrue(controller.pose().position()
                .epsilonEquals(new Vec3(28.867513f, 28.867513f, 28.867513f), 1e-3f));
        // The pose looks at the focus.
        Vec3 toFocus = controller.focus().subtract(controller.pose().position()).normalised();
        assertTrue(toFocus.epsilonEquals(controller.pose().forward(), EPSILON));
    }

    @Test
    void wheelZoomsBetweenFourAndThirtyMetres(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        IsometricCameraController controller = controllerAtOrigin();
        controller.setViewportSize(1280, 720);
        source.setCursorPosition(640, 360);

        assertEquals(10.0f, controller.orthoHalfHeight(), EPSILON);
        source.setScrollDelta(1);
        step(input, controller, DT);
        assertEquals(9.0f, controller.orthoHalfHeight(), EPSILON);

        controller.setOrthoHalfHeight(4);
        source.setScrollDelta(1);
        step(input, controller, DT);
        assertEquals(4.0f, controller.orthoHalfHeight(), EPSILON);

        controller.setOrthoHalfHeight(30);
        source.setScrollDelta(-1);
        step(input, controller, DT);
        assertEquals(30.0f, controller.orthoHalfHeight(), EPSILON);
    }

    @Test
    void zoomIsCentredOnTheCursorsGroundPoint(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        IsometricCameraController controller = controllerAtOrigin();
        controller.setViewportSize(1280, 720);
        // The cursor a quarter across and a quarter down.
        source.setCursorPosition(960, 180);
        Vec2 cursorNdc = new Vec2(0.5f, 0.5f);
        Vec3 groundBefore = controller.groundPointUnderCursor(cursorNdc, 1280.0f / 720.0f);

        source.setScrollDelta(1);
        step(input, controller, DT);

        Vec3 groundAfter = controller.groundPointUnderCursor(cursorNdc, 1280.0f / 720.0f);
        assertTrue(groundBefore.epsilonEquals(groundAfter, 1e-3f),
                "ground point moved: " + groundBefore + " -> " + groundAfter);
        // ...and the focus did move (the zoom re-anchored it).
        assertFalse(controller.focus().epsilonEquals(Vec3.ZERO, 1e-3f));
    }

    @Test
    void zoomAboutTheScreenCentreLeavesTheFocusAlone(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        IsometricCameraController controller = controllerAtOrigin();
        controller.setViewportSize(1280, 720);
        source.setCursorPosition(640, 360);

        source.setScrollDelta(1);
        step(input, controller, DT);

        assertTrue(controller.focus().epsilonEquals(Vec3.ZERO, 1e-3f));
        assertEquals(9.0f, controller.orthoHalfHeight(), EPSILON);
    }

    @Test
    void qAndERotateInNinetyDegreeStepsWithHalfSecondAnimation(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        IsometricCameraController controller = controllerAtOrigin();
        float startYaw = controller.yawRadians();

        source.pressAndReleaseKey(GLFW_KEY_Q);
        step(input, controller, 0.25f);
        assertTrue(controller.isRotating());
        // Mid-animation (0.25 s of 0.5 s) the yaw is halfway.
        assertEquals(startYaw + (float) Math.PI / 4, controller.yawRadians(), 0.02f);
        step(input, controller, 0.3f);
        assertFalse(controller.isRotating());
        assertEquals(startYaw + (float) Math.PI / 2, controller.yawRadians(), EPSILON);
        assertEquals(1, controller.yawSteps());

        // E undoes it.
        source.pressAndReleaseKey(GLFW_KEY_E);
        step(input, controller, 0.6f);
        assertEquals(startYaw, controller.yawRadians(), EPSILON);
        assertEquals(0, controller.yawSteps());

        // Four Q presses come back to the start.
        for (int i = 0; i < 4; i++) {
            source.pressAndReleaseKey(GLFW_KEY_Q);
            step(input, controller, 0.6f);
        }
        assertEquals(startYaw, controller.yawRadians(), EPSILON);
        assertEquals(0, controller.yawSteps());
    }

    @Test
    void wasdPansTheFocusScreenRelative(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        IsometricCameraController controller = controllerAtOrigin();

        source.pressKey(GLFW_KEY_W);
        step(input, controller, 1.0f);
        source.releaseKey(GLFW_KEY_W);
        // W pans up-screen (away from the camera, -X -Z at
        // yaw 45°) at 8 m/s for 1 s.
        assertTrue(controller.focus().epsilonEquals(
                new Vec3(-5.656854f, 0, -5.656854f), 0.05f),
                "focus: " + controller.focus());

        source.pressKey(GLFW_KEY_D);
        step(input, controller, 0.5f);
        source.releaseKey(GLFW_KEY_D);
        // D pans right (+X -Z at yaw 45°) 4 m further.
        assertTrue(controller.focus().epsilonEquals(
                new Vec3(-5.656854f + 2.828427f, 0, -5.656854f - 2.828427f), 0.05f),
                "focus: " + controller.focus());
    }

    @Test
    void panStaysPutWhileThePlayerStandsStill(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        IsometricCameraController controller = controllerAtOrigin();

        source.pressKey(GLFW_KEY_W);
        step(input, controller, 0.5f);
        source.releaseKey(GLFW_KEY_W);
        Vec3 panned = controller.focus();
        step(input, controller, 1.0f);
        assertTrue(controller.focus().epsilonEquals(panned, EPSILON),
                "focus drifted: " + panned + " -> " + controller.focus());
    }

    @Test
    void followDeadZoneIgnoresSmallPlayerMoves(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        PlayerController player = new PlayerController();
        player.spawn(new Vec3(0, PlayerController.EYE_HEIGHT, 0), new Vec3(0, 0, -1));
        IsometricCameraController controller = new IsometricCameraController(player);
        controller.snapToPlayer();

        // The player steps 0.5 m: inside the 1 m dead zone.
        player.spawn(new Vec3(0.5f, PlayerController.EYE_HEIGHT, 0), new Vec3(0, 0, -1));
        step(input, controller, 1.0f);
        assertTrue(controller.focus().epsilonEquals(Vec3.ZERO, EPSILON));
    }

    @Test
    void followCatchesUpWithLookAheadOnceBeyondTheDeadZone(@TempDir Path temp) {
        // The player walks with W on their own input; the
        // camera reads a second, quiet input, so no WASD pan
        // interferes — the same split the playthrough test
        // uses (WASD pans the camera in isometric; the player
        // walks by click-to-move, deferred — ADR 0018).
        FakeInputSource playerSource = new FakeInputSource();
        InputManager playerInput = manager(playerSource, temp.resolve("calibration-player.json"));
        FakeInputSource cameraSource = new FakeInputSource();
        InputManager cameraInput = manager(cameraSource, temp.resolve("calibration-camera.json"));
        PlayerController player = new PlayerController();
        player.spawn(new Vec3(0, PlayerController.EYE_HEIGHT, 0), new Vec3(0, 0, -1));
        IsometricCameraController controller = new IsometricCameraController(player);
        controller.snapToPlayer();

        playerSource.pressKey(GLFW_KEY_W);
        for (int frame = 0; frame < 60; frame++) {
            playerInput.update(DT);
            player.updateMovement(playerInput, DT, null);
            cameraInput.update(DT);
            controller.updateLook(cameraInput, DT);
            controller.updateMovement(cameraInput, DT, null);
        }
        playerSource.releaseKey(GLFW_KEY_W);
        // The player walked 4 m north; the focus followed and
        // leads by the look-ahead — minus the steady-state lag
        // of an exponential follow (walk 4 m/s over a 5/s rate
        // trails the target by 0.8 m), so the focus sits at
        // about (0, 0, -4.2): ahead of the player, behind the
        // 1 m look-ahead point.
        assertTrue(controller.focus().epsilonEquals(new Vec3(0, 0, -4.2f), 0.3f),
                "focus: " + controller.focus());
        assertTrue(controller.focus().z() < player.position().z());
    }

    @Test
    void sPansDownScreenTowardTheCamera(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        IsometricCameraController controller = controllerAtOrigin();

        source.pressKey(GLFW_KEY_S);
        step(input, controller, 0.5f);
        source.releaseKey(GLFW_KEY_S);
        // S pans down-screen (toward the camera, +X +Z at yaw
        // 45°) at 8 m/s for 0.5 s.
        assertTrue(controller.focus().epsilonEquals(
                new Vec3(2.828427f, 0, 2.828427f), 0.05f),
                "focus: " + controller.focus());
    }
}
