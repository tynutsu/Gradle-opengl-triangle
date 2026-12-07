package input;

import java.util.ArrayList;
import java.util.List;

/**
 * One calibration run (Chapter 06 §6.5): over 3 seconds the
 * user moves each stick in a full circle and presses each
 * button; the session records the observed centre (rest
 * offset) and maximum deflection per stick. The centre is
 * the midpoint of the observed range — a worn stick's rest
 * position sits off-centre, so the range's midpoint is the
 * offset to compensate — and the maximum deflection is the
 * farthest the stick got from that centre.
 *
 * <p>The session is pure input: the UI feeds it one sample
 * per frame (the two sticks' raw values) and reads the
 * result when the time is up. A session with too few
 * samples (the user never moved a stick) keeps that stick's
 * identity calibration rather than inventing one.
 */
public final class CalibrationSession {

    /** The calibration run's length in seconds. */
    public static final float DURATION_SECONDS = 3.0f;
    /** A stick needs at least this many samples to calibrate. */
    public static final int MIN_SAMPLES = 10;

    private final String guid;
    private final List<Vec2> leftSamples = new ArrayList<>();
    private final List<Vec2> rightSamples = new ArrayList<>();
    private float elapsedSeconds;

    /** Starts a calibration run for the device with this GUID. */
    public CalibrationSession(String guid) {
        this.guid = guid;
    }

    /** The device being calibrated. */
    public String guid() {
        return guid;
    }

    /** The seconds elapsed in the run. */
    public float elapsedSeconds() {
        return elapsedSeconds;
    }

    /** True once the run's 3 seconds are up (a small epsilon covers float accumulation over frames). */
    public boolean isComplete() {
        return elapsedSeconds >= DURATION_SECONDS - 1e-4f;
    }

    /**
     * Feeds one frame's raw stick values (already
     * uncalibrated, −1..1 each axis) and advances the clock.
     * Samples after the run is complete are ignored.
     */
    public void sample(Vec2 leftStick, Vec2 rightStick, float deltaSeconds) {
        if (isComplete()) {
            return;
        }
        elapsedSeconds += deltaSeconds;
        leftSamples.add(leftStick);
        rightSamples.add(rightStick);
    }

    /**
     * The calibration from the samples so far: the range
     * midpoint as the rest offset and the farthest distance
     * from it as the maximum deflection, per stick. A stick
     * with too few samples keeps the identity calibration.
     */
    public InputCalibration result() {
        return new InputCalibration(guid,
                centre(leftSamples), centre(rightSamples),
                maxDeflection(leftSamples, centre(leftSamples)),
                maxDeflection(rightSamples, centre(rightSamples)));
    }

    private static Vec2 centre(List<Vec2> samples) {
        if (samples.size() < MIN_SAMPLES) {
            return Vec2.ZERO;
        }
        float minX = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        for (Vec2 sample : samples) {
            minX = Math.min(minX, sample.x());
            maxX = Math.max(maxX, sample.x());
            minY = Math.min(minY, sample.y());
            maxY = Math.max(maxY, sample.y());
        }
        return new Vec2((minX + maxX) / 2, (minY + maxY) / 2);
    }

    private static float maxDeflection(List<Vec2> samples, Vec2 centre) {
        if (samples.size() < MIN_SAMPLES) {
            return 1f;
        }
        float max = 0;
        for (Vec2 sample : samples) {
            float distance = new Vec2(sample.x() - centre.x(), sample.y() - centre.y()).magnitude();
            max = Math.max(max, distance);
        }
        return max <= 0 ? 1f : max;
    }
}
