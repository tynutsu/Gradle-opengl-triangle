package audio;

/**
 * The 3D positional-sound maths (Chapter 05 §5.5), as pure
 * functions so they are unit-testable without an audio device.
 * The distance model is inverse-distance clamped
 * ({@code AL_INVERSE_DISTANCE_CLAMPED}): inside
 * {@code minDistance} the gain is full; beyond
 * {@code maxDistance} the source is silent — and is not even
 * started, saving voices.
 */
public final class SpatialAudio {

    private SpatialAudio() {
    }

    /**
     * The attenuation gain (0.0–1.0) for a spatial source at
     * {@code distance} metres, with the source's min/max
     * distance and rolloff. At or inside {@code minDistance} the
     * gain is 1; at or beyond {@code maxDistance} it is 0.
     */
    public static float attenuation(float distance, float minDistance, float maxDistance, float rolloff) {
        float min = Math.max(0.001f, minDistance);
        float max = Math.max(min, maxDistance);
        if (distance <= min) {
            return 1f;
        }
        if (distance >= max) {
            return 0f;
        }
        return min / (min + Math.max(0f, rolloff) * (distance - min));
    }

    /** True when a source at this distance is audible at all (inside max distance). */
    public static boolean audible(float distance, float maxDistance) {
        return distance < maxDistance;
    }

    /** The Euclidean distance between two points. */
    public static float distance(float x1, float y1, float z1, float x2, float y2, float z2) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float dz = z2 - z1;
        return (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
