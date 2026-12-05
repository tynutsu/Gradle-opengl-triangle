package renderEngine;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

@Tag("unit")
class PostProcessingSettingsTest {

    @Test
    void rejectsInvalidExposureAndSampleCounts() {
        assertThrows(IllegalArgumentException.class,
                () -> new PostProcessingSettings(0, false, false, false, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new PostProcessingSettings(Float.NaN, false, false, false, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new PostProcessingSettings(1, false, false, false, 1));
    }

    @Test
    void rejectsSimultaneousFxaaAndMsaa() {
        assertThrows(IllegalArgumentException.class,
                () -> new PostProcessingSettings(1, false, false, true, 4));
    }
}
