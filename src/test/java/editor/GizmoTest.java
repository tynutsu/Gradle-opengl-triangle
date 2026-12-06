package editor;

import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import scene.Entity;
import scene.Transform;
import scene.Vec3;
import ui.minimal.UiRect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: gizmo math (Chapter 04 §4.3) — pure rays and
 * transforms, no GL. Fails if the axis colours, the hover test,
 * the projection, the snap rounding or a drag's deltas are wrong.
 */
@Tag("unit")
public class GizmoTest {

    private static final UiRect VIEWPORT = new UiRect(0, 0, 800, 600);

    private static EditorCamera camera() {
        return new EditorCamera();
    }

    private static EditorPicker.Ray rayAt(float x, float y, EditorCamera camera) {
        return EditorPicker.rayFromMouse(x, y, VIEWPORT, camera);
    }

    @Test
    void axisColoursAreRedGreenBlue() {
        assertEquals(0xFFE5484D, Gizmo.axisColour(Gizmo.Axis.X));
        assertEquals(0xFF4CAF50, Gizmo.axisColour(Gizmo.Axis.Y));
        assertEquals(0xFF2196F3, Gizmo.axisColour(Gizmo.Axis.Z));
    }

    @Test
    void snapRoundsToTheNearestStep() {
        assertEquals(1.5f, Gizmo.snap(1.26f, 0.5f), 0.001f);
        assertEquals(0.0f, Gizmo.snap(0.24f, 0.5f), 0.001f);
        assertEquals(15.0f, Gizmo.snap(13.0f, 15.0f), 0.001f);
        assertEquals(30.0f, Gizmo.snap(22.6f, 15.0f), 0.001f);
        assertEquals(1.26f, Gizmo.snap(1.26f, 0), 0.001f);
    }

    @Test
    void originProjectsToTheCentreOfTheViewport() {
        EditorCamera camera = camera();
        float[] screen = Gizmo.project(Vec3.ZERO, camera, VIEWPORT);
        assertNotNull(screen);
        assertEquals(400, screen[0], 1.0f);
        assertEquals(300, screen[1], 1.0f);
    }

    @Test
    void aPointBehindTheCameraProjectsToNull() {
        EditorCamera camera = camera();
        // The camera sits at (0, 1.6, 5) looking at the origin:
        // z = 10 is behind it.
        assertNull(Gizmo.project(new Vec3(0, 1.6f, 10), camera, VIEWPORT));
    }

    @Test
    void rayThroughTheOriginHoversTheCentre() {
        EditorCamera camera = camera();
        assertEquals(Gizmo.Axis.CENTRE,
                Gizmo.hoveredAxis(rayAt(400, 300, camera), Vec3.ZERO, camera));
    }

    @Test
    void rayThroughTheXAxisHoversX() {
        EditorCamera camera = camera();
        float length = Gizmo.axisLength(camera);
        float[] mid = Gizmo.project(new Vec3(length / 2, 0, 0), camera, VIEWPORT);
        assertNotNull(mid);
        assertEquals(Gizmo.Axis.X,
                Gizmo.hoveredAxis(rayAt(mid[0], mid[1], camera), Vec3.ZERO, camera));
    }

    @Test
    void rayFarFromEveryAxisHoversNone() {
        EditorCamera camera = camera();
        assertEquals(Gizmo.Axis.NONE,
                Gizmo.hoveredAxis(rayAt(700, 100, camera), Vec3.ZERO, camera));
    }

    @Test
    void translateDragOnXMovesOnlyAlongX() {
        EditorCamera camera = camera();
        Entity entity = new Entity(1);
        Map<Entity, Transform> start = Map.of(entity,
                new Transform(Vec3.ZERO, Vec3.ZERO, Vec3.ONE));
        float length = Gizmo.axisLength(camera);
        float[] mid = Gizmo.project(new Vec3(length / 2, 0, 0), camera, VIEWPORT);
        assertNotNull(mid);
        Gizmo.Drag drag = Gizmo.begin(Gizmo.Mode.TRANSLATE, Gizmo.Axis.X,
                rayAt(mid[0], mid[1], camera), Vec3.ZERO, camera, start);
        // Drag the mouse 100px to the right.
        Map<Entity, Transform> updated = drag.update(rayAt(mid[0] + 100, mid[1], camera),
                false, Gizmo.DEFAULT_SNAP_METRES);
        Vec3 position = updated.get(entity).position();
        assertTrue(position.x() > 0.1f, "Expected a move along +X, got " + position);
        assertEquals(0, position.y(), 0.001f);
        assertEquals(0, position.z(), 0.001f);
    }

    @Test
    void translateDragWithSnapLandsOnTheGrid() {
        EditorCamera camera = camera();
        Entity entity = new Entity(1);
        Map<Entity, Transform> start = Map.of(entity,
                new Transform(Vec3.ZERO, Vec3.ZERO, Vec3.ONE));
        float length = Gizmo.axisLength(camera);
        float[] mid = Gizmo.project(new Vec3(length / 2, 0, 0), camera, VIEWPORT);
        assertNotNull(mid);
        Gizmo.Drag drag = Gizmo.begin(Gizmo.Mode.TRANSLATE, Gizmo.Axis.X,
                rayAt(mid[0], mid[1], camera), Vec3.ZERO, camera, start);
        Map<Entity, Transform> updated = drag.update(rayAt(mid[0] + 100, mid[1], camera),
                true, 0.5f);
        float x = updated.get(entity).position().x();
        assertEquals(Math.round(x / 0.5f) * 0.5f, x, 0.001f);
    }

