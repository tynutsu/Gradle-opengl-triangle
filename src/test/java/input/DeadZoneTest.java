package input;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit layer: dead-zone math (Chapter 06 §6.8). Radial:
 * 0.10 in with dz 0.15 → 0; 0.50 in → (0.50−0.15)/0.85 ≈
 * 0.41; direction preserved.
 */
@Tag("unit")
public class DeadZoneTest {

    private static final float EPSILON = 1e-4f;

    @Test
    void radialBelowThresholdIsZero() {
        assertEquals(Vec2.ZERO, DeadZone.radial(new Vec2(0.10f, 0), 0.15f));
        assertEquals(0, DeadZone.radial(0.10f, 0.15f), EPSILON);
        assertEquals(0, DeadZone.radial(-0.10f, 0.15f), EPSILON);
    }

    @Test
    void radialRescalesAboveThreshold() {
        assertEquals(0.4118f, DeadZone.radial(0.50f, 0.15f), 1e-3f);
        assertEquals(-0.4118f, DeadZone.radial(-0.50f, 0.15f), 1e-3f);
        assertEquals(1f, DeadZone.radial(1f, 0.15f), EPSILON);
    }

    @Test
    void radialPreservesDirection() {
        Vec2 out = DeadZone.radial(new Vec2(0.3f, 0.4f), 0.15f);
        // Magnitude 0.5 → (0.5−0.15)/0.85 ≈ 0.4118, direction (0.6, 0.8).
        assertEquals(0.2471f, out.x(), 1e-3f);
        assertEquals(0.3294f, out.y(), 1e-3f);
    }

    @Test
    void radialZeroDeadZonePassesThrough() {
        assertEquals(0.5f, DeadZone.radial(0.5f, 0), EPSILON);
        assertEquals(new Vec2(0.3f, 0.4f), DeadZone.radial(new Vec2(0.3f, 0.4f), 0));
    }

    @Test
    void axialIgnoresEachAxisIndependently() {
        Vec2 out = DeadZone.axial(new Vec2(0.10f, 0.50f), 0.15f);
        assertEquals(0, out.x(), EPSILON);
        assertEquals(0.4118f, out.y(), 1e-3f);
    }

    @Test
    void triggerDeadZoneIsAFloor() {
        // Triggers rest at 0, not at centre: below the zone → 0, above it rescaled.
        assertEquals(0, DeadZone.trigger(0.04f, 0.05f), EPSILON);
        assertEquals(0, DeadZone.trigger(0f, 0.05f), EPSILON);
        assertEquals(0.4737f, DeadZone.trigger(0.5f, 0.05f), 1e-3f);
        assertEquals(1f, DeadZone.trigger(1f, 0.05f), EPSILON);
    }
}
