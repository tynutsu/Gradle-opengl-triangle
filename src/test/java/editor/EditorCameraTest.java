package editor;

import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import scene.Camera;
import scene.CameraSystem;
import scene.Vec3;
import ui.minimal.UiRect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the editor camera — no GL, no window. Fails if
 * orbiting, panning, zooming toward the cursor, flying, focus or
 * the sidecar round-trip moves the camera wrong.
 */
@Tag("unit")
public class EditorCameraTest {

    private static final UiRect VIEWPORT = new UiRect(0, 0, 800, 600);

    private static InputSnapshot snapshot(float x, float y, boolean middleDown,
                                          boolean rightDown, float scrollY) {
        return new InputSnapshot(x, y, false, false, false, middleDown, false,
                rightDown, false, scrollY, Set.of(), Set.of(), "", false, false, false);
    }

    @Test
    void defaultViewMatchesThePlanDefaultCamera() {
        EditorCamera camera = new EditorCamera();
        assertEquals(Camera.DEFAULT_POSITION.x(), camera.position().x(), 0.01f);
        assertEquals(Camera.DEFAULT_POSITION.y(), camera.position().y(), 0.01f);
        assertEquals(Camera.DEFAULT_POSITION.z(), camera.position().z(), 0.01f);
        assertEquals(0, camera.target().x(), 0.001f);
        assertEquals(0, camera.target().y(), 0.001f);
        assertEquals(0, camera.target().z(), 0.001f);
        assertEquals(1.0f, camera.speed(), 0.001f);
        assertFalse(camera.orthographic());
    }

    @Test
    void orbitChangesYawAndPitch() {
        EditorCamera camera = new EditorCamera();
        float yawBefore = camera.yawDegrees();
        float pitchBefore = camera.pitchDegrees();
        camera.orbit(100, -50);
        assertTrue(camera.yawDegrees() < yawBefore);
        assertTrue(camera.pitchDegrees() < pitchBefore);
        // Pitch clamps at ±89°, never past vertical.
        camera.orbit(0, 100000);
        assertEquals(89.0f, camera.pitchDegrees(), 0.001f);
        camera.orbit(0, -100000);
        assertEquals(-89.0f, camera.pitchDegrees(), 0.001f);
    }

    @Test
    void middleDragOrbitsThroughUpdate() {
        EditorCamera camera = new EditorCamera();
        float yawBefore = camera.yawDegrees();
        camera.update(snapshot(400, 300, false, false, 0), 0.016f, VIEWPORT);
        camera.update(snapshot(500, 300, true, false, 0), 0.016f, VIEWPORT);
        assertTrue(camera.yawDegrees() < yawBefore);
    }

    @Test
    void rightDragPansInsteadOfOrbiting() {
        EditorCamera camera = new EditorCamera();
        float yawBefore = camera.yawDegrees();
        Vec3 targetBefore = camera.target();
        camera.update(snapshot(400, 300, false, false, 0), 0.016f, VIEWPORT);
        camera.update(snapshot(500, 350, false, true, 0), 0.016f, VIEWPORT);
        assertEquals(yawBefore, camera.yawDegrees(), 0.001f);
        assertFalse(targetBefore.epsilonEquals(camera.target(), 0.0001f));
    }

    @Test
    void wheelZoomMovesTowardTheCursorNotTheCentre() {
        EditorCamera camera = new EditorCamera();
        // Zoom in hard with the cursor in the top-right corner.
        Vec3 targetBefore = camera.target();
        camera.zoom(10, 700, 100, VIEWPORT);
        assertTrue(camera.distance() < 5.3f);
        // The target slid toward the cursor's ray point (up and right),
        // not straight at the old centre.
        assertTrue(camera.target().x() > targetBefore.x());
        assertTrue(camera.target().y() > targetBefore.y());
    }

    @Test
    void wheelZoomOutIsBounded() {
        EditorCamera camera = new EditorCamera();
        camera.zoom(-1000, 400, 300, VIEWPORT);
        assertEquals(500.0f, camera.distance(), 0.001f);
        camera.zoom(1000, 400, 300, VIEWPORT);
        assertEquals(0.1f, camera.distance(), 0.001f);
    }

