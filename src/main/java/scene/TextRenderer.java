package scene;

import java.util.Objects;

/** SDF text placed in the scene's local XY plane. */
public record TextRenderer(String text, float worldHeight, Vec3 colour,
                           boolean billboard, boolean visible, int layer) implements Component {

    public TextRenderer {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(colour, "colour");
        if (!Float.isFinite(worldHeight) || worldHeight <= 0.0f) {
            throw new IllegalArgumentException("Text worldHeight must be finite and greater than zero");
        }
        if (!Float.isFinite(colour.x()) || !Float.isFinite(colour.y()) || !Float.isFinite(colour.z())
                || colour.x() < 0.0f || colour.y() < 0.0f || colour.z() < 0.0f) {
            throw new IllegalArgumentException("Text colour must be finite and non-negative");
        }
    }
}
