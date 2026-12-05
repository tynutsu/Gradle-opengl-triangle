package renderEngine;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the material library — built-ins, file materials,
 * the magenta fallback, hot-reload and invalidation. No GL
 * context; the library only resolves data.
 */
@Tag("unit")
class MaterialLibraryTest {

    @TempDir
    Path temp;

    @Test
    void builtInsAreAlwaysAvailable() {
        MaterialLibrary library = new MaterialLibrary(temp);
        assertEquals(Material.WHITE, library.materialFor("material:white", "test"));
        assertEquals(Material.MAGENTA, library.materialFor("material:magenta", "test"));
    }

    @Test
    void fileMaterialLoadsAndCaches() throws Exception {
        Path assetsRoot = temp.resolve("assets");
        Files.createDirectories(assetsRoot.resolve("materials"));
        Files.writeString(assetsRoot.resolve("materials/steel.material.json"),
                """
                {"format": "material", "formatVersion": 1, "name": "steel",
                 "albedo": [0.56, 0.57, 0.58], "metallic": 0.9, "roughness": 0.35}
                """);
        MaterialLibrary library = new MaterialLibrary(assetsRoot);
        Material first = library.materialFor("materials/steel.material.json", "test");
        assertEquals("steel", first.name());
        assertEquals(0.9f, first.metallic(), 1e-5f);
        assertEquals(first, library.materialFor("materials/steel.material.json", "test"));
        assertTrue(library.cachedMaterialIds().contains("materials/steel.material.json"));
    }

    @Test
    void unknownMaterialFallsBackToMagenta() {
        MaterialLibrary library = new MaterialLibrary(temp);
        assertEquals(Material.MAGENTA, library.materialFor("materials/nope.material.json", "test"));
    }

    @Test
    void unparsableMaterialFallsBackToMagenta() throws Exception {
        Path assetsRoot = temp.resolve("assets");
        Files.createDirectories(assetsRoot.resolve("materials"));
        Files.writeString(assetsRoot.resolve("materials/broken.material.json"), "{not json");
        MaterialLibrary library = new MaterialLibrary(assetsRoot);
        assertEquals(Material.MAGENTA, library.materialFor("materials/broken.material.json", "test"));
    }

    @Test
    void reloadPicksUpAChangedFile() throws Exception {
        Path assetsRoot = temp.resolve("assets");
        Files.createDirectories(assetsRoot.resolve("materials"));
        Path file = assetsRoot.resolve("materials/changing.material.json");
        Files.writeString(file,
                """
                {"format": "material", "formatVersion": 1, "name": "changing", "metallic": 0.1}
                """);
        MaterialLibrary library = new MaterialLibrary(assetsRoot);
        assertEquals(0.1f, library.materialFor("materials/changing.material.json", "test").metallic(), 1e-5f);
        Files.writeString(file,
                """
                {"format": "material", "formatVersion": 1, "name": "changing", "metallic": 0.8}
                """);
        library.reload("materials/changing.material.json");
        assertEquals(0.8f, library.materialFor("materials/changing.material.json", "test").metallic(), 1e-5f);
    }

    @Test
    void failedReloadKeepsThePreviousVersion() throws Exception {
        Path assetsRoot = temp.resolve("assets");
        Files.createDirectories(assetsRoot.resolve("materials"));
        Path file = assetsRoot.resolve("materials/changing.material.json");
        Files.writeString(file,
                """
                {"format": "material", "formatVersion": 1, "name": "changing", "metallic": 0.1}
                """);
        MaterialLibrary library = new MaterialLibrary(assetsRoot);
        library.materialFor("materials/changing.material.json", "test");
        Files.writeString(file, "{not json");
        library.reload("materials/changing.material.json");
        assertEquals(0.1f, library.materialFor("materials/changing.material.json", "test").metallic(), 1e-5f);
    }

    @Test
    void invalidateDropsTheCachedCopy() throws Exception {
        Path assetsRoot = temp.resolve("assets");
        Files.createDirectories(assetsRoot.resolve("materials"));
        Path file = assetsRoot.resolve("materials/gone.material.json");
        Files.writeString(file,
                """
                {"format": "material", "formatVersion": 1, "name": "gone", "metallic": 0.1}
                """);
        MaterialLibrary library = new MaterialLibrary(assetsRoot);
        library.materialFor("materials/gone.material.json", "test");
        Files.delete(file);
        library.invalidate("materials/gone.material.json");
        assertEquals(Material.MAGENTA, library.materialFor("materials/gone.material.json", "test"));
    }
}
