package assets;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the texture importer (Chapter 13 §13.3). Files are
 * generated in a temporary directory — no fixtures on disk. Fails
 * if a corrupt texture loads anyway, if a zero-size texture is
 * accepted, or if an oversized texture is not flagged as
 * downscaled.
 */
@Tag("unit")
public class TextureImporterTest {

    @TempDir
    Path temp;

    @Test
    void validPngImportsWithDimensionsAndHash() throws Exception {
        Path file = writePng("textures/brick.png", 64, 32);
        ImportedTexture imported = TextureImporter.importFile(temp, file);
        assertEquals("textures/brick.png", imported.id());
        assertEquals(64, imported.width());
        assertEquals(32, imported.height());
        assertEquals("png", imported.format());
        assertFalse(imported.downscaled());
        assertEquals(64, imported.importedWidth());
        assertEquals(32, imported.importedHeight());
        assertEquals(64, imported.sha256().length(), "SHA-256 hex is 64 characters");
    }

    @Test
    void validJpgImports() throws Exception {
        Path file = writeJpg("textures/photo.jpg", 16, 16);
        ImportedTexture imported = TextureImporter.importFile(temp, file);
        assertEquals("jpg", imported.format());
        assertEquals(16, imported.width());
    }

    @Test
    void nonPowerOfTwoIsAllowed() throws Exception {
        Path file = writePng("textures/odd.png", 3, 5);
        ImportedTexture imported = TextureImporter.importFile(temp, file);
        assertEquals(3, imported.width());
        assertEquals(5, imported.height());
    }

    @Test
    void oversizedTextureIsDownscaledWithWarning() throws Exception {
        Path file = writePng("textures/huge.png", 5000, 10);
        ImportedTexture imported = TextureImporter.importFile(temp, file);
        assertTrue(imported.downscaled(), "A texture over 4096 px on a side must be downscaled");
        assertEquals(4096, imported.importedWidth());
        assertEquals(8, imported.importedHeight(), "Height scales with the width (10 * 4096 / 5000)");
    }

    @Test
    void corruptFileIsANamedError() throws Exception {
        Path file = temp.resolve("textures/broken.png");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "this is not a png");
        AssetImportException error = assertThrows(AssetImportException.class,
                () -> TextureImporter.importFile(temp, file));
        assertTrue(error.getMessage().contains("textures/broken.png"),
                "The error must name the file: " + error.getMessage());
        assertEquals("textures/broken.png", error.assetId());
    }

    @Test
    void emptyFileIsANamedError() throws Exception {
        Path file = temp.resolve("textures/empty.png");
        Files.createDirectories(file.getParent());
        Files.createFile(file);
        assertThrows(AssetImportException.class, () -> TextureImporter.importFile(temp, file));
    }

    @Test
    void wrongExtensionIsANamedError() throws Exception {
        Path file = writePng("textures/brick.gif", 8, 8);
        assertThrows(AssetImportException.class, () -> TextureImporter.importFile(temp, file));
    }

    private Path writePng(String relative, int width, int height) throws Exception {
        Path file = temp.resolve(relative);
        Files.createDirectories(file.getParent());
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB), "png", file.toFile());
        return file;
    }

    private Path writeJpg(String relative, int width, int height) throws Exception {
        Path file = temp.resolve(relative);
        Files.createDirectories(file.getParent());
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        ImageIO.write(image, "jpg", file.toFile());
        return file;
    }
}
