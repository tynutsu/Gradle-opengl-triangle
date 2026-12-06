package audio;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the distance curve (Chapter 05 §5.5, §5.10).
 * Inverse-distance clamped: full gain inside minDistance,
 * falling as minDistance / distance beyond it, silent at and
 * beyond maxDistance — checked against the formula, not just
 * against itself.
 */
@Tag("unit")
public class SpatialAudioTest {

    private static final float EPSILON = 1e-5f;

    @Test
    void fullGainInsideMinDistance() {
        assertEquals(1f, SpatialAudio.attenuation(0f, 1f, 30f, 1f), EPSILON);
        assertEquals(1f, SpatialAudio.attenuation(0.5f, 1f, 30f, 1f), EPSILON);
        assertEquals(1f, SpatialAudio.attenuation(1f, 1f, 30f, 1f), EPSILON);
    }

    @Test
    void inverseDistanceBeyondMin() {
        // min 1 m, rolloff 1: at 2 m the gain is 1/2, at 4 m it is 1/4.
        assertEquals(0.5f, SpatialAudio.attenuation(2f, 1f, 30f, 1f), EPSILON);
        assertEquals(0.25f, SpatialAudio.attenuation(4f, 1f, 30f, 1f), EPSILON);
        assertEquals(0.1f, SpatialAudio.attenuation(10f, 1f, 30f, 1f), EPSILON);
    }

    @Test
    void rolloffSteepensTheFall() {
        // min 1 m, rolloff 2: at 2 m the gain is 1/(1 + 2*1) = 1/3.
        assertEquals(1f / 3f, SpatialAudio.attenuation(2f, 1f, 30f, 2f), EPSILON);
        // At 3 m it is 1/(1 + 2*2) = 1/5.
        assertEquals(0.2f, SpatialAudio.attenuation(3f, 1f, 30f, 2f), EPSILON);
    }

    @Test
    void minDistanceScalesTheCurve() {
        // min 2 m: at 4 m the gain is 2/4 = 0.5.
        assertEquals(0.5f, SpatialAudio.attenuation(4f, 2f, 30f, 1f), EPSILON);
    }

    @Test
    void silentAtAndBeyondMaxDistance() {
        assertEquals(0f, SpatialAudio.attenuation(30f, 1f, 30f, 1f), EPSILON);
        assertEquals(0f, SpatialAudio.attenuation(60f, 1f, 30f, 1f), EPSILON);
        assertEquals(0f, SpatialAudio.attenuation(1000f, 1f, 30f, 1f), EPSILON);
    }

    @Test
    void audibleMatchesAttenuation() {
        assertTrue(SpatialAudio.audible(29.9f, 30f));
        assertFalse(SpatialAudio.audible(30f, 30f));
        assertFalse(SpatialAudio.audible(31f, 30f));
    }

    @Test
    void distanceIsEuclidean() {
        assertEquals(5f, SpatialAudio.distance(0, 0, 0, 3, 4, 0), EPSILON);
        assertEquals(0f, SpatialAudio.distance(1, 2, 3, 1, 2, 3), EPSILON);
    }

    @Test
    void negativeDistancesClampToFullGain() {
        assertEquals(1f, SpatialAudio.attenuation(-1f, 1f, 30f, 1f), EPSILON);
    }
}
