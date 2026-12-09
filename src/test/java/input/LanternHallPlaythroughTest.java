package input;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import scene.CameraMode;
import scene.Scene;
import scene.SceneSerializer;
import scene.TransformSystem;
import scene.Vec3;
import ui.GameSession;

import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_W;

/**
 * Integration layer: the scripted first-person playthrough of
 * <i>Lantern Hall</i> (Chapter 15 §15.8, Issue 18 acceptance).
 * The level is {@code assets/scenes/lantern-hall-audio.scene.json} —
 * the hall as it exists today: a floor, three lanterns, a door
 * (the exit) and the shadow, with no lantern/door gameplay yet
 * (ADR 0016) — so "completes" here means the scripted player
 * walks the hall, collects the three lanterns by proximity,
 * reaches the door and the session completes, with mode
 * switches on the way that never lose the player. The full
 * win-condition playthrough (lighting lanterns, the door
 * opening, the shadow patrol) belongs to the Chapter 19
 * gameplay issue, not to the camera issue (ADR 0017).
 *
 * <p>Scripted input only (Chapter 06's fake input): the test
 * steers with the mouse delta and walks with W, exactly as a
 * player would — no teleporting the controller to waypoints.
 */
@Tag("integration")
class LanternHallPlaythroughTest {

    private static final float DT = 1 / 60f;
    /** Arriving within this distance (metres, on the floor) counts as reaching a waypoint. */
    private static final float ARRIVAL_RADIUS = 0.6f;
    /** Frames allowed per waypoint leg (30 s at 60 fps) before the playthrough fails. */
    private static final int LEG_TIMEOUT_FRAMES = 1800;

    private static InputManager manager(FakeInputSource source, Path calibrationFile) {
        return new InputManager(source, ActionMap.load(Paths.get("config", "default-bindings.json")),
                new InputSettings(), new CalibrationStore(calibrationFile),
                KeyNameProviders.qwerty());
    }

    /** The yaw that faces {@code target} from {@code from} (the controller's yaw convention). */
    private static float yawToward(Vec3 from, Vec3 target) {
        return (float) Math.atan2(-(target.x() - from.x()), -(target.z() - from.z()));
    }

    private static float wrapAngle(float angle) {
        return (float) Math.atan2(Math.sin(angle), Math.cos(angle));
    }

    private static float distanceOnFloor(Vec3 a, Vec3 b) {
        float dx = a.x() - b.x();
        float dz = a.z() - b.z();
        return (float) Math.sqrt(dx * dx + dz * dz);
    }

    @Test
    void lanternHallCompletesInFirstPerson(@TempDir Path temp) throws Exception {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        Scene scene = new SceneSerializer().load(Paths.get("assets", "scenes", "lantern-hall-audio.scene.json"));
        new TransformSystem().update(scene, 0);

        CameraDirector director = new CameraDirector(new PlayerController());
        assertTrue(director.attach(scene));
        assertEquals(CameraMode.FIRST_PERSON, director.mode());

        GameSession session = new GameSession();
        session.startLevel(3);

        // The lanterns and the door, as placed in the scene file.
        Vec3[] lanterns = {
                new Vec3(-3, 1.2f, -2),
                new Vec3(0, 1.2f, -4),
                new Vec3(3, 1.2f, -2),
        };
        Vec3 door = new Vec3(0, 1.5f, -6);

        source.pressKey(GLFW_KEY_W);
        for (int i = 0; i < lanterns.length; i++) {
            walkTo(source, input, director, lanterns[i], "Lantern " + (i + 1));
            session.collectLantern();
            assertEquals(i + 1, session.lanternsCollected());
            if (i == 1) {
                // Mid-playthrough mode switches: third-person,
                // free, and back — the player must come out
                // exactly where they went in.
                switchModesWithoutLosingThePlayer(source, input, director);
            }
        }
        walkTo(source, input, director, door, "Door (exit)");
        source.releaseKey(GLFW_KEY_W);

        assertEquals(3, session.lanternsCollected());
        session.completeLevel();
        assertTrue(session.levelComplete());
        assertEquals(CameraMode.FIRST_PERSON, director.mode());
    }

