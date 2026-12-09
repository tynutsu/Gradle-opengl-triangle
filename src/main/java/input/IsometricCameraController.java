package input;

import scene.Vec3;

/**
 * The isometric controller (Chapter 15 §15.4): orthographic,
 * yaw 45°, pitch 35.264° — the true isometric angle, where
 * the three axes are equally foreshortened — with the 2:1
 * dimetric option (elevation 26.565°, not 30°) as a setting,
 * because a tile-based game needs 2:1 and a free-form game
 * needs true isometric, and the engine must not force one.
 * The rest is the shared orthographic machine
 * ({@link OrthoCameraController}): WASD pan, wheel zoom
 * centred on the cursor's ground point, Q/E 90° steps, and
 * the 1 m dead-zone follow with look-ahead.
 */
public final class IsometricCameraController extends OrthoCameraController {

    private static final Vec3 UP = new Vec3(0, 1, 0);

    /** The isometric angle setting (Chapter 15 §15.4). */
    public enum Angle {
        /** True isometric: pitch 35.264° (arcsin(tan 30°)) — the three axes equally foreshortened. */
        TRUE_ISO((float) Math.toDegrees(Math.asin(Math.tan(Math.toRadians(30))))),
        /** 2:1 dimetric: pitch 26.565° (arctan(1/2)) — the angle for 2:1 tiles. */
        DIMETRIC_2_1((float) Math.toDegrees(Math.atan(0.5)));

        private final float pitchDegrees;

        Angle(float pitchDegrees) {
            this.pitchDegrees = pitchDegrees;
        }

        /** The elevation in degrees. */
        public float pitchDegrees() {
            return pitchDegrees;
        }
    }

    /** The base yaw in degrees (Chapter 15 §15.4: 45°). */
    public static final float BASE_YAW_DEGREES = 45.0f;
    /** The true isometric pitch in degrees (arcsin(tan 30°)). */
    public static final float TRUE_ISO_PITCH_DEGREES = Angle.TRUE_ISO.pitchDegrees();
    /** The 2:1 dimetric pitch in degrees (arctan(1/2)). */
    public static final float DIMETRIC_PITCH_DEGREES = Angle.DIMETRIC_2_1.pitchDegrees();

    private Angle angle = Angle.TRUE_ISO;

    public IsometricCameraController(PlayerController player) {
        super(player);
    }

    /** The isometric angle (true isometric by default). */
    public Angle angle() {
        return angle;
    }

    /** Sets the isometric angle. */
    public void setAngle(Angle angle) {
        this.angle = angle == null ? Angle.TRUE_ISO : angle;
    }

    @Override
    protected float pitchRadians() {
        return (float) Math.toRadians(angle.pitchDegrees());
    }

    @Override
    protected float baseYawRadians() {
        return (float) Math.toRadians(BASE_YAW_DEGREES);
    }

    @Override
    protected Vec3 up(float yawRadians) {
        return UP;
    }
}
