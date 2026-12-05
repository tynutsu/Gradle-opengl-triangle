package scene;

import java.util.Objects;

/**
 * Analytic light data (Chapter 03 §3.3.1). Colour is linear RGB;
 * direction and position come from the entity's {@link Transform}.
 */
public final class Light implements Component {

    public enum Type {
        DIRECTIONAL,
        POINT,
        SPOT
    }

    public static final float DEFAULT_INTENSITY = 1.0f;
    public static final float DEFAULT_RANGE = 10.0f;
    public static final float DEFAULT_INNER_CONE_DEGREES = 25.0f;
    public static final float DEFAULT_OUTER_CONE_DEGREES = 40.0f;
    public static final int DEFAULT_SHADOW_MAP_SIZE = 1024;
    public static final int MIN_SHADOW_MAP_SIZE = 64;
    public static final int MAX_SHADOW_MAP_SIZE = 4096;
    public static final int MAX_LIGHTS = 16;
    public static final int MAX_SHADOWED_DIRECTIONAL_LIGHTS = 1;
    public static final int MAX_SHADOWED_SPOT_LIGHTS = 4;

    private final Type type;
    private final Vec3 colour;
    private final float intensity;
    private final float range;
    private final float innerConeDegrees;
    private final float outerConeDegrees;
    private final boolean castShadow;
    private final int shadowMapSize;

    public Light(Type type, Vec3 colour, float intensity, float range,
                 float innerConeDegrees, float outerConeDegrees,
                 boolean castShadow, int shadowMapSize) {
        this.type = Objects.requireNonNull(type, "type");
        this.colour = Objects.requireNonNull(colour, "colour");
        requireColour(colour);
        requireFiniteNonNegative(intensity, "intensity");
        if (!Float.isFinite(range) || range <= 0) {
            throw new IllegalArgumentException("Light range must be finite and positive");
        }
        if (!Float.isFinite(innerConeDegrees) || !Float.isFinite(outerConeDegrees)
                || innerConeDegrees < 0 || outerConeDegrees <= innerConeDegrees
                || outerConeDegrees > 90) {
            throw new IllegalArgumentException(
                    "Spot cone angles must satisfy 0 <= inner < outer <= 90 degrees");
        }
        if (shadowMapSize < MIN_SHADOW_MAP_SIZE || shadowMapSize > MAX_SHADOW_MAP_SIZE
                || Integer.bitCount(shadowMapSize) != 1) {
            throw new IllegalArgumentException("Shadow map size must be a power of two between "
                    + MIN_SHADOW_MAP_SIZE + " and " + MAX_SHADOW_MAP_SIZE);
        }
        if (type == Type.POINT && castShadow) {
            throw new IllegalArgumentException("Point lights do not cast shadows in Phase 2");
        }
        this.intensity = intensity;
        this.range = range;
        this.innerConeDegrees = innerConeDegrees;
        this.outerConeDegrees = outerConeDegrees;
        this.castShadow = castShadow;
        this.shadowMapSize = shadowMapSize;
    }

    private static void requireColour(Vec3 colour) {
        if (!Float.isFinite(colour.x()) || !Float.isFinite(colour.y()) || !Float.isFinite(colour.z())
                || colour.x() < 0 || colour.y() < 0 || colour.z() < 0) {
            throw new IllegalArgumentException("Light colour must be finite, non-negative linear RGB");
        }
    }

    private static void requireFiniteNonNegative(float value, String field) {
        if (!Float.isFinite(value) || value < 0) {
            throw new IllegalArgumentException("Light " + field + " must be finite and non-negative");
        }
    }

    public Type type() {
        return type;
    }

    public Vec3 colour() {
        return colour;
    }

    public float intensity() {
        return intensity;
    }

    public float range() {
        return range;
    }

    public float innerConeDegrees() {
        return innerConeDegrees;
    }

    public float outerConeDegrees() {
        return outerConeDegrees;
    }

    public boolean castShadow() {
        return castShadow;
    }

    public int shadowMapSize() {
        return shadowMapSize;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Light light
                && type == light.type
                && colour.equals(light.colour)
                && Float.compare(intensity, light.intensity) == 0
                && Float.compare(range, light.range) == 0
                && Float.compare(innerConeDegrees, light.innerConeDegrees) == 0
                && Float.compare(outerConeDegrees, light.outerConeDegrees) == 0
                && castShadow == light.castShadow
                && shadowMapSize == light.shadowMapSize;
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, colour, intensity, range, innerConeDegrees,
                outerConeDegrees, castShadow, shadowMapSize);
    }

    @Override
    public String toString() {
        return "Light{type=" + type + ", colour=" + colour + ", intensity=" + intensity
                + ", range=" + range + ", castShadow=" + castShadow + "}";
    }
}
