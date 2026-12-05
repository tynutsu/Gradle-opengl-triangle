package scene;

import java.util.Objects;

/** Exponential height-fog settings stored at scene level (Chapter 03 §3.3.3). */
public record Fog(float density, float heightFalloff, float baseHeight, Vec3 colour) {

    public Fog {
        if (!Float.isFinite(density) || density < 0) {
            throw new IllegalArgumentException("Fog density must be finite and non-negative");
        }
        if (!Float.isFinite(heightFalloff) || heightFalloff < 0) {
            throw new IllegalArgumentException("Fog height falloff must be finite and non-negative");
        }
        if (!Float.isFinite(baseHeight)) {
            throw new IllegalArgumentException("Fog base height must be finite");
        }
        Objects.requireNonNull(colour, "colour");
        if (!Float.isFinite(colour.x()) || !Float.isFinite(colour.y()) || !Float.isFinite(colour.z())
                || colour.x() < 0 || colour.y() < 0 || colour.z() < 0) {
            throw new IllegalArgumentException("Fog colour must be finite, non-negative linear RGB");
        }
    }
}
