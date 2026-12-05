package scene;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the shipped reference PBR scene
 * ({@code assets/scenes/reference-pbr.scene.json}) — it loads,
 * it has the camera and the calibration row, and it round-trips
 * byte-identically through the serializer, so the file on disk
 * is the canonical form. No GL context.
 */
@Tag("unit")
class ReferenceSceneTest {

    private static final Path SCENE_FILE = Paths.get("assets", "scenes", "reference-pbr.scene.json");

    @Test
    void referenceSceneLoadsWithCameraAndCalibrationRow() throws Exception {
        Scene scene = new SceneSerializer().load(SCENE_FILE);
        assertEquals("Reference PBR", scene.name());
        assertEquals(12, scene.entityCount());
        assertEquals(1, scene.entitiesWith(Camera.class).size());
        assertTrue(scene.getComponent(scene.getEntity(1), Camera.class).isMain());
        assertEquals(Light.Type.POINT, scene.getComponent(scene.getEntity(10), Light.class).type());
        assertEquals(Light.Type.DIRECTIONAL, scene.getComponent(scene.getEntity(12), Light.class).type());
        assertTrue(scene.getComponent(scene.getEntity(12), Light.class).castShadow());
        // The calibration row: five spheres, metallic 0 -> 1.
        for (int i = 0; i < 5; i++) {
            assertTrue(scene.getComponent(scene.getEntity(3 + i), MeshRenderer.class)
                    .materialAssetId().endsWith("calib-" + i + ".material.json"));
        }
        // Every mesh id in the scene is a built-in primitive.
        for (scene.Entity entity : scene.entitiesWith(MeshRenderer.class)) {
            String mesh = scene.getComponent(entity, MeshRenderer.class).meshAssetId();
            assertTrue(renderEngine.MeshCache.isKnown(mesh), "unknown mesh in the reference scene: " + mesh);
        }
    }

    @Test
    void referenceSceneRoundTripsByteIdentically() throws Exception {
        String onDisk = Files.readString(SCENE_FILE);
        Scene scene = new SceneSerializer().load(SCENE_FILE);
        assertEquals(onDisk, new SceneSerializer().toJson(scene));
    }
}