    @Test
    void translateDragOnTheCentreMovesInTheCameraPlane() {
        EditorCamera camera = camera();
        Entity entity = new Entity(1);
        Map<Entity, Transform> start = Map.of(entity,
                new Transform(Vec3.ZERO, Vec3.ZERO, Vec3.ONE));
        Gizmo.Drag drag = Gizmo.begin(Gizmo.Mode.TRANSLATE, Gizmo.Axis.CENTRE,
                rayAt(400, 300, camera), Vec3.ZERO, camera, start);
        Map<Entity, Transform> updated = drag.update(rayAt(450, 280, camera),
                false, Gizmo.DEFAULT_SNAP_METRES);
        Vec3 position = updated.get(entity).position();
        // The move stays in the camera plane: no component along
        // the camera's forward direction.
        assertEquals(0, position.dot(camera.forward()), 0.01f);
        assertTrue(position.x() != 0 || position.y() != 0, "Expected a move, got " + position);
    }

    @Test
    void rotateDragAroundYChangesOnlyYaw() {
        EditorCamera camera = camera();
        Entity entity = new Entity(1);
        Map<Entity, Transform> start = Map.of(entity,
                new Transform(Vec3.ZERO, Vec3.ZERO, Vec3.ONE));
        // Start the drag on the Y ring: a ray through a point on
        // the ring (in the XZ plane, at the axis length).
        float length = Gizmo.axisLength(camera);
        float[] ringPoint = Gizmo.project(new Vec3(length, 0, 0), camera, VIEWPORT);
        assertNotNull(ringPoint);
        Gizmo.Drag drag = Gizmo.begin(Gizmo.Mode.ROTATE, Gizmo.Axis.Y,
                rayAt(ringPoint[0], ringPoint[1], camera), Vec3.ZERO, camera, start);
        Map<Entity, Transform> updated = drag.update(rayAt(ringPoint[0], ringPoint[1] - 80, camera),
                false, Gizmo.DEFAULT_SNAP_METRES);
        Vec3 rotation = updated.get(entity).rotationEulerDegrees();
        assertEquals(0, rotation.x(), 0.5f);
        assertTrue(Math.abs(rotation.y()) > 1, "Expected a yaw change, got " + rotation);
        assertEquals(0, rotation.z(), 0.5f);
    }

    @Test
    void scaleDragOnXScalesOnlyX() {
        EditorCamera camera = camera();
        Entity entity = new Entity(1);
        Map<Entity, Transform> start = Map.of(entity,
                new Transform(Vec3.ZERO, Vec3.ZERO, Vec3.ONE));
        float length = Gizmo.axisLength(camera);
        float[] mid = Gizmo.project(new Vec3(length / 2, 0, 0), camera, VIEWPORT);
        assertNotNull(mid);
        Gizmo.Drag drag = Gizmo.begin(Gizmo.Mode.SCALE, Gizmo.Axis.X,
                rayAt(mid[0], mid[1], camera), Vec3.ZERO, camera, start);
        Map<Entity, Transform> updated = drag.update(rayAt(mid[0] + 100, mid[1], camera),
                false, Gizmo.DEFAULT_SNAP_METRES);
        Vec3 scale = updated.get(entity).scale();
        assertTrue(scale.x() > 1, "Expected X to grow, got " + scale);
        assertEquals(1, scale.y(), 0.001f);
        assertEquals(1, scale.z(), 0.001f);
    }

    @Test
    void aDragNeverDriftsAcrossUpdates() {
        EditorCamera camera = camera();
        Entity entity = new Entity(1);
        Map<Entity, Transform> start = Map.of(entity,
                new Transform(Vec3.ZERO, Vec3.ZERO, Vec3.ONE));
        float length = Gizmo.axisLength(camera);
        float[] mid = Gizmo.project(new Vec3(length / 2, 0, 0), camera, VIEWPORT);
        assertNotNull(mid);
        Gizmo.Drag drag = Gizmo.begin(Gizmo.Mode.TRANSLATE, Gizmo.Axis.X,
                rayAt(mid[0], mid[1], camera), Vec3.ZERO, camera, start);
        EditorPicker.Ray moved = rayAt(mid[0] + 60, mid[1], camera);
        Map<Entity, Transform> first = drag.update(moved, false, Gizmo.DEFAULT_SNAP_METRES);
        Map<Entity, Transform> second = drag.update(moved, false, Gizmo.DEFAULT_SNAP_METRES);
        assertEquals(first.get(entity).position(), second.get(entity).position());
    }

    @Test
    void aDragWithARayMissingThePlaneKeepsTheStartTransforms() {
        EditorCamera camera = camera();
        Entity entity = new Entity(1);
        Map<Entity, Transform> start = Map.of(entity,
                new Transform(new Vec3(1, 2, 3), Vec3.ZERO, Vec3.ONE));
        Gizmo.Drag drag = Gizmo.begin(Gizmo.Mode.TRANSLATE, Gizmo.Axis.X,
                rayAt(400, 300, camera), Vec3.ZERO, camera, start);
        // A ray parallel to the drag plane (along +X, from a
        // point off the plane) never meets it.
        EditorPicker.Ray parallel = new EditorPicker.Ray(new Vec3(0, 5, 0), new Vec3(1, 0, 0));
        Map<Entity, Transform> updated = drag.update(parallel, false, Gizmo.DEFAULT_SNAP_METRES);
        assertEquals(new Vec3(1, 2, 3), updated.get(entity).position());
    }
}
