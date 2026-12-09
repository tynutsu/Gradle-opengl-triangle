package input;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import scene.CameraPose;
import scene.Vec3;

import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_A;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_D;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_E;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_Q;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_S;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_W;

/**
 * Unit layer: the free camera (Chapter 15 §15.5) — WASD + QE
 * fly, mouse-look with the ±89° pitch clamp, wheel speed.
 * Pure logic over a fake input source; no GL context.
 */
@Tag("unit")
class FreeCameraControllerTest {

    private static final float EPSILON = 1e-3f;
    private static final float DT = 1 / 60f;

    private static InputManager manager(FakeInputSource source, Path calibrationFile) {
        return new InputManager(source, ActionMap.load(Paths.get("config", "default-bindings.json")),
                new InputSettings(), new CalibrationStore(calibrationFile),
                KeyNameProviders.qwerty());
    }

    private static void fly(InputManager input, FreeCameraController camera, float seconds) {
        int frames = Math.max(1, Math.round(seconds / DT));
        for (int i = 0; i < frames; i++) {
            input.update(DT);
            camera.updateLook(input, DT);
            camera.updateMovement(input, DT, null);
        }
    }

    @Test
    void spawnsAtAGivenPose() {
        FreeCameraController camera = new FreeCameraController();
        camera.spawnFrom(new CameraPose(new Vec3(1, 2, 3), new Vec3(0, 0, -1), new Vec3(0, 1, 0)));
        assertTrue(camera.position().epsilonEquals(new Vec3(1, 2, 3), EPSILON));
        assertEquals(0, camera.yawRadians(), EPSILON);
        assertEquals(0, camera.pitchRadians(), EPSILON);
    }

    @Test
    void wasdFliesAtThreeMetresPerSecond(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        FreeCameraController camera = new FreeCameraController();
        camera.spawnFrom(new CameraPose(new Vec3(0, 2, 0), new Vec3(0, 0, -1), new Vec3(0, 1, 0)));

        source.pressKey(GLFW_KEY_W);
        fly(input, camera, 1.0f);
        assertTrue(camera.position().epsilonEquals(new Vec3(0, 2, -3), 0.01f));
        source.releaseKey(GLFW_KEY_W);
        source.pressKey(GLFW_KEY_S);
        fly(input, camera, 1.0f);
        assertTrue(camera.position().epsilonEquals(new Vec3(0, 2, 0), 0.01f));
        source.releaseKey(GLFW_KEY_S);
        source.pressKey(GLFW_KEY_D);
        fly(input, camera, 1.0f);
        assertTrue(camera.position().epsilonEquals(new Vec3(3, 2, 0), 0.01f));
        source.releaseKey(GLFW_KEY_D);
        source.pressKey(GLFW_KEY_A);
        fly(input, camera, 1.0f);
        assertTrue(camera.position().epsilonEquals(new Vec3(0, 2, 0), 0.01f));
    }

    @Test
    void qAndEFlyDownAndUp(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        FreeCameraController camera = new FreeCameraController();
        camera.spawnFrom(new CameraPose(new Vec3(0, 2, 0), new Vec3(0, 0, -1), new Vec3(0, 1, 0)));

        source.pressKey(GLFW_KEY_Q);
        fly(input, camera, 1.0f);
        assertTrue(camera.position().epsilonEquals(new Vec3(0, -1, 0), 0.01f));
        source.releaseKey(GLFW_KEY_Q);
        source.pressKey(GLFW_KEY_E);
        fly(input, camera, 2.0f);
        assertTrue(camera.position().epsilonEquals(new Vec3(0, 5, 0), 0.01f));
    }

    @Test
    void lookClampsPitchToPlusMinus89Degrees(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        FreeCameraController camera = new FreeCameraController();

        source.setMouseDelta(0, -100000);
        fly(input, camera, DT);
        assertEquals((float) Math.toRadians(89), camera.pitchRadians(), 1e-3f);
        source.setMouseDelta(0, 100000);
        fly(input, camera, DT);
        assertEquals((float) Math.toRadians(-89), camera.pitchRadians(), 1e-3f);
    }

    @Test
    void wheelChangesFlySpeed(@TempDir Path temp) {
        FakeInputSource source = new FakeInputSource();
        InputManager input = manager(source, temp.resolve("calibration.json"));
        FreeCameraController camera = new FreeCameraController();
        camera.spawnFrom(new CameraPose(new Vec3(0, 2, 0), new Vec3(0, 0, -1), new Vec3(0, 1, 0)));

        source.setScrollDelta(1);
        input.update(DT);
        camera.updateMovement(input, DT, null);
        assertEquals(1.25f, camera.speed(), EPSILON);
        source.pressKey(GLFW_KEY_W);
        fly(input, camera, 1.0f);
        // One second at 3 m/s × 1.25.
        assertTrue(camera.position().epsilonEquals(new Vec3(0, 2, -3.75f), 0.05f));
    }
}
