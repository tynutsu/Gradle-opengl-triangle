package input;

/**
 * One gamepad's calibration (Chapter 06 §6.5): the rest
 * offset and maximum deflection of each stick, recorded per
 * device by GLFW joystick GUID in
 * {@code config/input-calibration.json}, so a worn
 * controller's centre offset is compensated every time it is
 * plugged in and a different controller is not polluted by
 * the first one's calibration.
 *
 * <p>A controller whose rest offset exceeds
 * {@link #HEAVY_WEAR_THRESHOLD} is flagged "stick heavily
 * worn — consider increasing dead zone" in the UI, with a
 * one-click "set dead zone 0.25" suggestion.
 */
public record InputCalibration(
        /** The GLFW joystick GUID this calibration belongs to. */
        String guid,
        /** The left stick's rest offset (where it sits untouched). */
        Vec2 leftRestOffset,
        /** The right stick's rest offset. */
        Vec2 rightRestOffset,
        /** The left stick's maximum deflection from its rest offset. */
        float leftMaxDeflection,
        /** The right stick's maximum deflection from its rest offset. */
        float rightMaxDeflection) {

    /** Above this rest offset a stick is flagged as heavily worn. */
    public static final float HEAVY_WEAR_THRESHOLD = 0.35f;

    /** A calibration with no offset and full deflection: a new stick. */
    public static InputCalibration identity(String guid) {
        return new InputCalibration(guid, Vec2.ZERO, Vec2.ZERO, 1f, 1f);
    }

    /** True when either stick's rest offset exceeds the heavy-wear threshold. */
    public boolean heavilyWorn() {
        return leftRestOffset.magnitude() > HEAVY_WEAR_THRESHOLD
                || rightRestOffset.magnitude() > HEAVY_WEAR_THRESHOLD;
    }

    /** The left stick's raw value with its rest offset removed, rescaled to full deflection. */
    public Vec2 applyLeft(Vec2 raw) {
        return apply(raw, leftRestOffset, leftMaxDeflection);
    }

    /** The right stick's raw value with its rest offset removed, rescaled to full deflection. */
    public Vec2 applyRight(Vec2 raw) {
        return apply(raw, rightRestOffset, rightMaxDeflection);
    }

    private static Vec2 apply(Vec2 raw, Vec2 restOffset, float maxDeflection) {
        Vec2 corrected = new Vec2(raw.x() - restOffset.x(), raw.y() - restOffset.y());
        if (maxDeflection <= 0 || maxDeflection >= 1) {
            return corrected.clamped();
        }
        return new Vec2(corrected.x() / maxDeflection, corrected.y() / maxDeflection).clamped();
    }
}
