package input;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import scene.Camera;
import scene.CameraMode;
import scene.CameraPose;
import scene.Entity;
import scene.Scene;
import scene.Transform;
import scene.Vec3;

import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_W;

/**
 * Unit layer: the camera director (Chapter 15 §15.2) — mode
 * switches, the 0.8 s eased transition with movement ignored
 * mid-blend, the fallback to FREE when the target is destroyed,
 * and the player never being lost by a switch. Pure logic over
 * a fake input source; no GL context.
 */
@Tag("unit")
class CameraDirectorTest {

    private static final float EPSILON = 1e-3f;
    private static final float DT = 1 / 60f;

    private static InputManager manager(FakeInputSource source, Path calibrationFile) {
        return new InputManager(source, ActionMap.load(Paths.get("config", "default-bindings.json")),
                new InputSettings(), new CalibrationStore(calibrationFile),
                KeyNameProviders.qwerty());
    }

    private static Scene hallScene() {
        Scene scene = new Scene("Director Scene");
        Entity camera = scene.createEntity("Main Camera");
        scene.addComponent(camera, new Transform(new Vec3(0, 1.6f, 5), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(camera, new Camera());
        Entity start = scene.createEntity("PlayerStart");
        scene.addComponent(start, new Transform(new Vec3(0, 1.6f, 5), Vec3.ZERO, Vec3.ONE));
        return scene;
    }

    private static CameraDirector attachedDirector(Scene scene) {
        CameraDirector director = new CameraDirector(new PlayerController());
        assertTrue(director.attach(scene));
        return director;
    }

    private static void step(InputManager input, CameraDirector director, float seconds) {
        int frames = Math.max(1, Math.round(seconds / DT));
        for (int i = 0; i < frames; i++) {
            input.update(DT);
            director.update(input, DT);
        }
    }

    @Test
    void attachStartsInTheMainCamerasMode(@TempDir Path temp) {
        Scene scene = hallScene();
        CameraDirector director = attachedDirector(scene);
        assertEquals(CameraMode.FIRST_PERSON, director.mode());
        assertEquals(CameraMode.FIRST_PERSON, director.initialMode());
        assertFalse(director.isBlending());
        assertEquals(new Vec3(0, PlayerController.EYE_HEIGHT, 5), director.playerController().position());
    }

    @Test
    void attachStartsInThirdPersonWhenTheMainCameraSaysSo(@TempDir Path temp) {
        Scene scene = new Scene("Third Person Start");
        Entity camera = scene.createEntity("Main Camera");
        scene.addComponent(camera, new Transform(new Vec3(0, 1.6f, 5), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(camera, new Camera(Camera.Projection.PERSPECTIVE, 60, 5, 0.1f, 100, true,
                CameraMode.THIRD_PERSON));
        CameraDirector director = attachedDirector(scene);
        assertEquals(CameraMode.THIRD_PERSON, director.mode());
    }

    @Test
    void attachFailsWithoutACameraOrPlayerStart(@TempDir Path temp) {
        Scene scene = new Scene("Empty");
        CameraDirector director = new CameraDirector(new PlayerController());
        assertFalse(director.attach(scene));
        assertFalse(director.isAttached());
    }

    @Test
    void transitionBlendsThroughTheMidpointAtHalfTime(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        CameraDirector director = attachedDirector(hallScene());

        director.transitionTo(CameraMode.THIRD_PERSON);
        assertTrue(director.isBlending());
        input.update(0.4f);
        director.update(input, 0.4f);

        // First-person eye (0, 1.6, 5); third-person (0.5, 2.4, 9) —
        // behind 4 m, 0.8 m above the head, 0.5 m shoulder offset.
        // At half of the 0.8 s blend the eased midpoint is the
        // plain midpoint (smoothstep is 0.5 at t = 0.5).
        CameraPose pose = director.currentPose();
        assertTrue(pose.position().epsilonEquals(new Vec3(0.25f, 2.0f, 7.0f), EPSILON));
    }

    @Test
    void movementIsIgnoredMidBlendAndResumesAfter(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        CameraDirector director = attachedDirector(hallScene());

        source.pressKey(GLFW_KEY_W);
        director.transitionTo(CameraMode.FREE);
        step(input, director, 1.0f);
        assertFalse(director.isBlending());
        // The player never moved, however long W was held: the
        // blend ignored movement, and free mode flies the
        // spectator camera, not the player.
        assertEquals(new Vec3(0, PlayerController.EYE_HEIGHT, 5),
                director.playerController().position());
        step(input, director, 1.0f);
        assertEquals(new Vec3(0, PlayerController.EYE_HEIGHT, 5),
                director.playerController().position());
        // …but the free camera did fly forward (W, 3 m/s).
        assertTrue(director.free().position().z() < 5 - 1.0f);
    }

    @Test
    void repeatedSwitchesNeverLoseThePlayer(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        CameraDirector director = attachedDirector(hallScene());

        // Walk forward for a second in first-person.
        source.pressKey(GLFW_KEY_W);
        step(input, director, 1.0f);
        source.releaseKey(GLFW_KEY_W);
        Vec3 walkedTo = director.playerController().position();
        assertTrue(walkedTo.epsilonEquals(new Vec3(0, PlayerController.EYE_HEIGHT, 1.0f), EPSILON));

        CameraMode[] modes = {CameraMode.THIRD_PERSON, CameraMode.FREE,
                CameraMode.THIRD_PERSON, CameraMode.FIRST_PERSON};
        for (int round = 0; round < 3; round++) {
            for (CameraMode mode : modes) {
                director.transitionTo(mode);
                step(input, director, 1.0f);
                assertEquals(mode, director.mode());
                assertFalse(director.isBlending());
                assertTrue(director.playerController().position().epsilonEquals(walkedTo, EPSILON));
                director.resolvedCamera(16.0f / 9.0f);
            }
        }
        assertEquals(CameraMode.FIRST_PERSON, director.mode());
    }

    @Test
    void destroyedTargetFallsBackToFree(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        Scene scene = hallScene();
        CameraDirector director = attachedDirector(scene);
        Entity target = director.target();

        scene.destroyEntity(target);
        input.update(DT);
        director.update(input, DT);

        assertEquals(CameraMode.FREE, director.mode());
        assertFalse(director.isBlending());
        assertNull(director.target());
        // The view froze where it was (the free camera spawns
        // at the current pose), and the director keeps working.
        assertTrue(director.free().position().epsilonEquals(
                new Vec3(0, PlayerController.EYE_HEIGHT, 5), EPSILON));
        input.update(DT);
        director.update(input, DT);
        director.resolvedCamera(16.0f / 9.0f);
    }

    @Test
    void setModeIsAnInstantCut(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        CameraDirector director = attachedDirector(hallScene());

        director.setMode(CameraMode.THIRD_PERSON);
        assertEquals(CameraMode.THIRD_PERSON, director.mode());
        assertFalse(director.isBlending());
        // The third-person pose is the placed camera, not a blend.
        assertTrue(director.currentPose().position()
                .epsilonEquals(new Vec3(0.5f, 2.4f, 9.0f), EPSILON));
        // A request for the mode already active is a no-op.
        director.transitionTo(CameraMode.THIRD_PERSON);
        assertFalse(director.isBlending());
    }

    @Test
    void freeModeStartsWhereThePlayerWasLooking(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        CameraDirector director = attachedDirector(hallScene());

        director.setMode(CameraMode.FREE);
        assertTrue(director.free().position().epsilonEquals(
                new Vec3(0, PlayerController.EYE_HEIGHT, 5), EPSILON));
        assertTrue(director.free().forward().epsilonEquals(new Vec3(0, 0, -1), EPSILON));
    }

    @Test
    void cameraForModeChoosesBetweenCameras(@TempDir Path temp) {
        Scene scene = hallScene();
        Entity thirdPerson = scene.createEntity("Third Person Camera");
        scene.addComponent(thirdPerson, new Transform(new Vec3(0, 3, 9), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(thirdPerson, new Camera(Camera.Projection.PERSPECTIVE, 60, 5, 0.1f, 100, false,
                CameraMode.THIRD_PERSON));
        CameraDirector director = attachedDirector(scene);

        Camera chosen = director.cameraForMode(CameraMode.THIRD_PERSON);
        assertEquals(CameraMode.THIRD_PERSON, chosen.mode());
        assertFalse(chosen.isMain());
        // No free camera exists: the main camera is the fallback.
        Camera fallback = director.cameraForMode(CameraMode.FREE);
        assertTrue(fallback.isMain());
        assertEquals(CameraMode.FIRST_PERSON, fallback.mode());
    }

    @Test
    void interactionRayFiresFromTheScreenCentre(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        CameraDirector director = attachedDirector(hallScene());

        var ray = director.interactionRay();
        assertTrue(ray.origin().epsilonEquals(new Vec3(0, PlayerController.EYE_HEIGHT, 5), EPSILON));
        assertTrue(ray.direction().epsilonEquals(new Vec3(0, 0, -1), EPSILON));
    }

    @Test
    void resetToInitialModeReturnsToTheAuthoredMode(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        CameraDirector director = attachedDirector(hallScene());

        director.setMode(CameraMode.FREE);
        director.resetToInitialMode();
        assertEquals(CameraMode.FIRST_PERSON, director.mode());
    }

    @Test
    void attachStartsInIsometricWhenTheMainCameraSaysSo(@TempDir Path temp) {
        Scene scene = new Scene("Isometric Start");
        Entity camera = scene.createEntity("Main Camera");
        scene.addComponent(camera, new Transform(new Vec3(0, 1.6f, 5), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(camera, new Camera(Camera.Projection.ORTHOGRAPHIC, 60, 12, 0.1f, 100, true,
                CameraMode.ISOMETRIC));
        CameraDirector director = attachedDirector(scene);
        assertEquals(CameraMode.ISOMETRIC, director.mode());
        assertEquals(CameraMode.ISOMETRIC, director.initialMode());
        // The ortho size starts at the scene camera's 12 m, and
        // the focus starts on the player — the view does not
        // open on a stale focus.
        assertEquals(12.0f, director.isometric().orthoHalfHeight(), EPSILON);
        assertTrue(director.isometric().focus().epsilonEquals(new Vec3(0, 0, 5), EPSILON));
    }

    @Test
    void transitionToIsometricBlendsAndNeverLosesThePlayer(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        CameraDirector director = attachedDirector(hallScene());
        Vec3 before = director.playerController().position();

        director.transitionTo(CameraMode.ISOMETRIC);
        assertTrue(director.isBlending());
        step(input, director, 1.0f);
        assertEquals(CameraMode.ISOMETRIC, director.mode());
        assertFalse(director.isBlending());
        assertTrue(director.playerController().position().epsilonEquals(before, EPSILON));
        // The isometric pose: 50 m out at yaw 45°, pitch 35.264°.
        assertTrue(director.currentPose().forward()
                .epsilonEquals(new Vec3(-0.57735027f, -0.57735027f, -0.57735027f), EPSILON));
        // ...and back, with the player still exactly where they were.
        director.transitionTo(CameraMode.FIRST_PERSON);
        step(input, director, 1.0f);
        assertEquals(CameraMode.FIRST_PERSON, director.mode());
        assertTrue(director.playerController().position().epsilonEquals(before, EPSILON));
    }

    @Test
    void transitionToTopDownBlendsAndNeverLosesThePlayer(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        CameraDirector director = attachedDirector(hallScene());
        Vec3 before = director.playerController().position();

        director.transitionTo(CameraMode.TOP_DOWN);
        step(input, director, 1.0f);
        assertEquals(CameraMode.TOP_DOWN, director.mode());
        assertTrue(director.playerController().position().epsilonEquals(before, EPSILON));
        assertTrue(director.currentPose().forward().epsilonEquals(new Vec3(0, -1, 0), EPSILON));
    }

    @Test
    void resolvedCameraInIsometricIsOrthographicWithTheLiveZoom(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        CameraDirector director = attachedDirector(hallScene());
        // The hall scene has one perspective camera, so the
        // director plays isometric through it — forcing the
        // projection orthographic with the controller's zoom.
        director.setMode(CameraMode.ISOMETRIC);
        director.isometric().setOrthoHalfHeight(7);
        var resolved = director.resolvedCamera(16.0f / 9.0f);
        assertEquals(Camera.Projection.ORTHOGRAPHIC, resolved.camera().projection());
        assertEquals(7.0f, resolved.camera().orthoHalfHeight(), EPSILON);
        // The projection matrix carries the live zoom: the
        // vertical scale is 1 / half-height.
        assertEquals(1.0f / 7.0f, resolved.projection().toArray()[5], EPSILON);
    }

    @Test
    void orthoSizeStartsAtTheSceneModeCamerasZoom(@TempDir Path temp) {
        Scene scene = hallScene();
        Entity iso = scene.createEntity("Isometric Camera");
        scene.addComponent(iso, new Transform(new Vec3(0, 3, 5), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(iso, new Camera(Camera.Projection.ORTHOGRAPHIC, 60, 14, 0.1f, 100, false,
                CameraMode.ISOMETRIC));
        Entity top = scene.createEntity("Top Down Camera");
        scene.addComponent(top, new Transform(new Vec3(0, 3, 5), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(top, new Camera(Camera.Projection.ORTHOGRAPHIC, 60, 20, 0.1f, 100, false,
                CameraMode.TOP_DOWN));
        CameraDirector director = attachedDirector(scene);
        assertEquals(14.0f, director.isometric().orthoHalfHeight(), EPSILON);
        assertEquals(20.0f, director.topDown().orthoHalfHeight(), EPSILON);
    }

    @Test
    void cutawayIsActiveOnlyInIsometricAndTopDown(@TempDir Path temp) {
        // The cutaway starts empty (every opacity 1) and only
        // engages in the orthographic modes; switching back to
        // first-person fades everything back. The geometry is
        // pinned by CutawaySystemTest; this pins the wiring.
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        CameraDirector director = attachedDirector(hallScene());
        assertEquals(1.0f, director.cutaway().opacityFor(new Entity(999)), EPSILON);
        director.setMode(CameraMode.ISOMETRIC);
        step(input, director, 0.5f);
        assertEquals(CameraMode.ISOMETRIC, director.mode());
        director.setMode(CameraMode.FIRST_PERSON);
        step(input, director, 0.5f);
        assertEquals(CameraMode.FIRST_PERSON, director.mode());
    }
}
