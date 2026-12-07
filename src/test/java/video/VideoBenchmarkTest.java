package video;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import video.VideoSettings.QualityPreset;

import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit layer: the preset selection rule (Chapter 07 §7.9) —
 * the highest preset under 16.6 ms, stepped down one preset
 * as the safety margin. No GL context; the timed rendering
 * is covered by the integration test.
 */
@Tag("unit")
public class VideoBenchmarkTest {

    private static Map<QualityPreset, Double> measured(double low, double medium, double high, double ultra) {
        Map<QualityPreset, Double> result = new EnumMap<>(QualityPreset.class);
        result.put(QualityPreset.LOW, low);
        result.put(QualityPreset.MEDIUM, medium);
        result.put(QualityPreset.HIGH, high);
        result.put(QualityPreset.ULTRA, ultra);
        return result;
    }

    @Test
    void everythingFastPicksUltraSteppedDownToHigh() {
        assertEquals(QualityPreset.HIGH, VideoBenchmark.pickPreset(measured(2, 4, 8, 12)));
    }

    @Test
    void highAtFifteenMillisecondsPicksMedium() {
        // The plan's own example (§7.9): HIGH measures 15 ms,
        // so the safety margin picks MEDIUM.
        assertEquals(QualityPreset.MEDIUM, VideoBenchmark.pickPreset(measured(2, 4, 15, 25)));
    }

    @Test
    void onlyLowUnderBudgetPicksLow() {
        assertEquals(QualityPreset.LOW, VideoBenchmark.pickPreset(measured(10, 20, 30, 40)));
    }

    @Test
    void nothingUnderBudgetPicksLow() {
        assertEquals(QualityPreset.LOW, VideoBenchmark.pickPreset(measured(20, 30, 40, 50)));
    }

    @Test
    void missingMeasurementsAreNotPickable() {
        Map<QualityPreset, Double> result = new EnumMap<>(QualityPreset.class);
        result.put(QualityPreset.LOW, 5.0);
        result.put(QualityPreset.MEDIUM, 8.0);
        assertEquals(QualityPreset.LOW, VideoBenchmark.pickPreset(result));
    }

    @Test
    void emptyMeasurementsPickLow() {
        assertEquals(QualityPreset.LOW, VideoBenchmark.pickPreset(Map.of()));
    }

    @Test
    void exactlyAtBudgetDoesNotCountAsUnder() {
        // The budget is 1000/60 ms (16.666…), not 16.6: a
        // preset at exactly the budget is not under it.
        double atBudget = 1000.0 / 60.0;
        assertEquals(QualityPreset.LOW, VideoBenchmark.pickPreset(measured(5, atBudget, atBudget, atBudget)));
    }
}
