package scene;

/**
 * A three-component vector of floats: positions, rotations (degrees)
 * and scales in this package, and the small vector maths the
 * transform code needs. Immutable — a changed vector is a new one,
 * so a {@link Transform} can mark itself dirty exactly when a setter
 * runs, never because a caller mutated a shared vector in place.
 *
 * <p>Units are the plan's: metres, right-handed, Y-up (Chapter 02
 * §2.3.3).</p>
 */
public record Vec3(float x, float y, float z) {

    /** The zero vector: the default position and rotation. */
    public static final Vec3 ZERO = new Vec3(0.0f, 0.0f, 0.0f);

    /** The unit vector: the default scale. */
    public static final Vec3 ONE = new Vec3(1.0f, 1.0f, 1.0f);

    /** Component-wise addition. */
    public Vec3 add(Vec3 other) {
        return new Vec3(x + other.x, y + other.y, z + other.z);
    }

    /** Component-wise subtraction. */
    public Vec3 subtract(Vec3 other) {
        return new Vec3(x - other.x, y - other.y, z - other.z);
    }

    /** Scales every component by {@code scalar}. */
    public Vec3 multiply(float scalar) {
        return new Vec3(x * scalar, y * scalar, z * scalar);
    }

    /** The cross product of this vector and {@code other}. */
    public Vec3 cross(Vec3 other) {
        return new Vec3(y * other.z - z * other.y, z * other.x - x * other.z, x * other.y - y * other.x);
    }

    /** The dot product of this vector and {@code other}. */
    public float dot(Vec3 other) {
        return x * other.x + y * other.y + z * other.z;
    }

    /** Returns a normalised copy of this vector; the zero vector normalises to itself. */
    public Vec3 normalised() {
        float length = (float) Math.sqrt(x * x + y * y + z * z);
        return length == 0 ? this : new Vec3(x / length, y / length, z / length);
    }

    /** True when every component is within {@code epsilon} of the other's. */
    public boolean epsilonEquals(Vec3 other, float epsilon) {
        return Math.abs(x - other.x) <= epsilon
                && Math.abs(y - other.y) <= epsilon
                && Math.abs(z - other.z) <= epsilon;
    }
}
