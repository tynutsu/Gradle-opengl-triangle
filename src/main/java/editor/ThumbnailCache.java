package editor;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import javax.imageio.ImageIO;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import assets.AssetType;

/**
 * Content-browser thumbnails (Chapter 04 §4.4): one 128×128 PNG
 * per asset in {@code assets/.thumbnails/}, regenerated when the
 * source changes. Textures are downscaled from the source image;
 * anything else gets a coloured placeholder for its type, so the
 * grid still shows what kind of asset a card is.
 *
 * <p>The watcher already ignores {@code .thumbnails/} (Chapter
 * 13, {@code AssetWatcher}), so writing a thumbnail never
 * triggers a re-import — the loop the plan warns about cannot
 * happen. Thumbnails are plain files under the assets root, so a
 * stale one is just deleted and regenerated.
 */
public final class ThumbnailCache {

    private static final Logger LOGGER = LoggerFactory.getLogger(ThumbnailCache.class);

    /** Thumbnails are 128×128 (Chapter 04 §4.4). */
    public static final int THUMBNAIL_SIZE = 128;

    /** The directory under the assets root that holds thumbnails. */
    public static final String THUMBNAILS_DIR_NAME = ".thumbnails";

    private final Path assetsRoot;

    public ThumbnailCache(Path assetsRoot) {
        this.assetsRoot = assetsRoot;
    }

    /** The thumbnail file for an asset id (slashes become underscores). */
    public Path thumbnailPathFor(String assetId) {
        String safe = assetId.replace('/', '_').replace('\\', '_');
        return assetsRoot.resolve(THUMBNAILS_DIR_NAME).resolve(safe + ".png");
    }

    /**
     * True when a thumbnail exists and is at least as new as its
     * source — the freshness check that decides whether to
     * regenerate. A missing source is never fresh.
     */
    public boolean isFresh(String assetId) {
        Path source = assetsRoot.resolve(assetId);
        Path thumbnail = thumbnailPathFor(assetId);
        try {
            return Files.exists(source) && Files.exists(thumbnail)
                    && Files.getLastModifiedTime(thumbnail).toMillis()
                            >= Files.getLastModifiedTime(source).toMillis();
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * Returns the thumbnail for an asset, generating it first
     * when it is missing or stale. Throws when the source file
     * does not exist.
     */
    public Path ensure(String assetId) throws IOException {
        Path source = assetsRoot.resolve(assetId);
        if (!Files.exists(source)) {
            throw new IOException("Cannot thumbnail '" + assetId + "': the source file does not exist");
        }
        Path thumbnail = thumbnailPathFor(assetId);
        if (!isFresh(assetId)) {
            generate(assetId, source, thumbnail);
        }
        return thumbnail;
    }

    /** Regenerates a thumbnail unconditionally. */
    public void regenerate(String assetId) throws IOException {
        Path source = assetsRoot.resolve(assetId);
        if (!Files.exists(source)) {
            throw new IOException("Cannot thumbnail '" + assetId + "': the source file does not exist");
        }
        generate(assetId, source, thumbnailPathFor(assetId));
    }

    private void generate(String assetId, Path source, Path thumbnail) throws IOException {
        Files.createDirectories(thumbnail.getParent());
        BufferedImage image;
        AssetType type = AssetType.forFile(source);
        if (type == AssetType.TEXTURE) {
            image = downscale(source);
        } else {
            image = placeholder(type);
        }
        if (image == null) {
            image = placeholder(type);
        }
        ImageIO.write(image, "png", thumbnail.toFile());
        LOGGER.debug("Thumbnail for '{}' written to {}", assetId, thumbnail);
    }

    /** The source image scaled into a 128×128 square, letterboxed on a dark background. */
    private static BufferedImage downscale(Path source) throws IOException {
        BufferedImage original = ImageIO.read(source.toFile());
        if (original == null) {
            return null;
        }
        BufferedImage square = new BufferedImage(THUMBNAIL_SIZE, THUMBNAIL_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = square.createGraphics();
        try {
            graphics.setColor(new Color(0x1E2026));
            graphics.fillRect(0, 0, THUMBNAIL_SIZE, THUMBNAIL_SIZE);
            double scale = Math.min((double) THUMBNAIL_SIZE / original.getWidth(),
                    (double) THUMBNAIL_SIZE / original.getHeight());
            int width = Math.max(1, (int) Math.round(original.getWidth() * scale));
            int height = Math.max(1, (int) Math.round(original.getHeight() * scale));
            graphics.drawImage(original, (THUMBNAIL_SIZE - width) / 2, (THUMBNAIL_SIZE - height) / 2,
                    width, height, null);
        } finally {
            graphics.dispose();
        }
        return square;
    }

    /** A solid placeholder in the type's colour, with a darker inner square. */
    private static BufferedImage placeholder(AssetType type) {
        int colour = placeholderColour(type);
        BufferedImage image = new BufferedImage(THUMBNAIL_SIZE, THUMBNAIL_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setColor(new Color(colour));
            graphics.fillRect(0, 0, THUMBNAIL_SIZE, THUMBNAIL_SIZE);
            graphics.setColor(new Color(0xFF1E2026));
            graphics.fillRect(16, 16, THUMBNAIL_SIZE - 32, THUMBNAIL_SIZE - 32);
            graphics.setColor(new Color(colour));
            graphics.fillRect(28, 28, THUMBNAIL_SIZE - 56, THUMBNAIL_SIZE - 56);
        } finally {
            graphics.dispose();
        }
        return image;
    }

    /** The placeholder colour for a type, for tests. */
    static int placeholderColour(AssetType type) {
        return switch (type) {
            case TEXTURE -> 0xFF5A8AC6;
            case MATERIAL -> 0xFF9C6BD8;
            case SCENE -> 0xFF4CAF50;
            case AUDIO -> 0xFFFF9800;
            case MESH -> 0xFF9E9E9E;
            case FONT -> 0xFF00BCD4;
            case SCRIPT -> 0xFFFFEB3B;
            case OTHER -> 0xFF616161;
        };
    }
}
