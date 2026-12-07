package input;

/**
 * Dead-zone math (Chapter 06 §6.5): the region around a
 * stick's centre where input is ignored, so a worn stick
 * does not drift the player across the room.
 *
 * <p>Two shapes, both supported, per axis, configurable per
 * profile. Radial (the default) ignores the stick's
 * magnitude below the threshold and rescales above it, so
 * the edge of the dead zone maps to 0 and full deflection
 * maps to 1, direction preserved. Axial ignores each axis
 * independently below the threshold (simple; can cause
 * diagonal drift on a worn stick).
 */
public final class DeadZone {

    private DeadZone() {
    }

    /**
     * The radial dead zone on a 2D stick vector: magnitude
     * below {@code deadZone} → 0; above it, the magnitude is
     * rescaled as {@code (mag − dz) / (1 − dz)} with the
     * direction preserved. A dead zone of 0 passes the vector
     * through unchanged (clamped to length 1).
     */
    public static Vec2 radial(Vec2 stick, float deadZone) {
        float magnitude = stick.magnitude();
        if (magnitude <= deadZone) {
            return Vec2.ZERO;
        }
        if (deadZone <= 0) {
            return stick.magnitude() > 1 ? stick.normalised() : stick;
        }
        float scaled = (magnitude - deadZone) / (1 - deadZone);
        Vec2 direction = stick.normalised();
        return new Vec2(direction.x() * scaled, direction.y() * scaled);
    }

    /** The radial dead zone on one axis value: |v| below the threshold → 0, else rescaled. */
    public static float radial(float value, float deadZone) {
        if (Math.abs(value) <= deadZone) {
            return 0;
        }
        if (deadZone <= 0) {
            return Math.max(-1, Math.min(1, value));
        }
        float scaled = (Math.abs(value) - deadZone) / (1 - deadZone);
        return Math.copySign(Math.min(1, scaled), value);
    }

    /** The axial dead zone on a 2D stick vector: each axis ignored independently below the threshold. */
    public static Vec2 axial(Vec2 stick, float deadZone) {
        return new Vec2(radial(stick.x(), deadZone), radial(stick.y(), deadZone));
    }

    /**
     * A trigger's dead zone (Chapter 06 §6.5): triggers rest
     * at 0, not at centre, so the value is already 0..1 and
     * the zone is a floor — below it → 0, above it rescaled
     * so the edge of the zone maps to 0 and full pull to 1.
     */
    public static float trigger(float value, float deadZone) {
        if (value <= deadZone) {
            return 0;
        }
        if (deadZone <= 0) {
            return Math.max(0, Math.min(1, value));
        }
        return Math.min(1, (value - deadZone) / (1 - deadZone));
    }
}
