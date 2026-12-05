package scene;

/** Unlit textured quad data; GPU resources remain owned by the renderer. */
public record SpriteRenderer(String textureAssetId, float pixelsPerUnit,
                             boolean billboard, boolean visible, int layer) implements Component {

    public SpriteRenderer {
        if (textureAssetId == null || textureAssetId.isBlank()) {
            throw new IllegalArgumentException("A sprite needs a non-blank texture asset id");
        }
        if (!Float.isFinite(pixelsPerUnit) || pixelsPerUnit <= 0.0f) {
            throw new IllegalArgumentException("Sprite pixelsPerUnit must be finite and greater than zero");
        }
    }
}
