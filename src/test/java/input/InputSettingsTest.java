package input;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: input settings (Chapter 06 §6.5) — every
 * value clamps into its range, and the defaults match the
 * plan.
 */
@Tag("unit")
public class InputSettingsTest {

    private static final float EPSILON = 1e-6f;

    @Test
    void defaultsMatchThePlan() {
        InputSettings settings = new InputSettings();
        assertEquals(1.0f, settings.mouseSensitivity(), EPSILON);
        assertFalse(settings.invertY());
        assertEquals(0.15f, settings.deadZone(), EPSILON);
        assertEquals(0.05f, settings.triggerDeadZone(), EPSILON);
        assertEquals(ResponseCurve.LINEAR, settings.responseCurve());
        assertEquals("Default", settings.activeProfile());
        assertFalse(settings.sprintToggle());
    }

    @Test
    void valuesClampIntoRange() {
        InputSettings settings = new InputSettings();
        settings.setMouseSensitivity(99);
        assertEquals(5.0f, settings.mouseSensitivity(), EPSILON);
        settings.setMouseSensitivity(0);
        assertEquals(0.1f, settings.mouseSensitivity(), EPSILON);
        settings.setDeadZone(0.9f);
        assertEquals(0.50f, settings.deadZone(), EPSILON);
        settings.setDeadZone(-1);
        assertEquals(0, settings.deadZone(), EPSILON);
        settings.setTriggerDeadZone(2);
        assertEquals(0.50f, settings.triggerDeadZone(), EPSILON);
    }

    @Test
    void nanFallsBackToTheMinimum() {
        InputSettings settings = new InputSettings();
        settings.setMouseSensitivity(Float.NaN);
        assertEquals(0.1f, settings.mouseSensitivity(), EPSILON);
    }

    @Test
    void responseCurveAndProfileNames() {
        InputSettings settings = new InputSettings();
        settings.setResponseCurve(null);
        assertEquals(ResponseCurve.LINEAR, settings.responseCurve());
        settings.setResponseCurve(ResponseCurve.POWER_1_5);
        assertEquals(ResponseCurve.POWER_1_5, settings.responseCurve());
        settings.setActiveProfile("");
        assertEquals("Default", settings.activeProfile());
        settings.setActiveProfile("Accessible");
        assertEquals("Accessible", settings.activeProfile());
        assertTrue(true);
    }
}
