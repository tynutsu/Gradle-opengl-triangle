package scene;

import java.util.Objects;

/**
 * A ray: an origin and a normalised direction. The interaction
 * raycast (Chapter 15 §15.3) fires from the camera centre along
 * this ray; the third-person wall pull-in tests this ray against
 * occluder boxes ({@link Aabb}). The editor's picker keeps its
 * own ray type (editor.EditorPicker.Ray) for now — unifying the
 * two is a cleanup, not part of Issue 18.
 */
public record Ray(Vec3 origin, Vec3 direction) {

    public Ray {
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(direction, "direction");
        direction = direction.normalised();
    }

    /** The point {@code t} metres along the ray. */
    public Vec3 pointAt(float t) {
        return origin.add(direction.multiply(t));
    }
}
