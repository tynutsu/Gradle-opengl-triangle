package editor;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import scene.Scene;
import scene.SceneSerializer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the editor sidecar — the scene file's
 * {@code "editor"} block is preserved verbatim by the serializer
 * (Chapter 04 §4.3) and round-trips through the editor camera.
 * No GL, no files.
 */
@Tag("unit")
public class EditorSidecarTest {

    private static final String SCENE_WITH_SIDECAR = """
            {
              "format": "engine-scene",
              "formatVersion": 1,
              "name": "Sidecar",
              "editor": {
                "camera": {
                  "position": [0, 1.6, 5],
                  "target": [1, 2, 3],
                  "yawDegrees": 30,
                  "pitchDegrees": -10,
                  "distance": 7.5,
                  "speed": 2.5,
                  "orthographic": true,
                  "orthoHalfHeight": 4
                }
              },
              "entities": []
            }
            """;

    @Test
    void serializerPreservesTheEditorBlockVerbatim() throws Exception {
        Scene scene = new SceneSerializer().fromJson(SCENE_WITH_SIDECAR);
        assertNotNull(scene.editorBlock());
        String json = new SceneSerializer().toJson(scene);
        assertTrue(json.contains("\"editor\""));
        assertTrue(json.contains("yawDegrees"));
        Scene reloaded = new SceneSerializer().fromJson(json);
        assertNotNull(reloaded.editorBlock());
        assertEquals(scene.editorBlock(), reloaded.editorBlock());
    }

    @Test
    void cameraReadsTheSidecar() throws Exception {
        Scene scene = new SceneSerializer().fromJson(SCENE_WITH_SIDECAR);
        EditorCamera camera = new EditorCamera();
        camera.fromJson(scene.editorBlock());
        assertEquals(1, camera.target().x(), 0.001f);
        assertEquals(2, camera.target().y(), 0.001f);
        assertEquals(3, camera.target().z(), 0.001f);
        assertEquals(30, camera.yawDegrees(), 0.001f);
        assertEquals(-10, camera.pitchDegrees(), 0.001f);
        assertEquals(7.5f, camera.distance(), 0.001f);
        assertEquals(2.5f, camera.speed(), 0.001f);
        assertTrue(camera.orthographic());
        assertEquals(4, camera.orthoHalfHeight(), 0.001f);
    }

    @Test
    void sceneWithoutASidecarKeepsTheDefaultCamera() throws Exception {
        Scene scene = new SceneSerializer().fromJson("""
                {"format": "engine-scene", "formatVersion": 1, "name": "Plain", "entities": []}
                """);
        assertEquals(null, scene.editorBlock());
        EditorCamera camera = new EditorCamera();
        camera.fromJson(scene.editorBlock());
        assertEquals(0, camera.target().x(), 0.001f);
    }
}
