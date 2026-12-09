package input;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import scene.Aabb;
import scene.MeshRenderer;
import scene.Scene;
import scene.Transform;
import scene.TransformSystem;
import scene.Vec3;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the third-person controller (Chapter 15 §15.5) —
 * placement behind/above with a shoulder offset, wheel zoom,
 * and wall pull-in. Pure logic over a fake input source; no GL
 * context.
 */
@Tag("unit")
class ThirdPersonCameraControllerTest {

    private static final float EPSILON = 1e-3f;
    private static final float DT = 1 / 60f;

    private static InputManager manager(FakeInputSource source, Path calibrationFile) {
        return new InputManager(source, ActionMap.load(Paths.get("config", "default-bindings.json")),
                new InputSettings(), new CalibrationStore(calibrationFile),
                KeyNameProviders.qwerty());
    }

    private static ThirdPersonCameraController controllerAtOrigin() {
        PlayerController player = new PlayerController();
        player.spawn(new Vec3(0, PlayerController.EYE_HEIGHT, 0), new Vec3(0, 0, -1));
        return new ThirdPersonCameraController(player);
    }

    @Test
    void cameraSitsBehindAboveAndToTheShoulder() {
        ThirdPersonCameraController controller = controllerAtOrigin();
        Vec3 position = controller.pose().position();
        // Head (0, 1.6, 0) + back 4 m + 0.8 m up + 0.5 m right.
        assertTrue(position.epsilonEquals(new Vec3(0.5f, 2.4f, 4.0f), EPSILON));
        // …and looks back at the head.
        assertTrue(controller.pose().forward()
                .epsilonEquals(new Vec3(-0.5f, -0.8f, -4.0f).normalised(), EPSILON));
    }

    @Test
    void wheelZoomsBetweenTwoAndEightMetres(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        ThirdPersonCameraController controller = controllerAtOrigin();

        assertEquals(ThirdPersonCameraController.DEFAULT_DISTANCE, controller.distance(), EPSILON);
        source.setScrollDelta(1);
        input.update(DT);
        controller.updateMovement(input, DT, null);
        assertEquals(3.6f, controller.distance(), EPSILON);
        source.setScrollDelta(-1);
        input.update(DT);
        controller.updateMovement(input, DT, null);
        assertEquals(4.0f, controller.distance(), 0.01f);

        for (int i = 0; i < 40; i++) {
            source.setScrollDelta(1);
            input.update(DT);
            controller.updateMovement(input, DT, null);
        }
        assertEquals(ThirdPersonCameraController.MIN_DISTANCE, controller.distance(), EPSILON);
        for (int i = 0; i < 40; i++) {
            source.setScrollDelta(-1);
            input.update(DT);
            controller.updateMovement(input, DT, null);
        }
        assertEquals(ThirdPersonCameraController.MAX_DISTANCE, controller.distance(), EPSILON);
    }

    @Test
    void wallPullInStopsTheCameraInFrontOfTheWall() {
        ThirdPersonCameraController controller = controllerAtOrigin();
        // A wall across the camera's path: the ray from the head
        // (0, 1.6, 0) toward (0.5, 2.4, 4) enters it at z = 2,
        // t ≈ 2.055 m along the ray.
        controller.setOccluders(List.of(
                new Aabb(new Vec3(-1, 1.5f, 2), new Vec3(1, 3, 3))));
        Vec3 head = new Vec3(0, PlayerController.EYE_HEIGHT, 0);
        Vec3 desired = new Vec3(0.5f, 2.4f, 4.0f);
        float pulled = controller.pullInDistance(head, desired);
        assertEquals(2.055f - ThirdPersonCameraController.WALL_MARGIN, pulled, 0.01f);
        // The pose honours it: the camera is 1.955 m from the head, not 4.11 m.
        Vec3 offset = controller.pose().position().subtract(head);
        float distance = (float) Math.sqrt(offset.dot(offset));
        assertEquals(pulled, distance, 0.01f);
    }

    @Test
    void wallPullInNeverGoesCloserThanHalfAMetre() {
        ThirdPersonCameraController controller = controllerAtOrigin();
        // A wall right at the player's head.
        controller.setOccluders(List.of(
                new Aabb(new Vec3(-1, 1, -0.5f), new Vec3(1, 2, 0.5f))));
        Vec3 head = new Vec3(0, PlayerController.EYE_HEIGHT, 0);
        float pulled = controller.pullInDistance(head, new Vec3(0.5f, 2.4f, 4.0f));
        assertEquals(ThirdPersonCameraController.MIN_PLAYER_DISTANCE, pulled, EPSILON);
    }

    @Test
    void noOccluderMeansTheFullDistance() {
        ThirdPersonCameraController controller = controllerAtOrigin();
        controller.setOccluders(List.of());
        Vec3 head = new Vec3(0, PlayerController.EYE_HEIGHT, 0);
        float pulled = controller.pullInDistance(head, new Vec3(0.5f, 2.4f, 4.0f));
        assertEquals((float) Math.sqrt(0.25f + 0.64f + 16.0f), pulled, EPSILON);
    }

    @Test
    void occludersComeFromTheScenesMeshEntities() {
        Scene scene = new Scene("Occluders");
        var ground = scene.createEntity("Ground");
        scene.addComponent(ground, new Transform(new Vec3(0, 0, 0), Vec3.ZERO, new Vec3(12, 1, 12)));
        scene.addComponent(ground, new MeshRenderer("primitive:plane", "materials/checker-ground.material.json",
                true, 0));
        new TransformSystem().update(scene, 0);

        List<Aabb> occluders = ThirdPersonCameraController.occludersFromScene(scene);
        assertEquals(1, occluders.size());
        // The unit cube through the ground's world matrix: 12 × 1 × 12, centred on the origin.
        assertTrue(occluders.get(0).min().epsilonEquals(new Vec3(-6, -0.5f, -6), EPSILON));
        assertTrue(occluders.get(0).max().epsilonEquals(new Vec3(6, 0.5f, 6), EPSILON));
    }
}
