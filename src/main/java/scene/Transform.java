package scene;

import java.util.Objects;

/**
 * Position, rotation and scale of an entity, plus its cached world
 * matrix (Chapter 02 §2.3.2). Data only: the matrix is recomputed by
 * {@link TransformSystem}, never hand-edited, and never set by
 * gameplay code.
 *
 * <p>Position is in metres, right-handed, Y-up. Rotation is Euler
 * angles in degrees, applied in YXZ order (yaw, pitch, roll).
 * Scale is non-uniform, default (1, 1, 1). The world matrix is
 * {@code T * R * S} of this entity composed with the parent's world
 * matrix.</p>
 *
 * <p>Dirty-flagging: any setter marks this transform dirty, and the
 * transform system recomputes dirty matrices once per frame, in
 * parent-before-child order. A scene with no moving objects therefore
 * costs ~0 in the transform system — that is the guarantee, and it
 * is tested.</p>
 */
public final class Transform implements Component {

    private Vec3 position;
    private Vec3 rotationEulerDegrees;
    private Vec3 scale;
    private Mat4 worldMatrix;
    private boolean dirty;

    /** A transform at the origin, unrotated, unit scale. */
    public Transform() {
        this(Vec3.ZERO, Vec3.ZERO, Vec3.ONE);
    }

    public Transform(Vec3 position, Vec3 rotationEulerDegrees, Vec3 scale) {
        this.position = Objects.requireNonNull(position, "position");
        this.rotationEulerDegrees = Objects.requireNonNull(rotationEulerDegrees, "rotation");
        this.scale = Objects.requireNonNull(scale, "scale");
        this.worldMatrix = Mat4.IDENTITY;
        this.dirty = true;
    }

    public Vec3 position() {
        return position;
    }

    /** Sets the position (metres) and marks this transform dirty. */
    public void setPosition(Vec3 position) {
        this.position = Objects.requireNonNull(position, "position");
        dirty = true;
    }

    public Vec3 rotationEulerDegrees() {
        return rotationEulerDegrees;
    }

    /** Sets the rotation in degrees (YXZ) and marks this transform dirty. */
    public void setRotationEulerDegrees(Vec3 rotationEulerDegrees) {
        this.rotationEulerDegrees = Objects.requireNonNull(rotationEulerDegrees, "rotation");
        dirty = true;
    }

    public Vec3 scale() {
        return scale;
    }

    /** Sets the scale and marks this transform dirty. */
    public void setScale(Vec3 scale) {
        this.scale = Objects.requireNonNull(scale, "scale");
        dirty = true;
    }

    /** The cached world matrix, last computed by {@link TransformSystem}. */
    public Mat4 worldMatrix() {
        return worldMatrix;
    }

    /** The world position: the world matrix applied to the origin. */
    public Vec3 worldPosition() {
        return worldMatrix.transformPoint(Vec3.ZERO);
    }

    /** True when the world matrix is stale and needs recomputing. */
    public boolean isDirty() {
        return dirty;
    }

    /** Marks this transform dirty, e.g. after the hierarchy above it changed. */
    public void markDirty() {
        dirty = true;
    }

    /** Stores a freshly computed world matrix and clears the dirty flag. For {@link TransformSystem} only. */
    void setWorldMatrix(Mat4 worldMatrix) {
        this.worldMatrix = Objects.requireNonNull(worldMatrix, "worldMatrix");
        this.dirty = false;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Transform transform
                && position.equals(transform.position)
                && rotationEulerDegrees.equals(transform.rotationEulerDegrees)
                && scale.equals(transform.scale);
    }

    @Override
    public int hashCode() {
        return Objects.hash(position, rotationEulerDegrees, scale);
    }

    @Override
    public String toString() {
        return "Transform{position=" + position + ", rotation=" + rotationEulerDegrees
                + ", scale=" + scale + "}";
    }
}
