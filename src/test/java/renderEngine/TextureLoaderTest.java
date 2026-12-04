package renderEngine;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit layer: texture loading — the magenta checkerboard
 * fallback and the vertical flip. No GL context; the loader
 * only produces pixels.
 */
@Tag("unit")
class TextureLoaderTest {

    @TempDir
    Path temp;

    @Test
    void magentaCheckerboardIs64x64With8PixelCells() {
        TextureLoader.LoadedTexture checkerboard = TextureLoader.magentaCheckerboard();
        assertEquals(64, checkerboard.width());
        assertEquals(64, checkerboard.height());
        assertEquals(64 * 64 * 4, checkerboard.rgba().remaining());
        // Cell (0, 0) is magenta; cell (1, 0) is black; cell (0, 1)
        // is black; cell (1, 1) is magenta. Rows are stored
        // bottom-up, so row 0 of the buffer is the bottom of the
        // image — the pattern is symmetric, so that does not
        // matter here.
        assertPixel(checkerboard, 4, 4, 255, 0, 255, 255);
        assertPixel(checkerboard, 12, 4, 0, 0, 0, 255);
        assertPixel(checkerboard, 4, 12, 0, 0, 0, 255);
        assertPixel(checkerboard, 12, 12, 255, 0, 255, 255);
    }

    @Test
    void loadedImageIsFlippedVerticallyForOpenGl() throws Exception {
        // A 2x1 image: red on the left of the top row, green on
        // the right; blue on the left of the bottom row, white on
        // the right. After the flip, row 0 of the buffer (the
        // bottom row for OpenGL) must be the image's bottom row.
        BufferedImage image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
        image.setRGB(0, 0, (255 << 16));
        image.setRGB(1, 0, (0 << 16) | (255 << 8));
        image.setRGB(0, 1, 255);
        image.setRGB(1, 1, (255 << 16) | (255 << 8) | 255);
        Path file = temp.resolve("flip.png");
        ImageIO.write(image, "png", file.toFile());

        TextureLoader.LoadedTexture loaded = TextureLoader.load(file);
        assertEquals(2, loaded.width());
        assertEquals(2, loaded.height());
        // Buffer row 0 (bottom): blue, white.
        assertPixel(loaded, 0, 0, 0, 0, 255, 255);
        assertPixel(loaded, 1, 0, 255, 255, 255, 255);
        // Buffer row 1 (top): red, green.
        assertPixel(loaded, 0, 1, 255, 0, 0, 255);
        assertPixel(loaded, 1, 1, 0, 255, 0, 255);
    }

    @Test
    void unrecognisedFileThrows() throws Exception {
        Path file = temp.resolve("not-an-image.png");
        Files.writeString(file, "this is not a png");
        assertThrows(java.io.IOException.class, () -> TextureLoader.load(file));
    }

    private void assertPixel(TextureLoader.LoadedTexture texture, int x, int y,
                             int r, int g, int b, int a) {
        int offset = (y * texture.width() + x) * 4;
        assertEquals(r, texture.rgba().get(offset) & 0xFF, "red at (" + x + ", " + y + ")");
        assertEquals(g, texture.rgba().get(offset + 1) & 0xFF, "green at (" + x + ", " + y + ")");
        assertEquals(b, texture.rgba().get(offset + 2) & 0xFF, "blue at (" + x + ", " + y + ")");
        assertEquals(a, texture.rgba().get(offset + 3) & 0xFF, "alpha at (" + x + ", " + y + ")");
    }
}
