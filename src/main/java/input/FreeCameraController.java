package input;

import scene.CameraPose;
import scene.Scene;
import scene.Vec3;

import static org.lwjgl.glfw.GLFW.GLFW_KEY_E;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_Q;

/**
 * The free camera (Chapter 15 §15.5): the editor / spectator
 * fly camera — perspective, WASD + QE + mouse-look, no
 * collision, no target. The wheel changes the fly speed
 * (Chapter 15 §15.7), not a zoom: in free mode there is
 * nothing to zoom toward.
 *
 * <p>This is the game's spectator camera, not the editor's:
 * the editor keeps its own {@code EditorCamera} (viewport and
 * panel aware, with orbit/pan/focus and a scene sidecar), and
 * the two share only the fly semantics — fly speed, the
 * ±89° pitch clamp, the look convention. Unifying them is a
 * cleanup, not part of Issue 18 (ADR 0017).
 */
public final class FreeCameraController implements CameraController {

    private static final Vec3 UP = new Vec3(0, 1, 0);
    /** Fly speed in metres per second at speed 1× (the editor camera's speed). */
    public static final float FLY_METRES_PER_SECOND = 3.0f;
    /** Minimum and maximum fly speed multiplier (the editor camera's range). */
    public static final float MIN_SPEED = 0.1f;
    /** Maximum fly speed multiplier. */
    public static final float MAX_SPEED = 10.0f;
    /** How far the player looks up or down, in degrees. */
    public static final float MAX_PITCH_DEGREES = 89.0f;
    /** Speed change per wheel notch. */
    public static final float SPEED_PER_NOTCH = 1.25f;

    private Vec3 position = new Vec3(0, PlayerController.EYE_HEIGHT, 5);
    private float yawRadians;
    private float pitchRadians;
    private float speed = 1.0f;

    /** The camera position. */
    public Vec3 position() {
        return position;
    }

    /** The yaw in radians (0 faces −Z; turning right decreases it). */
    public float yawRadians() {
        return yawRadians;
    }

    /** The pitch in radians (positive looks up), clamped to ±89°. */
    public float pitchRadians() {
        return pitchRadians;
    }

    /** The fly speed multiplier, 0.1–10. */
    public float speed() {
        return speed;
    }

    /** Sets the fly speed multiplier, clamped to 0.1–10. */
    public void setSpeed(float speed) {
        this.speed = Math.min(MAX_SPEED, Math.max(MIN_SPEED, speed));
    }

    /** The forward direction from the current yaw and pitch. */
    public Vec3 forward() {
        float cosPitch = (float) Math.cos(pitchRadians);
        return new Vec3(
                (float) (-Math.sin(yawRadians) * cosPitch),
                (float) Math.sin(pitchRadians),
                (float) (-Math.cos(yawRadians) * cosPitch)).normalised();
    }

    /** The right direction from the current yaw (level, no pitch). */
    public Vec3 right() {
        return new Vec3((float) Math.cos(yawRadians), 0, (float) -Math.sin(yawRadians));
    }

    /**
     * Spawns at a pose — the director calls this when entering
     * free mode, so the spectator camera starts exactly where
     * the player was looking instead of jumping to a default.
     */
    public void spawnFrom(CameraPose pose) {
        position = pose.position();
        Vec3 forward = pose.forward();
        yawRadians = (float) Math.atan2(-forward.x(), -forward.z());
        pitchRadians = (float) Math.asin(Math.max(-1, Math.min(1, forward.y())));
    }

    @Override
    public void updateLook(InputManager input, float dtSeconds) {
        Vec2 look = input.lookDelta();
        yawRadians -= look.x();
        pitchRadians -= look.y();
        float maxPitch = (float) Math.toRadians(MAX_PITCH_DEGREES);
        pitchRadians = Math.max(-maxPitch, Math.min(maxPitch, pitchRadians));
    }

    @Override
    public void updateMovement(InputManager input, float dtSeconds, Scene scene) {
        Vec2 move = input.moveVector();
        Vec3 forward = forward();
        Vec3 right = right();
        Vec3 displacement = forward.multiply(move.y()).add(right.multiply(move.x()));
        if (input.rawKeysDown().contains(GLFW_KEY_E)) {
            displacement = displacement.add(UP);
        }
        if (input.rawKeysDown().contains(GLFW_KEY_Q)) {
            displacement = displacement.subtract(UP);
        }
        float length = (float) Math.sqrt(displacement.dot(displacement));
        if (length > 0) {
            position = position.add(displacement.multiply(FLY_METRES_PER_SECOND * speed * dtSeconds / length));
        }
        if (input.scrollDelta() != 0) {
            setSpeed(speed * (float) Math.pow(SPEED_PER_NOTCH, input.scrollDelta()));
        }
    }

    @Override
    public CameraPose pose() {
        return new CameraPose(position, forward(), UP);
    }
}