    @Test
    void flyMovesWithWasdWhileRightMouseIsHeld() {
        EditorCamera camera = new EditorCamera();
        Vec3 targetBefore = camera.target();
        InputSnapshot fly = new InputSnapshot(400, 300, false, false, false, false, false,
                true, false, 0, Set.of("W"), Set.of(), "", false, false, false);
        camera.update(fly, 1.0f, VIEWPORT);
        Vec3 moved = camera.target().subtract(targetBefore);
        assertTrue(Math.sqrt(moved.dot(moved)) > 0.5f);
        // W moves forward, roughly toward the target from the default view.
        assertTrue(moved.z() < 0);
    }

    @Test
    void speedClampsAndBracketKeysAdjustIt() {
        EditorCamera camera = new EditorCamera();
        camera.setSpeed(100);
        assertEquals(10.0f, camera.speed(), 0.001f);
        camera.setSpeed(0);
        assertEquals(0.1f, camera.speed(), 0.001f);
        camera.setSpeed(1.0f);
        InputSnapshot bracket = new InputSnapshot(400, 300, false, false, false, false, false,
                false, false, 0, Set.of(), Set.of("RIGHT_BRACKET"), "", false, false, false);
        camera.update(bracket, 0.016f, VIEWPORT);
        assertEquals(1.25f, camera.speed(), 0.001f);
    }

    @Test
    void focusFramesTheBounds() {
        EditorCamera camera = new EditorCamera();
        camera.focus(new Vec3(10, 2, 0), 2.0f);
        assertEquals(10, camera.target().x(), 0.001f);
        assertEquals(2, camera.target().y(), 0.001f);
        // distance = radius / tan(30°) * 1.2 ≈ 4.16
        assertEquals(4.16f, camera.distance(), 0.05f);
    }

    @Test
    void homeResetsTheView() {
        EditorCamera camera = new EditorCamera();
        camera.orbit(200, 100);
        camera.zoom(5, 400, 300, VIEWPORT);
        camera.setSpeed(5);
        camera.reset();
        EditorCamera fresh = new EditorCamera();
        assertEquals(fresh.yawDegrees(), camera.yawDegrees(), 0.001f);
        assertEquals(fresh.pitchDegrees(), camera.pitchDegrees(), 0.001f);
        assertEquals(fresh.distance(), camera.distance(), 0.001f);
        assertEquals(1.0f, camera.speed(), 0.001f);
    }

    @Test
    void sidecarRoundTripPreservesTheCamera() {
        EditorCamera camera = new EditorCamera();
        camera.orbit(120, -40);
        camera.zoom(3, 400, 300, VIEWPORT);
        camera.setSpeed(2.5f);
        camera.setOrthographic(true);
        ObjectMapper mapper = new ObjectMapper();
        ObjectNode editor = camera.toJson(mapper);

        EditorCamera restored = new EditorCamera();
        restored.fromJson(editor);
        assertEquals(camera.target().x(), restored.target().x(), 0.001f);
        assertEquals(camera.target().y(), restored.target().y(), 0.001f);
        assertEquals(camera.target().z(), restored.target().z(), 0.001f);
        assertEquals(camera.yawDegrees(), restored.yawDegrees(), 0.001f);
        assertEquals(camera.pitchDegrees(), restored.pitchDegrees(), 0.001f);
        assertEquals(camera.distance(), restored.distance(), 0.001f);
        assertEquals(2.5f, restored.speed(), 0.001f);
        assertTrue(restored.orthographic());
    }

    @Test
    void missingSidecarKeepsTheDefault() {
        EditorCamera camera = new EditorCamera();
        camera.fromJson(null);
        assertEquals(0, camera.target().x(), 0.001f);
        ObjectMapper mapper = new ObjectMapper();
        camera.fromJson(mapper.createObjectNode());
        assertEquals(0, camera.target().x(), 0.001f);
    }

    @Test
    void resolvedCameraLooksAtTheTarget() {
        EditorCamera camera = new EditorCamera();
        CameraSystem.ResolvedCamera resolved = camera.resolvedCamera(16.0f / 9);
        assertFalse(resolved.view() == null);
        // The view matrix maps the target to the camera's -Z axis:
        // transforming the target by the view gives z < 0, x ≈ 0.
        Vec3 inView = resolved.view().transformPoint(camera.target());
        assertEquals(0, inView.x(), 0.01f);
        assertTrue(inView.z() < 0);
    }
}
