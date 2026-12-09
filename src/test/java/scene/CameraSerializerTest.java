package scene;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the Camera component in the .scene.json format —
 * round-trips, the two-main-cameras rejection, and the near-plane
 * clamp. No GL context.
 */
@Tag("unit")
class CameraSerializerTest {

    private static final float EPSILON = 1e-5f;

    @Test
    void cameraRoundTripsThroughJson() throws Exception {
        Scene scene = new Scene("Camera Round Trip");
        Entity cameraEntity = scene.createEntity("Main Camera");
        scene.addComponent(cameraEntity, new Transform(new Vec3(0, 1.6f, 5), new Vec3(0, 30, 0), Vec3.ONE));
        scene.addComponent(cameraEntity, new Camera(Camera.Projection.PERSPECTIVE, 55, 5, 0.5f, 200, true));
        Entity ortho = scene.createEntity("Iso Camera");
        scene.addComponent(ortho, new Transform(new Vec3(5, 5, 5), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(ortho, new Camera(Camera.Projection.ORTHOGRAPHIC, 60, 8, 0.1f, 100, false));

        SceneSerializer serializer = new SceneSerializer();
        Scene loaded = serializer.fromJson(serializer.toJson(scene));

        Camera main = loaded.getComponent(loaded.getEntity(1), Camera.class);
        assertEquals(Camera.Projection.PERSPECTIVE, main.projection());
        assertEquals(55.0f, main.fovDegrees(), EPSILON);
        assertEquals(0.5f, main.near(), EPSILON);
        assertEquals(200.0f, main.far(), EPSILON);
        assertTrue(main.isMain());
        Camera iso = loaded.getComponent(loaded.getEntity(2), Camera.class);
        assertEquals(Camera.Projection.ORTHOGRAPHIC, iso.projection());
        assertEquals(8.0f, iso.orthoHalfHeight(), EPSILON);
    }

    @Test
    void twoMainCamerasAreRejectedAtLoad() {
        String json = """
                {
                  "format": "engine-scene",
                  "formatVersion": 1,
                  "name": "Two Mains",
                  "entities": [
                    {"id": 1, "name": "A", "components": {"Camera": {"isMain": true}}},
                    {"id": 2, "name": "B", "components": {"Camera": {"isMain": true}}}
                  ]
                }
                """;
        assertThrows(SceneLoadException.class, () -> new SceneSerializer().fromJson(json));
    }

    @Test
    void nonPositiveNearIsClampedWithDefaultsKept() throws Exception {
        String json = """
                {
                  "format": "engine-scene",
                  "formatVersion": 1,
                  "name": "Bad Near",
                  "entities": [
                    {"id": 1, "name": "A", "components": {"Camera": {"near": 0, "far": 50, "isMain": true}}}
                  ]
                }
                """;
        Scene loaded = new SceneSerializer().fromJson(json);
        Camera camera = loaded.getComponent(loaded.getEntity(1), Camera.class);
        assertEquals(Camera.DEFAULT_NEAR, camera.near(), EPSILON);
        assertEquals(50.0f, camera.far(), EPSILON);
    }

    @Test
    void unknownProjectionIsRejected() {
        String json = """
                {
                  "format": "engine-scene",
                  "formatVersion": 1,
                  "name": "Bad Projection",
                  "entities": [
                    {"id": 1, "name": "A", "components": {"Camera": {"projection": "fisheye"}}}
                  ]
                }
                """;
        assertThrows(SceneLoadException.class, () -> new SceneSerializer().fromJson(json));
    }

    @Test
    void modeRoundTripsThroughJson() throws Exception {
        Scene scene = new Scene("Mode Round Trip");
        Entity cameraEntity = scene.createEntity("Third Person Camera");
        scene.addComponent(cameraEntity, new Transform(new Vec3(0, 1.6f, 5), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(cameraEntity, new Camera(Camera.Projection.PERSPECTIVE, 60, 5, 0.1f, 100, false,
                CameraMode.THIRD_PERSON));

        SceneSerializer serializer = new SceneSerializer();
        Scene loaded = serializer.fromJson(serializer.toJson(scene));

        Camera loadedCamera = loaded.getComponent(loaded.getEntity(1), Camera.class);
        assertEquals(CameraMode.THIRD_PERSON, loadedCamera.mode());
    }

    @Test
    void missingModeDefaultsToFirstPerson() throws Exception {
        String json = """
                {
                  "format": "engine-scene",
                  "formatVersion": 1,
                  "name": "No Mode",
                  "entities": [
                    {"id": 1, "name": "A", "components": {"Camera": {"isMain": true}}}
                  ]
                }
                """;
        Scene loaded = new SceneSerializer().fromJson(json);
        Camera camera = loaded.getComponent(loaded.getEntity(1), Camera.class);
        assertEquals(CameraMode.FIRST_PERSON, camera.mode());
    }

    @Test
    void unknownModeIsRejected() {
        String json = """
                {
                  "format": "engine-scene",
                  "formatVersion": 1,
                  "name": "Bad Mode",
                  "entities": [
                    {"id": 1, "name": "A", "components": {"Camera": {"mode": "side_scroller"}}}
                  ]
                }
                """;
        // A mode this build does not know is a load error, never
        // a silent first-person. "isometric" used to be the
        // unknown mode here; Issue 19 knows it now.
        assertThrows(SceneLoadException.class, () -> new SceneSerializer().fromJson(json));
    }

    @Test
    void isometricAndTopDownModesRoundTripThroughJson() throws Exception {
        Scene scene = new Scene("Ortho Modes Round Trip");
        Entity iso = scene.createEntity("Isometric Camera");
        scene.addComponent(iso, new Transform(new Vec3(0, 1.6f, 5), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(iso, new Camera(Camera.Projection.ORTHOGRAPHIC, 60, 10, 0.1f, 100, false,
                CameraMode.ISOMETRIC));
        Entity top = scene.createEntity("Top Down Camera");
        scene.addComponent(top, new Transform(new Vec3(0, 1.6f, 5), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(top, new Camera(Camera.Projection.ORTHOGRAPHIC, 60, 10, 0.1f, 100, false,
                CameraMode.TOP_DOWN));

        SceneSerializer serializer = new SceneSerializer();
        Scene loaded = serializer.fromJson(serializer.toJson(scene));

        assertEquals(CameraMode.ISOMETRIC,
                loaded.getComponent(loaded.getEntity(1), Camera.class).mode());
        assertEquals(CameraMode.TOP_DOWN,
                loaded.getComponent(loaded.getEntity(2), Camera.class).mode());
    }
}
