package editor;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import scene.Camera;
import scene.CameraSystem;
import scene.Entity;
import scene.Light;
import scene.Mat4;
import scene.MeshRenderer;
import scene.Scene;
import scene.SceneSerializer;
import scene.SystemScheduler;
import scene.Transform;
import scene.TransformSystem;
import scene.Vec3;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: play mode (Chapter 04 §4.7) — snapshot, pause,
 * resume, stop-restore and the game camera — with no window and
 * no GL. Fails if Stop does not restore the scene file
 * byte-identically, if a second Play overwrites the snapshot,
 * or if the game camera does not come from the scene's camera
 * (or its PlayerStart marker when there is none).
 */
@Tag("unit")
public class PlayModeTest {

    private static Scene sceneWithCubeAndLight() {
        Scene scene = new Scene("Play");
        Entity cube = scene.createEntity("Cube");
        scene.addComponent(cube, new Transform(Vec3.ZERO, Vec3.ZERO, Vec3.ONE));
        scene.addComponent(cube, new MeshRenderer("primitive:cube"));
        Entity light = scene.createEntity("Light");
        scene.addComponent(light, new Transform(new Vec3(0, 3, 0), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(light, new Light(Light.Type.POINT, new Vec3(1, 1, 1), 2.0f, 8.0f,
                Light.DEFAULT_INNER_CONE_DEGREES, Light.DEFAULT_OUTER_CONE_DEGREES,
                false, Light.DEFAULT_SHADOW_MAP_SIZE));
        return scene;
    }

    private static void updateTransforms(Scene scene) {
        SystemScheduler scheduler = new SystemScheduler();
        scheduler.add(new TransformSystem(), 0);
        scheduler.update(scene, 1f / 60f);
    }

    @Test
    void gameCameraFromControllerFollowsTheWalkedPose() {
        Scene scene = sceneWithCubeAndLight();
        Entity cameraEntity = scene.createEntity("Main Camera");
        scene.addComponent(cameraEntity,
                new Transform(new Vec3(0, 1.6f, 5), Vec3.ZERO, Vec3.ONE));
        Camera camera = new Camera();
        scene.addComponent(cameraEntity, camera);
        updateTransforms(scene);

        input.PlayerController controller = new input.PlayerController();
        assertTrue(controller.attach(scene));
        input.FakeInputSource source = new input.FakeInputSource();
        input.InputManager manager = new input.InputManager(source,
                input.ActionMap.load(java.nio.file.Paths.get("config", "default-bindings.json")),
                new input.InputSettings(),
                new input.CalibrationStore(java.nio.file.Paths.get("config", "input-calibration.json")),
                input.KeyNameProviders.qwerty());
        source.pressKey(org.lwjgl.glfw.GLFW.GLFW_KEY_W);
        manager.update(1 / 60f);
        controller.update(manager, 1, scene);
        updateTransforms(scene);

        CameraSystem.ResolvedCamera resolved = PlayMode.gameCamera(scene, 16f / 9f, controller);
        // One second forward at 4 m/s from z=5: the controller is now near z=1.
        assertEquals(1.0f, controller.position().z(), 0.01f);
        assertEquals(1.6f, controller.position().y(), 0.01f);
        // And the game camera looks from exactly that pose.
        Mat4 expectedView = Mat4.lookAt(controller.position(),
                controller.position().add(controller.forward()), new Vec3(0, 1, 0));
        assertEquals(expectedView, resolved.view());
    }

    @Test
    void gameCameraFallsBackWhenTheControllerCannotAttach() {
        Scene scene = sceneWithCubeAndLight();
        input.PlayerController controller = new input.PlayerController();
        assertFalse(controller.attach(scene));
        CameraSystem.ResolvedCamera withController = PlayMode.gameCamera(scene, 16f / 9f, controller);
        CameraSystem.ResolvedCamera fixed = PlayMode.gameCamera(scene, 16f / 9f);
        assertEquals(fixed.view(), withController.view());
        assertEquals(fixed.projection(), withController.projection());
    }

    @Test
    void stopRestoresSceneByteIdentical() {
        Scene scene = sceneWithCubeAndLight();
        String before = new SceneSerializer().toJson(scene);
        PlayMode mode = new PlayMode();
        assertTrue(mode.start(scene));

        // A system moving an entity and adding one mid-play: the
        // kind of change Stop must undo exactly.
        Entity cube = scene.getEntity(1);
        scene.getComponent(cube, Transform.class).setPosition(new Vec3(5, 0, -3));
        Entity extra = scene.createEntity("Extra");
        scene.addComponent(extra, new Transform(new Vec3(1, 1, 1), Vec3.ZERO, Vec3.ONE));

        Scene restored = mode.stop();
        assertNotNull(restored);
        assertTrue(mode.isEditing());
        scene.copyFrom(restored);
        assertEquals(before, new SceneSerializer().toJson(scene));
        // A second Stop restores nothing.
        assertNull(mode.stop());
    }

    @Test
    void doublePlayKeepsTheFirstSnapshot() {
        Scene scene = sceneWithCubeAndLight();
        String before = new SceneSerializer().toJson(scene);
        PlayMode mode = new PlayMode();
        assertTrue(mode.start(scene));
        scene.getComponent(scene.getEntity(1), Transform.class).setPosition(new Vec3(5, 0, -3));
        // A second Play is a no-op, never a second snapshot.
        assertFalse(mode.start(scene));
        assertTrue(mode.isPlaying());
        scene.copyFrom(mode.stop());
        assertEquals(before, new SceneSerializer().toJson(scene));
    }

    @Test
    void stopWhileEditingReturnsNull() {
        PlayMode mode = new PlayMode();
        assertNull(mode.stop());
        assertTrue(mode.isEditing());
    }

    @Test
    void pauseFreezesDtAndResumeRestoresIt() {
        PlayMode mode = new PlayMode();
        assertFalse(mode.pause());
        assertFalse(mode.resume());
        Scene scene = sceneWithCubeAndLight();
        assertTrue(mode.start(scene));
        assertFalse(mode.resume());
        assertTrue(mode.pause());
        assertTrue(mode.isPaused());
        assertEquals(0f, mode.effectiveDt(1f / 60f));
        assertFalse(mode.pause());
        assertTrue(mode.resume());
        assertTrue(mode.isPlaying());
        assertEquals(1f / 60f, mode.effectiveDt(1f / 60f));
        assertNotNull(mode.stop());
    }

    @Test
    void emptyScenePlaysAndStopsWithoutACrash() {
        Scene scene = new Scene("Empty");
        PlayMode mode = new PlayMode();
        assertTrue(mode.start(scene));
        Scene restored = mode.stop();
        assertNotNull(restored);
        assertEquals(0, restored.entityCount());
        assertEquals(new SceneSerializer().toJson(scene),
                new SceneSerializer().toJson(restored));
    }

    @Test
    void snapshotIsInMemoryOnly(@TempDir Path temp) throws Exception {
        Scene scene = sceneWithCubeAndLight();
        Path file = temp.resolve("play.scene.json");
        new SceneSerializer().save(scene, file);
        String fileBefore = Files.readString(file, StandardCharsets.UTF_8);
        PlayMode mode = new PlayMode();
        assertTrue(mode.start(scene));
        scene.getComponent(scene.getEntity(1), Transform.class).setPosition(new Vec3(9, 9, 9));
        scene.copyFrom(mode.stop());
        // Play never wrote the file: the disk copy is untouched.
        assertEquals(fileBefore, Files.readString(file, StandardCharsets.UTF_8));
    }

    @Test
    void gameCameraUsesTheMainCamera() {
        Scene scene = sceneWithCubeAndLight();
        Entity cameraEntity = scene.createEntity("Camera");
        scene.addComponent(cameraEntity,
                new Transform(new Vec3(0, 2, 10), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(cameraEntity, new Camera());
        updateTransforms(scene);
        CameraSystem.ResolvedCamera resolved = PlayMode.gameCamera(scene, 16f / 9f);
        Mat4 expectedView = Mat4.lookAt(new Vec3(0, 2, 10), new Vec3(0, 2, 9), Camera.DEFAULT_UP);
        assertEquals(expectedView, resolved.view());
    }

    @Test
    void gameCameraUsesPlayerStartWhenThereIsNoCamera() {
        Scene scene = sceneWithCubeAndLight();
        Entity start = scene.createEntity("PlayerStart");
        scene.addComponent(start,
                new Transform(new Vec3(3, 1, 4), Vec3.ZERO, Vec3.ONE));
        updateTransforms(scene);
        CameraSystem.ResolvedCamera resolved = PlayMode.gameCamera(scene, 16f / 9f);
        Mat4 expectedView = Mat4.lookAt(new Vec3(3, 1, 4), new Vec3(3, 1, 3), Camera.DEFAULT_UP);
        assertEquals(expectedView, resolved.view());
    }

    @Test
    void gameCameraIgnoresPlayerStartWhenACameraExists() {
        Scene scene = sceneWithCubeAndLight();
        Entity start = scene.createEntity("PlayerStart");
        scene.addComponent(start,
                new Transform(new Vec3(3, 1, 4), Vec3.ZERO, Vec3.ONE));
        Entity cameraEntity = scene.createEntity("Camera");
        scene.addComponent(cameraEntity,
                new Transform(new Vec3(0, 2, 10), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(cameraEntity, new Camera());
        updateTransforms(scene);
        CameraSystem.ResolvedCamera resolved = PlayMode.gameCamera(scene, 16f / 9f);
        Mat4 expectedView = Mat4.lookAt(new Vec3(0, 2, 10), new Vec3(0, 2, 9), Camera.DEFAULT_UP);
        assertEquals(expectedView, resolved.view());
    }

    @Test
    void gameCameraFallsBackToDefaultWithNeither() {
        Scene scene = sceneWithCubeAndLight();
        updateTransforms(scene);
        CameraSystem.ResolvedCamera resolved = PlayMode.gameCamera(scene, 16f / 9f);
        Mat4 expectedView = Mat4.lookAt(Camera.DEFAULT_POSITION, Camera.DEFAULT_TARGET,
                Camera.DEFAULT_UP);
        assertEquals(expectedView, resolved.view());
    }
}
