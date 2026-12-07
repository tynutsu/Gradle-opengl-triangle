package input;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: calibration (Chapter 06 §6.5) — a session
 * over 3 seconds records the observed centre and maximum
 * deflection per stick, and the store keeps one
 * calibration per device GUID.
 */
@Tag("unit")
public class CalibrationTest {

    private static final float EPSILON = 1e-3f;

    /** A stick moved in a full circle around a rest offset of (0.12, 0). */
    private static void circleAround(CalibrationSession session, Vec2 centre, float radius) {
        int steps = 60;
        for (int i = 0; i < steps; i++) {
            double angle = 2 * Math.PI * i / steps;
            Vec2 sample = new Vec2(
                    centre.x() + (float) (radius * Math.cos(angle)),
                    centre.y() + (float) (radius * Math.sin(angle)));
            session.sample(sample, Vec2.ZERO, CalibrationSession.DURATION_SECONDS / steps);
        }
    }

    @Test
    void sessionFindsTheRestOffsetFromACircle() {
        CalibrationSession session = new CalibrationSession("guid-worn");
        circleAround(session, new Vec2(0.12f, 0), 0.8f);
        assertTrue(session.isComplete());
        InputCalibration calibration = session.result();
        assertEquals(0.12f, calibration.leftRestOffset().x(), EPSILON);
        assertEquals(0, calibration.leftRestOffset().y(), EPSILON);
        assertEquals(0.8f, calibration.leftMaxDeflection(), EPSILON);
    }

    @Test
    void injectedOffsetOfPointOneTwoIsCancelled() {
        // The acceptance case (§6.8): an injected stick
        // offset of 0.12 is cancelled by calibration.
        CalibrationSession session = new CalibrationSession("guid-worn");
        circleAround(session, new Vec2(0.12f, 0), 0.8f);
        InputCalibration calibration = session.result();
        Vec2 corrected = calibration.applyLeft(new Vec2(0.12f, 0));
        assertEquals(0, corrected.x(), EPSILON);
        assertEquals(0, corrected.y(), EPSILON);
    }

    @Test
    void tooFewSamplesKeepsTheIdentityCalibration() {
        CalibrationSession session = new CalibrationSession("guid-new");
        session.sample(new Vec2(0.5f, 0), Vec2.ZERO, 0.1f);
        InputCalibration calibration = session.result();
        assertEquals(Vec2.ZERO, calibration.leftRestOffset());
        assertEquals(1f, calibration.leftMaxDeflection(), EPSILON);
    }

    @Test
    void heavilyWornStickIsFlagged() {
        InputCalibration worn = new InputCalibration("guid",
                new Vec2(0.4f, 0), Vec2.ZERO, 0.6f, 1f);
        assertTrue(worn.heavilyWorn());
        InputCalibration fine = new InputCalibration("guid",
                new Vec2(0.12f, 0), Vec2.ZERO, 0.8f, 1f);
        assertFalse(fine.heavilyWorn());
    }

    @Test
    void storeRoundTripsByGuid() throws Exception {
        Path temp = Files.createTempFile("calibration", ".json");
        try {
            CalibrationStore store = new CalibrationStore(temp);
            assertNull(store.forGuid("guid-1"));
            store.put(new InputCalibration("guid-1",
                    new Vec2(0.12f, -0.05f), new Vec2(0, 0.03f), 0.8f, 0.9f));
            store.save();
            CalibrationStore reloaded = new CalibrationStore(temp);
            InputCalibration calibration = reloaded.forGuid("guid-1");
            assertNotNull(calibration);
            assertEquals(0.12f, calibration.leftRestOffset().x(), EPSILON);
            assertEquals(-0.05f, calibration.leftRestOffset().y(), EPSILON);
            assertEquals(0.8f, calibration.leftMaxDeflection(), EPSILON);
            assertEquals(0.9f, calibration.rightMaxDeflection(), EPSILON);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    @Test
    void missingFileMeansNoCalibrations() {
        CalibrationStore store = new CalibrationStore(Path.of("does-not-exist-calibration.json"));
        assertTrue(store.all().isEmpty());
    }
}
