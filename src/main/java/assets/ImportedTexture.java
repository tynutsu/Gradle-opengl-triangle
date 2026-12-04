package assets;

/**
 * The imported form of a texture (Chapter 13 §13.3): what the
 * importer validated and measured. The GPU texture itself does not
 * exist yet — uploading to the GPU, generating mipmaps and the
 * magenta placeholder for a failed texture arrive with the renderer
 * in Phase 2, which is also when this record gains a GPU handle.
 * Until then the record is the import result: dimensions, format,
 * and whether the source was downscaled.
 */
public record ImportedTexture(
        String id,
        int width,
        int height,
        String format,
        boolean downscaled,
        String sha256) {

    /** The width the engine will use: the source width, capped at the driver limit. */
    public int importedWidth() {
        return Math.min(width, TextureImporter.MAX_DIMENSION);
    }

    /** The height the engine will use, scaled with the width when the source was downscaled. */
    public int importedHeight() {
        if (!downscaled) {
            return height;
        }
        return Math.max(1, (int) Math.round((double) height * TextureImporter.MAX_DIMENSION / width));
    }
}
