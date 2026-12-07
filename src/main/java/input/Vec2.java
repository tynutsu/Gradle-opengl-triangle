package input;

/**
 * A 2D vector of floats, for move and look axes. The engine
 * has no {@code Vec2} in the scene package (positions are
 * {@code Vec3}); input axes are genuinely two-dimensional, so
 * the pair lives here.
 */
public record Vec2(float x, float y) {

    /** The zero vector. */
    public static final Vec2 ZERO = new Vec2(0, 0);

    /** The vector's length. */
    public float magnitude() {
        return (float) Math.sqrt(x * x + y * y);
    }

    /** This vector scaled to length 1 (the zero vector stays zero). */
    public Vec2 normalised() {
        float magnitude = magnitude();
        return magnitude == 0 ? ZERO : new Vec2(x / magnitude, y / magnitude);
    }

    /** This vector with each component clamped to −1..1. */
    public Vec2 clamped() {
        return new Vec2(Math.max(-1, Math.min(1, x)), Math.max(-1, Math.min(1, y)));
    }
}