    @Test
    void lanternHallCompletesInIsometric(@TempDir Path temp) throws Exception {
        // Issue 19 acceptance: the same hall, the same lanterns,
        // the same scripts and assets — played in isometric
        // (and top-down on the way), with the same win rule
        // (ADR 0017: scripted traversal + proximity collection,
        // the real win condition is Chapter 19's).
        //
        // In isometric WASD pans the camera (Chapter 15 §15.4),
        // so the player walks by click-to-move — deferred
        // pending Issue 44 (ADR 0018). The scripted player
        // therefore drives the PlayerController's public API
        // directly (the same API click-to-move will drive),
        // while the director runs the camera every frame: the
        // test proves the level completes in isometric with the
        // camera following, not that WASD walks the player.
        FakeInputSource playerSource = new FakeInputSource();
        InputManager playerInput = manager(playerSource, temp.resolve("calibration-player.json"));
        FakeInputSource directorSource = new FakeInputSource();
        InputManager directorInput = manager(directorSource, temp.resolve("calibration-director.json"));
        Scene scene = new SceneSerializer().load(Paths.get("assets", "scenes", "lantern-hall-audio.scene.json"));
        new TransformSystem().update(scene, 0);

        CameraDirector director = new CameraDirector(new PlayerController());
        assertTrue(director.attach(scene));
        assertEquals(CameraMode.FIRST_PERSON, director.mode());

        GameSession session = new GameSession();
        session.startLevel(3);

        Vec3[] lanterns = {
                new Vec3(-3, 1.2f, -2),
                new Vec3(0, 1.2f, -4),
                new Vec3(3, 1.2f, -2),
        };
        Vec3 door = new Vec3(0, 1.5f, -6);

        switchModeWithoutLosingThePlayer(directorInput, director, CameraMode.ISOMETRIC);
        playerSource.pressKey(GLFW_KEY_W);
        walkToIso(playerSource, playerInput, directorInput, director, scene, lanterns[0], "Lantern 1");
        session.collectLantern();
        assertEquals(1, session.lanternsCollected());

        switchModeWithoutLosingThePlayer(directorInput, director, CameraMode.TOP_DOWN);
        walkToIso(playerSource, playerInput, directorInput, director, scene, lanterns[1], "Lantern 2");
        session.collectLantern();
        assertEquals(2, session.lanternsCollected());

        switchModeWithoutLosingThePlayer(directorInput, director, CameraMode.ISOMETRIC);
        walkToIso(playerSource, playerInput, directorInput, director, scene, lanterns[2], "Lantern 3");
        session.collectLantern();
        assertEquals(3, session.lanternsCollected());

        switchModeWithoutLosingThePlayer(directorInput, director, CameraMode.FIRST_PERSON);
        walkToIso(playerSource, playerInput, directorInput, director, scene, door, "Door (exit)");
        playerSource.releaseKey(GLFW_KEY_W);

        session.completeLevel();
        assertTrue(session.levelComplete());
        assertEquals(CameraMode.FIRST_PERSON, director.mode());
    }

    @Test
    void lanternHallSwitchesThroughAllFiveModes(@TempDir Path temp) throws Exception {
        // Chapter 15 §15.9 integration: load Lantern Hall,
        // switch through all five modes, assert no crash and
        // the resolved camera is always valid.
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        Scene scene = new SceneSerializer().load(Paths.get("assets", "scenes", "lantern-hall-audio.scene.json"));
        new TransformSystem().update(scene, 0);

        CameraDirector director = new CameraDirector(new PlayerController());
        assertTrue(director.attach(scene));
        Vec3 player = director.playerController().position();

        for (CameraMode mode : CameraMode.values()) {
            director.transitionTo(mode);
            step(input, director, 1.0f);
            assertEquals(mode, director.mode());
            assertTrue(director.playerController().position().epsilonEquals(player, 1e-3f),
                    "switch to " + mode + " lost the player");
            var resolved = director.resolvedCamera(16.0f / 9.0f);
            assertTrue(resolved.camera() != null);
            assertTrue(resolved.view() != null);
            assertTrue(resolved.projection() != null);
            // A valid projection matrix: every element finite
            // and the vertical scale non-zero (1 / half-height
            // orthographic, 1 / tan(fov / 2) perspective).
            float[] projection = resolved.projection().toArray();
            for (float element : projection) {
                assertTrue(Float.isFinite(element), "projection not finite in " + mode);
            }
            assertTrue(projection[5] > 0, "projection vertical scale in " + mode);
        }
    }

