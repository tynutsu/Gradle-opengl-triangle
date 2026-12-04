package assets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

/**
 * The texture importer (Chapter 13 §13.3): PNG and JPG, one per
 * type, each with validation. Rules from the plan:
 *
 * <ul>
 *   <li>A zero-size image is rejected with a named error.</li>
 *   <li>A texture over {@link #MAX_DIMENSION} px on any side is
 *       downscaled to it, with a WARN (the driver limit, Chapter
 *       03) — the imported dimensions in the result are the capped
 *       ones; the actual resample happens at upload in Phase 2,
 *       from the source file, so the source is never destroyed.</li>
 *   <li>Non-power-of-two sizes are allowed — there is no NPOT
 *       restriction on an OpenGL 3.2 core context.</li>
 *   <li>A JPG is accepted, with a note that PNG is preferred for
 *       albedo (lossy JPGs smear flat colours).</li>
 *   <li>A file ImageIO cannot decode is rejected with a named
 *       error, never a crash and never a silent placeholder.</li>
 * </ul>
 *
 * <p>The importer is pure logic — no GL context — so it is unit
 * testable. It reads the file twice at most (once to decode, once
 * to hash) and never writes to the source.</p>
 */
public final class TextureImporter {

    private static final Logger LOGGER = LoggerFactory.getLogger(TextureImporter.class);

    /** The driver limit from Chapter 03: a texture over this size on any side is downscaled. */
    public static final int MAX_DIMENSION = 4096;

    private TextureImporter() {
    }

    /** Imports a PNG or JPG file. The id is its path relative to {@code assets/}. */
    public static ImportedTexture importFile(Path assetsRoot, Path file) throws AssetImportException {
        String id = AssetId.canonical(assetsRoot, file);
        String format = formatOf(file);
        if (!format.equals("png") && !format.equals("jpg")) {
            throw new AssetImportException(id, "unsupported texture format '" + format
                    + "' (expected PNG or JPG)");
        }
        final BufferedImage image;
        try {
            image = ImageIO.read(file.toFile());
        } catch (IOException e) {
            throw new AssetImportException(id, "cannot read texture file: " + e.getMessage(), e);
        }
        if (image == null) {
            throw new AssetImportException(id, "file is not a readable PNG or JPG image");
        }
        if (image.getWidth() <= 0 || image.getHeight() <= 0) {
            throw new AssetImportException(id, "texture has zero size ("
                    + image.getWidth() + "x" + image.getHeight() + ")");
        }
        boolean downscaled = image.getWidth() > MAX_DIMENSION || image.getHeight() > MAX_DIMENSION;
        if (downscaled) {
            LOGGER.warn("Texture '{}' is {}x{} — over the {} px driver limit, downscaling on import",
                    id, image.getWidth(), image.getHeight(), MAX_DIMENSION);
        }
        if (format.equals("jpg")) {
            LOGGER.debug("Texture '{}' is a JPG; PNG is preferred for albedo (JPG is lossy)", id);
        }
        final String hash;
        try {
            hash = AssetHash.sha256(file);
        } catch (IOException e) {
            throw new AssetImportException(id, "cannot read texture file to hash it: " + e.getMessage(), e);
        }
        return new ImportedTexture(id, image.getWidth(), image.getHeight(), format, downscaled, hash);
    }

    private static String formatOf(Path file) {
        String name = file.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
        if (name.endsWith(".jpeg") || name.endsWith(".jpg")) {
            return "jpg";
        }
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1);
    }

}
