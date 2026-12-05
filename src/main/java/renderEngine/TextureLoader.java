package renderEngine;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Path;

import javax.imageio.ImageIO;

/**
 * Loads texture pixels from disk (Chapter 03 §3.7). The pixels
 * are RGBA8, with the image flipped vertically — image files
 * store row 0 at the top, OpenGL expects row 0 at the bottom,
 * and without the flip every texture appears upside down.
 * The pixels are handed to the backend's
 * {@link core.render.RenderBackend#uploadTexture} as sRGB
 * (the backend uploads them as {@code SRGB8_ALPHA8}), so the
 * sRGB→linear decode happens in the sampler, not here.
 *
 * <p>A texture that cannot be read is not this class's problem:
 * the renderer substitutes the magenta checkerboard (see
 * {@link #magentaCheckerboard()}) and logs a WARN — the same
 * rule as a missing mesh or material. This class only throws
 * {@link IOException} and lets the caller decide.</p>
 */
public final class TextureLoader {

    /** The pixels of a loaded texture: width, height and RGBA8 bytes, row 0 at the bottom. */
    public record LoadedTexture(int width, int height, ByteBuffer rgba) {
    }

    private TextureLoader() {
    }

    /**
     * Loads an image file (PNG or JPEG) as RGBA8 pixels, flipped
     * vertically for OpenGL. The returned buffer is ready to
     * hand to the backend. Throws {@link IOException} when the
     * file cannot be read or is not a recognised image.
     */
    public static LoadedTexture load(Path file) throws IOException {
        BufferedImage image = ImageIO.read(file.toFile());
        if (image == null) {
            throw new IOException("Not a recognised image file: " + file);
        }
        int width = image.getWidth();
        int height = image.getHeight();
        ByteBuffer pixels = ByteBuffer.allocateDirect(width * height * 4);
        // Row 0 at the bottom: read the image bottom-up.
        for (int y = height - 1; y >= 0; y--) {
            for (int x = 0; x < width; x++) {
                int argb = image.getRGB(x, y);
                pixels.put((byte) ((argb >> 16) & 0xFF));
                pixels.put((byte) ((argb >> 8) & 0xFF));
                pixels.put((byte) (argb & 0xFF));
                pixels.put((byte) ((argb >> 24) & 0xFF));
            }
        }
        pixels.flip();
        return new LoadedTexture(width, height, pixels);
    }

    /**
     * The missing-texture fallback: a 64x64 magenta-and-black
     * checkerboard, 8x8 cells of 8 pixels (Chapter 03 §3.7).
     * Generated in code, never a file — a missing texture must
     * not depend on another file existing. A surface drawn with
     * this texture is unmistakably a mistake, and the checker
     * pattern also shows the UV orientation, which plain magenta
     * would not.
     */
    public static LoadedTexture magentaCheckerboard() {
        int size = 64;
        int cell = 8;
        ByteBuffer pixels = ByteBuffer.allocateDirect(size * size * 4);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                boolean magenta = ((x / cell) + (y / cell)) % 2 == 0;
                if (magenta) {
                    pixels.put((byte) 255).put((byte) 0).put((byte) 255).put((byte) 255);
                } else {
                    pixels.put((byte) 0).put((byte) 0).put((byte) 0).put((byte) 255);
                }
            }
        }
        pixels.flip();
        return new LoadedTexture(size, size, pixels);
    }
}
