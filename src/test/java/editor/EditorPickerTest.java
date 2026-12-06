package editor;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import scene.Entity;
import scene.MeshRenderer;
import scene.Scene;
import scene.SystemScheduler;
import scene.Transform;
import scene.TransformSystem;
import scene.Vec3;
import ui.minimal.UiRect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: viewport picking — no GL. Fails if the ray misses
 * an entity it should hit, hits one it should miss, or picks the
 * farther entity when two overlap.
 */
@Tag("unit")
public class EditorPickerTest {

    private static final UiRect VIEWPORT = new UiRect(0, 0, 800, 600);

    private static Scene sceneWithCubeAt(Vec3 position, float scale) {
        Scene scene = new Scene("Test");
        Entity cube = scene.createEntity("Cube");
        scene.addComponent(cube, new Transform(position, Vec3.ZERO, new Vec3(scale, scale, scale)));
        scene.addComponent(cube, new MeshRenderer("primitive:cube"));
        updateTransforms(scene);
        return scene;
    }

    /**
     * Transforms start with an identity world matrix until the
     * scheduler recomputes them — picking against a fresh scene
     * without this would test the identity matrix, not the
     * transform (the editor runs the scheduler before input).
     */
    private static void updateTransforms(Scene scene) {
        SystemScheduler scheduler = new SystemScheduler();
        scheduler.add(new TransformSystem(), 0);
        scheduler.update(scene, 0.016f);
    }

    @Test
    void centreRayHitsTheCube() {
        Scene scene = sceneWithCubeAt(Vec3.ZERO, 1);
        EditorCamera camera = new EditorCamera();
        EditorPicker.Ray ray = EditorPicker.rayFromMouse(400, 300, VIEWPORT, camera);
        assertEquals(scene.getEntity(1), EditorPicker.pick(scene, ray));
    }

    @Test
    void cornerRayMisses() {
        Scene scene = sceneWithCubeAt(Vec3.ZERO, 1);
        EditorCamera camera = new EditorCamera();
        EditorPicker.Ray ray = EditorPicker.rayFromMouse(10, 10, VIEWPORT, camera);
        assertNull(EditorPicker.pick(scene, ray));
    }

    @Test
    void closestOfTwoOverlappingEntitiesWins() {
        Scene scene = new Scene("Test");
        Entity near = scene.createEntity("Near");
        scene.addComponent(near, new Transform(new Vec3(0, 0, 2), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(near, new MeshRenderer("primitive:cube"));
        Entity far = scene.createEntity("Far");
        scene.addComponent(far, new Transform(new Vec3(0, 0, -2), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(far, new MeshRenderer("primitive:cube"));
        updateTransforms(scene);
        EditorCamera camera = new EditorCamera();
        EditorPicker.Ray ray = EditorPicker.rayFromMouse(400, 300, VIEWPORT, camera);
        assertEquals(near, EditorPicker.pick(scene, ray));
    }

    @Test
    void hiddenEntitiesAreNotPickable() {
        Scene scene = new Scene("Test");
        Entity hidden = scene.createEntity("Hidden");
        scene.addComponent(hidden, new Transform(Vec3.ZERO, Vec3.ZERO, Vec3.ONE));
        scene.addComponent(hidden, new MeshRenderer("primitive:cube", "material:white", false, 0));
        updateTransforms(scene);
        EditorCamera camera = new EditorCamera();
        EditorPicker.Ray ray = EditorPicker.rayFromMouse(400, 300, VIEWPORT, camera);
        assertNull(EditorPicker.pick(scene, ray));
    }

    @Test
    void entitiesWithoutAMeshAreNotPickable() {
        Scene scene = new Scene("Test");
        Entity empty = scene.createEntity("Empty");
        scene.addComponent(empty, new Transform(Vec3.ZERO, Vec3.ZERO, Vec3.ONE));
        updateTransforms(scene);
        EditorCamera camera = new EditorCamera();
        EditorPicker.Ray ray = EditorPicker.rayFromMouse(400, 300, VIEWPORT, camera);
        assertNull(EditorPicker.pick(scene, ray));
    }

    @Test
    void emptyScenePicksNothing() {
        EditorCamera camera = new EditorCamera();
        EditorPicker.Ray ray = EditorPicker.rayFromMouse(400, 300, VIEWPORT, camera);
        assertNull(EditorPicker.pick(new Scene("Empty"), ray));
    }

    @Test
    void rayThroughCentrePointsForward() {
        EditorCamera camera = new EditorCamera();
        EditorPicker.Ray ray = EditorPicker.rayFromMouse(400, 300, VIEWPORT, camera);
        Vec3 forward = camera.forward();
        assertEquals(forward.x(), ray.direction().x(), 0.001f);
        assertEquals(forward.y(), ray.direction().y(), 0.001f);
        assertEquals(forward.z(), ray.direction().z(), 0.001f);
        assertEquals(camera.position().x(), ray.origin().x(), 0.001f);
    }

    @Test
    void worldBoundsFollowTheTransform() {
        Scene scene = sceneWithCubeAt(new Vec3(5, 0, 0), 2);
        renderEngine.Mesh.Bounds bounds = EditorPicker.worldBounds(scene.getEntity(1), scene);
        // A unit cube scaled by 2, centred at (5, 0, 0).
        assertEquals(4, bounds.min().x(), 0.001f);
        assertEquals(6, bounds.max().x(), 0.001f);
        assertTrue(bounds.min().y() < 0 && bounds.max().y() > 0);
    }
}
