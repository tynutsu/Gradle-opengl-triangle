package scene;

import java.util.Arrays;

/**
 * A 4x4 matrix of floats, column-major, exactly as OpenGL expects
 * it (and as {@code glUniformMatrix4fv} uploads it). Used for the
 * cached world matrix on {@link Transform}; nothing else in Phase 1
 * needs matrix maths, so this class stays small on purpose.
 *
 * <p>Matrices are immutable: every operation returns a new matrix,
 * so a cached world matrix can never be mutated behind the
 * transform that owns it.</p>
 */
public final class Mat4 {

    /** The identity matrix. */
    public static final Mat4 IDENTITY = new Mat4(new float[]{
            1, 0, 0, 0,
            0, 1, 0, 0,
            0, 0, 1, 0,
            0, 0, 0, 1
    });

    /** Column-major elements: element (column, row) is {@code values[column * 4 + row]}. */
    private final float[] values;

    private Mat4(float[] values) {
        this.values = values;
    }

    /** Translation matrix: moves a point by {@code t}. */
    public static Mat4 translation(Vec3 t) {
        float[] m = IDENTITY.values.clone();
        m[12] = t.x();
        m[13] = t.y();
        m[14] = t.z();
        return new Mat4(m);
    }

    /** Scale matrix: scales a point by {@code s} on each axis. */
    public static Mat4 scale(Vec3 s) {
        float[] m = IDENTITY.values.clone();
        m[0] = s.x();
        m[5] = s.y();
        m[10] = s.z();
        return new Mat4(m);
    }

    /**
     * Rotation matrix for Euler angles in degrees, applied in YXZ
     * order — yaw around Y, then pitch around X, then roll around Z
     * (Chapter 02 §2.3.3, decided once, never change it: it matches
     * a first-person / third-person character controller, yaw then
     * pitch, and is what the editor gizmo will show).
     */
    public static Mat4 rotationYXZ(Vec3 eulerDegrees) {
        float yaw = (float) Math.toRadians(eulerDegrees.y());
        float pitch = (float) Math.toRadians(eulerDegrees.x());
        float roll = (float) Math.toRadians(eulerDegrees.z());
        float cy = (float) Math.cos(yaw);
        float sy = (float) Math.sin(yaw);
        float cx = (float) Math.cos(pitch);
        float sx = (float) Math.sin(pitch);
        float cz = (float) Math.cos(roll);
        float sz = (float) Math.sin(roll);
        // R = Ry * Rx * Rz, built column by column.
        float[] m = new float[16];
        // Column 0 = Ry * Rx * Rz * (1, 0, 0)
        m[0] = cy * cz + sy * sx * sz;
        m[1] = cx * sz;
        m[2] = -sy * cz + cy * sx * sz;
        m[3] = 0;
        // Column 1 = Ry * Rx * Rz * (0, 1, 0)
        m[4] = -cy * sz + sy * sx * cz;
        m[5] = cx * cz;
        m[6] = sy * sz + cy * sx * cz;
        m[7] = 0;
        // Column 2 = Ry * Rx * Rz * (0, 0, 1)
        m[8] = sy * cx;
        m[9] = -sx;
        m[10] = cy * cx;
        m[11] = 0;
        // Column 3 = translation (none)
        m[12] = 0;
        m[13] = 0;
        m[14] = 0;
        m[15] = 1;
        return new Mat4(m);
    }

    /**
     * The local transform matrix {@code T * R * S}: translate, then
     * rotate (YXZ), then scale — the plan's world-matrix rule
     * (Chapter 02 §2.3.3).
     */
    public static Mat4 compose(Vec3 position, Vec3 rotationEulerDegrees, Vec3 scale) {
        return translation(position)
                .multiply(rotationYXZ(rotationEulerDegrees))
                .multiply(scale(scale));
    }

    /** Matrix product {@code this * other}: {@code other} is applied first. */
    public Mat4 multiply(Mat4 other) {
        float[] a = this.values;
        float[] b = other.values;
        float[] c = new float[16];
        for (int column = 0; column < 4; column++) {
            for (int row = 0; row < 4; row++) {
                c[column * 4 + row]
                        = a[row] * b[column * 4]
                        + a[4 + row] * b[column * 4 + 1]
                        + a[8 + row] * b[column * 4 + 2]
                        + a[12 + row] * b[column * 4 + 3];
            }
        }
        return new Mat4(c);
    }

    /** Transforms a point (w = 1) by this matrix. */
    public Vec3 transformPoint(Vec3 point) {
        float[] m = values;
        return new Vec3(
                m[0] * point.x() + m[4] * point.y() + m[8] * point.z() + m[12],
                m[1] * point.x() + m[5] * point.y() + m[9] * point.z() + m[13],
                m[2] * point.x() + m[6] * point.y() + m[10] * point.z() + m[14]);
    }

    /** A copy of the 16 column-major elements, for uploading as a uniform. */
    public float[] toArray() {
        return values.clone();
    }

    /** True when every element is within {@code epsilon} of the other's. */
    public boolean epsilonEquals(Mat4 other, float epsilon) {
        for (int i = 0; i < 16; i++) {
            if (Math.abs(values[i] - other.values[i]) > epsilon) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Mat4 mat4 && Arrays.equals(values, mat4.values);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(values);
    }

    @Override
    public String toString() {
        return "Mat4" + Arrays.toString(values);
    }
}
