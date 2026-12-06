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
     * A world-space quad facing the camera, with its local +Z
     * normal directed toward the eye.
     */
    public static Mat4 billboard(Vec3 position, Mat4 view, Vec3 scale) {
        float[] cameraView = view.values;
        float[] model = IDENTITY.values.clone();
        model[0] = cameraView[0];
        model[1] = cameraView[4];
        model[2] = cameraView[8];
        model[4] = cameraView[1];
        model[5] = cameraView[5];
        model[6] = cameraView[9];
        model[8] = cameraView[2];
        model[9] = cameraView[6];
        model[10] = cameraView[10];
        model[12] = position.x();
        model[13] = position.y();
        model[14] = position.z();
        return new Mat4(model).multiply(scale(scale));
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
     * Rotation about an arbitrary axis (Rodrigues' formula), in
     * degrees — what the editor's rotate gizmo needs (Chapter 04
     * §4.3): a drag rotates the selection about a world axis, and
     * the result is folded back into the YXZ Euler angles with
     * {@link #toEulerYXZ()}.
     */
    public static Mat4 rotationAxis(Vec3 axis, float angleDegrees) {
        Vec3 unit = axis.normalised();
        float angle = (float) Math.toRadians(angleDegrees);
        float cos = (float) Math.cos(angle);
        float sin = (float) Math.sin(angle);
        float x = unit.x();
        float y = unit.y();
        float z = unit.z();
        // R = cos·I + sin·[axis]x + (1 − cos)·axis·axisᵀ, column by column.
        float[] m = new float[16];
        m[0] = cos + x * x * (1 - cos);
        m[1] = y * x * (1 - cos) + z * sin;
        m[2] = z * x * (1 - cos) - y * sin;
        m[3] = 0;
        m[4] = x * y * (1 - cos) - z * sin;
        m[5] = cos + y * y * (1 - cos);
        m[6] = z * y * (1 - cos) + x * sin;
        m[7] = 0;
        m[8] = x * z * (1 - cos) + y * sin;
        m[9] = y * z * (1 - cos) - x * sin;
        m[10] = cos + z * z * (1 - cos);
        m[11] = 0;
        m[12] = 0;
        m[13] = 0;
        m[14] = 0;
        m[15] = 1;
        return new Mat4(m);
    }

    /**
     * The YXZ Euler angles (degrees, in the {@link Transform}
     * convention: x = pitch, y = yaw, z = roll) of this matrix's
     * rotation part — the inverse of {@link #rotationYXZ}. At the
     * gimbal lock (pitch ±90°) the roll is set to 0 and the yaw
     * takes the combined angle, so the result is always defined.
     */
    public Vec3 toEulerYXZ() {
        float[] m = values;
        float sinPitch = -m[9];
        float pitch = (float) Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, sinPitch))));
        float cosPitch = (float) Math.cos(Math.toRadians(pitch));
        float yaw;
        float roll;
        if (Math.abs(cosPitch) < 1e-4f) {
            // Gimbal lock: yaw and roll share one degree of
            // freedom; keep the roll at 0 and put it all in yaw.
            roll = 0;
            yaw = (float) Math.toDegrees(Math.atan2(-m[2], m[0]));
        } else {
            yaw = (float) Math.toDegrees(Math.atan2(m[8], m[10]));
            roll = (float) Math.toDegrees(Math.atan2(m[1], m[5]));
        }
        return new Vec3(pitch, yaw, roll);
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

    /**
     * View matrix from an eye position looking at a target, with
     * {@code up} as the up direction (Chapter 03 §3.2.1). The
     * camera looks down its local −Z axis, right-handed, Y-up —
     * the same convention as {@link #rotationYXZ}.
     */
    public static Mat4 lookAt(Vec3 eye, Vec3 target, Vec3 up) {
        Vec3 forward = target.subtract(eye).normalised();
        Vec3 right = forward.cross(up).normalised();
        Vec3 trueUp = right.cross(forward);
        float[] m = new float[16];
        m[0] = right.x();
        m[1] = trueUp.x();
        m[2] = -forward.x();
        m[3] = 0;
        m[4] = right.y();
        m[5] = trueUp.y();
        m[6] = -forward.y();
        m[7] = 0;
        m[8] = right.z();
        m[9] = trueUp.z();
        m[10] = -forward.z();
        m[11] = 0;
        m[12] = -right.dot(eye);
        m[13] = -trueUp.dot(eye);
        m[14] = forward.dot(eye);
        m[15] = 1;
        return new Mat4(m);
    }

    /**
     * Perspective projection (Chapter 03 §3.2.1). {@code fovDegrees}
     * is the vertical field of view in degrees, {@code aspect} is
     * width / height, and {@code near} / {@code far} are the
     * clipping distances in metres, both positive with
     * {@code near < far}. The projection is right-handed with a
     * −1..1 depth range, as OpenGL expects.
     */
    public static Mat4 perspective(float fovDegrees, float aspect, float near, float far) {
        if (fovDegrees <= 0 || fovDegrees >= 180) {
            throw new IllegalArgumentException("Field of view must be between 0 and 180 degrees, got " + fovDegrees);
        }
        if (aspect <= 0) {
            throw new IllegalArgumentException("Aspect ratio must be positive, got " + aspect);
        }
        if (near <= 0 || far <= near) {
            throw new IllegalArgumentException("Perspective near must be > 0 and < far, got near=" + near + " far=" + far);
        }
        float focal = (float) (1.0 / Math.tan(Math.toRadians(fovDegrees) / 2.0));
        float[] m = new float[16];
        m[0] = focal / aspect;
        m[5] = focal;
        m[10] = (far + near) / (near - far);
        m[11] = -1;
        m[14] = 2 * far * near / (near - far);
        return new Mat4(m);
    }

    /**
     * Orthographic projection (Chapter 03 §3.2.1): {@code halfHeight}
     * is half the visible height in metres at the camera, so the
     * visible width is {@code 2 * halfHeight * aspect}. Near and
     * far are positive distances with {@code near < far}.
     */
    public static Mat4 orthographic(float halfHeight, float aspect, float near, float far) {
        if (halfHeight <= 0) {
            throw new IllegalArgumentException("Orthographic half-height must be positive, got " + halfHeight);
        }
        if (aspect <= 0) {
            throw new IllegalArgumentException("Aspect ratio must be positive, got " + aspect);
        }
        if (near <= 0 || far <= near) {
            throw new IllegalArgumentException("Orthographic near must be > 0 and < far, got near=" + near + " far=" + far);
        }
        float halfWidth = halfHeight * aspect;
        float[] m = new float[16];
        m[0] = 1 / halfWidth;
        m[5] = 1 / halfHeight;
        m[10] = -2 / (far - near);
        m[14] = -(far + near) / (far - near);
        m[15] = 1;
        return new Mat4(m);
    }

    /** Off-centre orthographic projection, used to fit a directional shadow camera. */
    public static Mat4 orthographicBounds(float left, float right, float bottom, float top,
                                         float near, float far) {
        if (!(right > left) || !(top > bottom) || near < 0 || !(far > near)) {
            throw new IllegalArgumentException("Invalid orthographic bounds");
        }
        float[] m = new float[16];
        m[0] = 2 / (right - left);
        m[5] = 2 / (top - bottom);
        m[10] = -2 / (far - near);
        m[12] = -(right + left) / (right - left);
        m[13] = -(top + bottom) / (top - bottom);
        m[14] = -(far + near) / (far - near);
        m[15] = 1;
        return new Mat4(m);
    }

    /** Transforms a direction (w = 0) by this matrix: no translation is applied. */
    public Vec3 transformDirection(Vec3 direction) {
        float[] m = values;
        return new Vec3(
                m[0] * direction.x() + m[4] * direction.y() + m[8] * direction.z(),
                m[1] * direction.x() + m[5] * direction.y() + m[9] * direction.z(),
                m[2] * direction.x() + m[6] * direction.y() + m[10] * direction.z());
    }

    /**
     * Transforms a point (w = 1) by this matrix and returns the
     * full clip-space result {@code [x, y, z, w]} — the projection
     * step the editor gizmo needs to draw in screen space
     * (Chapter 04 §4.3). Unlike {@link #transformPoint}, the w
     * component is kept, so the caller can do the perspective
     * divide itself and tell a point behind the camera (w ≤ 0)
     * from one in front of it.
     */
    public float[] transformClip(Vec3 point) {
        float[] m = values;
        return new float[]{
                m[0] * point.x() + m[4] * point.y() + m[8] * point.z() + m[12],
                m[1] * point.x() + m[5] * point.y() + m[9] * point.z() + m[13],
                m[2] * point.x() + m[6] * point.y() + m[10] * point.z() + m[14],
                m[3] * point.x() + m[7] * point.y() + m[11] * point.z() + m[15]};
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
