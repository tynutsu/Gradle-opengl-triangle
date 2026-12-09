package input;

import scene.Vec3;

/**
 * The top-down controller (Chapter 15 §15.5): orthographic,
 * pitch 90° (straight down), the mode for a map view or a
 * level overview. The rest is the shared orthographic
 * machine ({@link OrthoCameraController}): WASD pan, wheel
 * zoom centred on the cursor's ground point, Q/E 90° steps,
 * and the 1 m dead-zone follow with look-ahead.
 *
 * <p>The base yaw is 0°, so screen-up is world −Z — the same
 * "north" the first-person camera faces. The up vector is the
 * base up (0, 0, −1) rotated by the yaw around Y, not world
 * up: with a straight-down view the world up is parallel to
 * the view direction, and a lookAt with a parallel up is
 * undefined — and the up must turn with the yaw, or Q/E
 * would do nothing visible.</p>
 */
public final class TopDownCameraController extends OrthoCameraController {

    /** The top-down pitch in degrees (Chapter 15 §15.5: 90°, straight down). */
    public static final float PITCH_DEGREES = 90.0f;
    /** The base yaw in degrees: screen-up is world −Z. */
    public static final float BASE_YAW_DEGREES = 0.0f;

    public TopDownCameraController(PlayerController player) {
        super(player);
    }

    @Override
    protected float pitchRadians() {
        return (float) Math.toRadians(PITCH_DEGREES);
    }

    @Override
    protected float baseYawRadians() {
        return (float) Math.toRadians(BASE_YAW_DEGREES);
    }

    @Override
    protected Vec3 up(float yawRadians) {
        // The base up rotated by the yaw around Y.
        return new Vec3((float) -Math.sin(yawRadians), 0, (float) -Math.cos(yawRadians));
    }
}
