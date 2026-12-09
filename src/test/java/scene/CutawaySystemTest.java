package scene;

import input.IsometricCameraController;
import input.PlayerController;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the cutaway tools (Chapter 15 §15.6) — a roof
 * between the camera and the focus fades out, a roof
 * elsewhere does not, a wall occluding the player fades to
 * 30% with a 0.5 m hysteresis, and X-ray hides every roof
 * at once. Pure logic over a synthetic scene; no GL context.
 */
@Tag("unit")
class CutawaySystemTest {

    private static final float EPSILON = 1e-3f;
    /** The fade is 0.3 s: four 0.1 s steps finish any fade. */
    private static final float DT = 0.1f;

    /** A room for the cutaway: a roof over the focus, a roof far away, a wall by the player, a box behind. */
    private static Scene room() {
        Scene scene = new Scene("Cutaway Room");
        Entity roof = scene.createEntity("Roof");
        scene.addComponent(roof, new Transform(new Vec3(0, 3, 0), Vec3.ZERO, new Vec3(12, 0.2f, 12)));
        scene.addComponent(roof, new MeshRenderer("primitive:cube"));
        scene.addComponent(roof, new Tags(Tags.ROOF));
        Entity roofFar = scene.createEntity("RoofFar");
        scene.addComponent(roofFar, new Transform(new Vec3(20, 3, 0), Vec3.ZERO, new Vec3(4, 0.2f, 4)));
        scene.addComponent(roofFar, new MeshRenderer("primitive:cube"));
        scene.addComponent(roofFar, new Tags(Tags.ROOF));
        Entity wall = scene.createEntity("Wall");
        scene.addComponent(wall, new Transform(new Vec3(1.5f, 2, 0), Vec3.ZERO, new Vec3(0.2f, 4, 4)));
        scene.addComponent(wall, new MeshRenderer("primitive:cube"));
        Entity box = scene.createEntity("Box");
        scene.addComponent(box, new Transform(new Vec3(-3, 0.5f, 0), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(box, new MeshRenderer("primitive:cube"));
        new TransformSystem().update(scene, 0);
        return scene;
    }

    /** The isometric camera over the focus, and the player's eye — the cutaway's two ray endpoints. */
    private record View(Vec3 camera, Vec3 focus, Vec3 eye) {
    }

    private static View view() {
        PlayerController player = new PlayerController();
        player.spawn(new Vec3(0, PlayerController.EYE_HEIGHT, 0), new Vec3(0, 0, -1));
        IsometricCameraController controller = new IsometricCameraController(player);
        controller.snapToPlayer();
        return new View(controller.pose().position(), controller.focus(), player.position());
    }

    private static void update(CutawaySystem cutaway, Scene scene, View view, boolean active, int frames) {
        for (int i = 0; i < frames; i++) {
            cutaway.update(scene, view.camera(), view.focus(), view.eye(), active, DT);
        }
    }

    private static Entity named(Scene scene, String name) {
        for (Entity entity : scene.entities()) {
            if (name.equals(scene.nameOf(entity))) {
                return entity;
            }
        }
        throw new IllegalArgumentException("No entity named " + name);
    }

    @Test
    void roofBetweenCameraAndFocusFadesOut() {
        Scene scene = room();
        View view = view();
        CutawaySystem cutaway = new CutawaySystem();

        update(cutaway, scene, view, true, 1);
        // Mid-fade: the roof is on its way out, not popped.
        float mid = cutaway.opacityFor(named(scene, "Roof"));
        assertTrue(mid > 0 && mid < 1, "roof mid-fade: " + mid);
        update(cutaway, scene, view, true, 3);
        assertEquals(0.0f, cutaway.opacityFor(named(scene, "Roof")), EPSILON);
    }

    @Test
    void roofElsewhereIsNotFaded() {
        Scene scene = room();
        View view = view();
        CutawaySystem cutaway = new CutawaySystem();

        update(cutaway, scene, view, true, 4);
        assertEquals(1.0f, cutaway.opacityFor(named(scene, "RoofFar")), EPSILON);
        assertEquals(1.0f, cutaway.opacityFor(named(scene, "Box")), EPSILON);
    }

    @Test
    void wallOccludingThePlayerFadesToThirtyPercent() {
        Scene scene = room();
        View view = view();
        CutawaySystem cutaway = new CutawaySystem();

        update(cutaway, scene, view, true, 4);
        assertEquals(0.3f, cutaway.opacityFor(named(scene, "Wall")), EPSILON);
    }

    @Test
    void inactiveCutawayFadesEverythingBack() {
        Scene scene = room();
        View view = view();
        CutawaySystem cutaway = new CutawaySystem();

        update(cutaway, scene, view, true, 4);
        assertEquals(0.0f, cutaway.opacityFor(named(scene, "Roof")), EPSILON);
        update(cutaway, scene, view, false, 4);
        assertEquals(1.0f, cutaway.opacityFor(named(scene, "Roof")), EPSILON);
        assertEquals(1.0f, cutaway.opacityFor(named(scene, "Wall")), EPSILON);
    }

    @Test
    void xrayHidesEveryRoofAtOnce() {
        Scene scene = room();
        View view = view();
        CutawaySystem cutaway = new CutawaySystem();
        cutaway.setXray(true);

        update(cutaway, scene, view, true, 4);
        assertEquals(0.0f, cutaway.opacityFor(named(scene, "Roof")), EPSILON);
        assertEquals(0.0f, cutaway.opacityFor(named(scene, "RoofFar")), EPSILON);
        // The wall still fades by the raycast, not by the toggle.
        assertEquals(0.3f, cutaway.opacityFor(named(scene, "Wall")), EPSILON);
        assertEquals(1.0f, cutaway.opacityFor(named(scene, "Box")), EPSILON);
    }

    @Test
    void xrayOffWhenInactiveFadesEverythingBack() {
        Scene scene = room();
        View view = view();
        CutawaySystem cutaway = new CutawaySystem();
        cutaway.setXray(true);

        update(cutaway, scene, view, true, 4);
        assertEquals(0.0f, cutaway.opacityFor(named(scene, "RoofFar")), EPSILON);
        update(cutaway, scene, view, false, 4);
        assertEquals(1.0f, cutaway.opacityFor(named(scene, "RoofFar")), EPSILON);
    }

    @Test
    void wallFadeHasHalfMetreHysteresis() {
        Scene scene = room();
        View view = view();
        CutawaySystem cutaway = new CutawaySystem();
        Entity wall = named(scene, "Wall");

        update(cutaway, scene, view, true, 4);
        assertEquals(0.3f, cutaway.opacityFor(wall), EPSILON);

        // The wall slides 2.5 m sideways: the ray misses the
        // plain box now, but still hits the box grown by the
        // 0.5 m hysteresis — so it stays faded.
        moveWall(scene, wall, 4.0f);
        update(cutaway, scene, view, true, 4);
        assertEquals(0.3f, cutaway.opacityFor(wall), EPSILON);

        // Another metre: the ray misses even the grown box,
        // so the wall fades back in.
        moveWall(scene, wall, 5.0f);
        update(cutaway, scene, view, true, 4);
        assertEquals(1.0f, cutaway.opacityFor(wall), EPSILON);
    }

    private static void moveWall(Scene scene, Entity wall, float z) {
        Transform transform = scene.getComponent(wall, Transform.class);
        transform.setPosition(new Vec3(1.5f, 2, z));
        transform.markDirty();
        new TransformSystem().update(scene, 0);
    }
}