    /**
     * Walks in an orthographic mode (isometric / top-down):
     * the director runs the camera from its own input, and the
     * scripted player steers with the controller's public API
     * (see the isometric playthrough note above). The walk
     * pauses while a transition is blending — the player
     * cannot move mid-blend (Chapter 15 §15.4a).
     */
    private static void walkToIso(FakeInputSource playerSource, InputManager playerInput,
                                  InputManager directorInput, CameraDirector director, Scene scene,
                                  Vec3 target, String name) {
        PlayerController player = director.playerController();
        for (int frame = 0; frame < LEG_TIMEOUT_FRAMES; frame++) {
            Vec3 position = player.position();
            if (distanceOnFloor(position, target) <= ARRIVAL_RADIUS) {
                return;
            }
            float yawError = wrapAngle(yawToward(position, target) - player.yawRadians());
            float turn = Math.max(-0.15f, Math.min(0.15f, yawError));
            playerInput.update(DT);
            directorInput.update(DT);
            director.update(directorInput, DT);
            player.updateLook(new Vec2(-turn, 0));
            player.updateMovement(playerInput, DT, scene);
            director.resolvedCamera(16.0f / 9.0f);
        }
        fail("Playthrough did not reach " + name + " at " + target
                + " from " + player.position() + " within 30 s");
    }

    /** Switches mode and steps until the blend finishes, asserting the player never moves. */
    private static void switchModeWithoutLosingThePlayer(InputManager input, CameraDirector director,
                                                         CameraMode mode) {
        Vec3 before = director.playerController().position();
        director.transitionTo(mode);
        step(input, director, 1.0f);
        assertEquals(mode, director.mode());
        assertTrue(director.playerController().position().epsilonEquals(before, 1e-3f),
                "switch to " + mode + " lost the player");
    }

    /** Walks (W held, steered by mouse look) until the player is within arrival radius of the target. */
    private static void walkTo(FakeInputSource source, InputManager input,
                               CameraDirector director, Vec3 target, String name) {
        PlayerController player = director.playerController();
        for (int frame = 0; frame < LEG_TIMEOUT_FRAMES; frame++) {
            Vec3 position = player.position();
            if (distanceOnFloor(position, target) <= ARRIVAL_RADIUS) {
                return;
            }
            float yawError = wrapAngle(yawToward(position, target) - player.yawRadians());
            float turn = Math.max(-0.15f, Math.min(0.15f, yawError));
            // Mouse right turns right (yaw decreases), so the
            // delta is the negative of the wanted yaw change.
            source.setMouseDelta(-turn / InputManager.MOUSE_LOOK_RADIANS_PER_PIXEL, 0);
            input.update(DT);
            director.update(input, DT);
            director.resolvedCamera(16.0f / 9.0f);
        }
        fail("Playthrough did not reach " + name + " at " + target
                + " from " + player.position() + " within 30 s");
    }

    /** Switches through third-person and free and back, asserting the player is never lost. */
    private static void switchModesWithoutLosingThePlayer(FakeInputSource source,
                                                          InputManager input, CameraDirector director) {
        PlayerController player = director.playerController();
        source.releaseKey(GLFW_KEY_W);
        Vec3 before = player.position();

        director.transitionTo(CameraMode.THIRD_PERSON);
        step(input, director, 1.0f);
        assertEquals(CameraMode.THIRD_PERSON, director.mode());
        assertTrue(player.position().epsilonEquals(before, 1e-3f));

        director.transitionTo(CameraMode.FREE);
        step(input, director, 1.0f);
        assertEquals(CameraMode.FREE, director.mode());
        assertTrue(player.position().epsilonEquals(before, 1e-3f));

        director.transitionTo(CameraMode.FIRST_PERSON);
        step(input, director, 1.0f);
        assertEquals(CameraMode.FIRST_PERSON, director.mode());
        assertTrue(player.position().epsilonEquals(before, 1e-3f));

        source.pressKey(GLFW_KEY_W);
    }

    private static void step(InputManager input, CameraDirector director, float seconds) {
        int frames = Math.max(1, Math.round(seconds / DT));
        for (int i = 0; i < frames; i++) {
            input.update(DT);
            director.update(input, DT);
            director.resolvedCamera(16.0f / 9.0f);
        }
    }
}
