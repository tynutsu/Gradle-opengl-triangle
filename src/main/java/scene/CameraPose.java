package scene;

import java.util.Objects;

/**
 * A camera pose: where the camera is and where it looks. The
 * camera controllers each produce one per frame, and the
 * {@code CameraDirector} (input package) blends between them
 * over a mode transition — the pose is what gets interpolated,
 * never the entity transform, so a blend can never move the
 * player or lose them.
 */
public record CameraPose(Vec3 position, Vec3 forward, Vec3 up) {

    public CameraPose {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(forward, "forward");
        Objects.requireNonNull(up, "up");
        forward = forward.normalised();
        up = up.normalised();
    }

    /** The view matrix for this pose. */
    public Mat4 viewMatrix() {
        return Mat4.lookAt(position, position.add(forward), up);
    }

    /**
     * Interpolates toward {@code other}: the position lerps and
     * the directions lerp then re-normalise. A lerp between
     * opposite directions collapses to the zero vector, which
     * {@link Vec3#normalised()} leaves as zero — so a collapsed
     * forward keeps this pose's forward instead of producing a
     * view matrix that looks nowhere.
     */
    public CameraPose lerp(CameraPose other, float t) {
        Vec3 position = this.position.add(other.position.subtract(this.position).multiply(t));
        Vec3 forward = this.forward.add(other.forward.subtract(this.forward).multiply(t));
        if (forward.dot(forward) < 1e-12f) {
            forward = this.forward;
        } else {
            forward = forward.normalised();
        }
        Vec3 up = this.up.add(other.up.subtract(this.up).multiply(t));
        if (up.dot(up) < 1e-12f) {
            up = this.up;
        } else {
            up = up.normalised();
        }
        return new CameraPose(position, forward, up);
    }
}
