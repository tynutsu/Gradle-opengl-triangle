package editor;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: thumbnail generation (Chapter 04 §4.4). The
 * re-import loop check is integration: it starts a real watcher
 * and asserts a thumbnail write produces no event, while a real
 * asset change does.
 */
@Tag("unit")
public class ThumbnailCacheTest {

    private static Path writePng(Path path, int width, int height, Color colour) throws Exception {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(colour);
        graphics.fillRect(0, 0, width, height);
        graphics.dispose();
        Files.createDirectories(path.getParent());
        ImageIO.write(image, "png", path.toFile());
        return path;
    }

    @Test
    void textureThumbnailIsADownscaledSquare(@TempDir Path temp) throws Exception {
        Path texture = temp.resolve("textures/brick.png");
        writePng(texture, 256, 128, Color.RED);
        ThumbnailCache cache = new ThumbnailCache(temp);
        Path thumbnail = cache.ensure("textures/brick.png");
        assertTrue(Files.exists(thumbnail));
        BufferedImage image = ImageIO.read(thumbnail.toFile());
        assertEquals(ThumbnailCache.THUMBNAIL_SIZE, image.getWidth());
        assertEquals(ThumbnailCache.THUMBNAIL_SIZE, image.getHeight());
        assertTrue(cache.isFresh("textures/brick.png"));
    }

    @Test
    void nonTextureThumbnailIsAPlaceholder(@TempDir Path temp) throws Exception {
        Path material = temp.resolve("materials/red.material.json");
        Files.createDirectories(material.getParent());
        Files.writeString(material, "{\"format\": \"material\"}");
        ThumbnailCache cache = new ThumbnailCache(temp);
        Path thumbnail = cache.ensure("materials/red.material.json");
        assertTrue(Files.exists(thumbnail));
        BufferedImage image = ImageIO.read(thumbnail.toFile());
        assertEquals(ThumbnailCache.THUMBNAIL_SIZE, image.getWidth());
        assertEquals(ThumbnailCache.THUMBNAIL_SIZE, image.getHeight());
    }

    @Test
    void staleThumbnailIsRegenerated(@TempDir Path temp) throws Exception {
        Path texture = temp.resolve("textures/brick.png");
        writePng(texture, 64, 64, Color.BLUE);
        ThumbnailCache cache = new ThumbnailCache(temp);
        cache.ensure("textures/brick.png");
        assertTrue(cache.isFresh("textures/brick.png"));
        // The source changes after the thumbnail: it is stale.
        // A real rewrite moves its mtime forward (never set it
        // into the future — no regeneration could then be fresh).
        Thread.sleep(20);
        writePng(texture, 64, 64, Color.RED);
        assertFalse(cache.isFresh("textures/brick.png"));
        cache.ensure("textures/brick.png");
        assertTrue(cache.isFresh("textures/brick.png"));
    }

    @Test
    void missingSourceThrows(@TempDir Path temp) {
        ThumbnailCache cache = new ThumbnailCache(temp);
        assertThrows(java.io.IOException.class, () -> cache.ensure("textures/gone.png"));
    }

    @Test
    void thumbnailPathIsStable(@TempDir Path temp) {
        ThumbnailCache cache = new ThumbnailCache(temp);
        assertEquals(temp.resolve(".thumbnails").resolve("textures_brick.png.png"),
                cache.thumbnailPathFor("textures/brick.png"));
    }
}
