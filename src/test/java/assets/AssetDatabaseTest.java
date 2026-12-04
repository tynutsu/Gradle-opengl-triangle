package assets;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the asset database (Chapter 13 §13.2). All files live
 * in a temporary directory. Fails if a scan misses a file, if a
 * deleted database does not rebuild, if a rename leaves a stale
 * reference behind, or if undo does not restore the previous state.
 * No GL context, no watcher — the watcher is covered by the
 * integration test.
 */
@Tag("unit")
public class AssetDatabaseTest {

    @TempDir
    Path temp;

    @Test
    void twentyMixedFilesAllAppearWithinFiveSeconds() throws Exception {
        for (int i = 0; i < 5; i++) {
            writePng("textures/tex" + i + ".png", 8, 8);
            writeJpg("textures/photo" + i + ".jpg", 8, 8);
            writeWav("audio/sfx/sound" + i + ".wav", 1, 8000, 8000);
        }
        write("scenes/level.scene.json", minimalScene("Level"));
        write("scenes/menu.scene.json", minimalScene("Menu"));
        write("scripts/boot.lua", "-- boot");
        write("scripts/enemy.lua", "-- enemy");
        write("materials/brick.material.json", "{\"albedoMap\": \"textures/tex0.png\"}");

        long started = System.currentTimeMillis();
        AssetDatabase database = new AssetDatabase(temp);
        database.rebuild();
        long elapsedMillis = System.currentTimeMillis() - started;

        assertEquals(20, database.size(), "All 20 mixed files must appear in the database");
        assertTrue(elapsedMillis < 5000, "A scan of 20 files must finish within 5 s, took " + elapsedMillis + " ms");
        assertEquals(AssetType.TEXTURE, database.get("textures/tex0.png").orElseThrow().assetType());
        assertEquals(AssetType.AUDIO, database.get("audio/sfx/sound0.wav").orElseThrow().assetType());
        assertEquals(AssetType.SCENE, database.get("scenes/level.scene.json").orElseThrow().assetType());
        assertEquals(AssetType.SCRIPT, database.get("scripts/boot.lua").orElseThrow().assetType());
        assertEquals(AssetType.MATERIAL, database.get("materials/brick.material.json").orElseThrow().assetType());
        assertTrue(database.missingReferences().isEmpty(), "Nothing is missing in this set");
    }

    @Test
    void deletingTheDatabaseRebuildsItAndTheSceneStillLoads() throws Exception {
        writePng("textures/brick.png", 8, 8);
        write("scenes/level.scene.json", minimalScene("Level"));
        AssetDatabase database = new AssetDatabase(temp);
        database.rebuild();
        assertEquals(2, database.size());

        Files.delete(temp.resolve(AssetDatabase.DB_FILE_NAME));
        AssetDatabase rebuilt = new AssetDatabase(temp);
        rebuilt.load();
        assertEquals(2, rebuilt.size(), "Deleting the database must be safe — it rebuilds on next start");
        assertTrue(rebuilt.contains("scenes/level.scene.json"), "The scene still loads after a rebuild");
        assertTrue(Files.exists(temp.resolve(AssetDatabase.DB_FILE_NAME)), "The rebuild saves the database");
    }

    @Test
    void saveLoadSaveIsDeterministic() throws Exception {
        writePng("textures/brick.png", 8, 8);
        writeWav("audio/sfx/click.wav", 1, 8000, 8000);
        AssetDatabase database = new AssetDatabase(temp);
        database.rebuild();
        String first = Files.readString(temp.resolve(AssetDatabase.DB_FILE_NAME));
        database.save();
        assertEquals(first, Files.readString(temp.resolve(AssetDatabase.DB_FILE_NAME)),
                "Saving an unchanged database must produce identical bytes");
        assertFalse(Files.exists(temp.resolve(AssetDatabase.DB_FILE_NAME + ".tmp")),
                "No temporary file may be left behind by a save");
    }

    @Test
    void corruptDatabaseFileRebuildsInsteadOfCrashing() throws Exception {
        writePng("textures/brick.png", 8, 8);
        Files.writeString(temp.resolve(AssetDatabase.DB_FILE_NAME), "{ this is not json");
        AssetDatabase database = new AssetDatabase(temp);
        database.load();
        assertEquals(1, database.size(), "A corrupt database is rebuilt by scanning");
    }

    @Test
    void missingReferencesAreReportedByAsset() throws Exception {
        write("scenes/level.scene.json",
                "{\"format\": \"engine-scene\", \"formatVersion\": 1, \"name\": \"Level\", \"entities\": ["
                        + "{\"id\": 1, \"name\": \"Wall\", \"components\": {"
                        + "\"MeshRenderer\": {\"mesh\": \"primitive:triangle\", "
                        + "\"material\": \"materials/gone.material.json\"}}}]}");
        AssetDatabase database = new AssetDatabase(temp);
        database.rebuild();
        Map<String, List<String>> missing = database.missingReferences();
        assertEquals(List.of("materials/gone.material.json"), missing.get("scenes/level.scene.json"),
                "The missing material must be reported against the scene that references it");
        assertFalse(missing.containsKey("scenes/level.scene.json") && missing.get("scenes/level.scene.json")
                .contains("primitive:triangle"), "Built-in ids are never reported missing");
    }

    @Test
    void renameRewritesSceneAndMaterialReferences() throws Exception {
        writePng("textures/brick.png", 8, 8);
        write("scenes/level.scene.json",
                "{\"format\": \"engine-scene\", \"formatVersion\": 1, \"name\": \"Level\", \"entities\": ["
                        + "{\"id\": 1, \"name\": \"Wall\", \"components\": {"
                        + "\"MeshRenderer\": {\"mesh\": \"primitive:triangle\", "
                        + "\"material\": \"materials/brick.material.json\"}}}]}");
        write("materials/brick.material.json", "{\"albedoMap\": \"textures/brick.png\"}");
        AssetDatabase database = new AssetDatabase(temp);
        database.rebuild();

        database.rename("textures/brick.png", "textures/wall.png");

        assertTrue(Files.exists(temp.resolve("textures/wall.png")));
        assertFalse(Files.exists(temp.resolve("textures/brick.png")));
        assertTrue(database.contains("textures/wall.png"));
        assertFalse(database.contains("textures/brick.png"));
        String material = Files.readString(temp.resolve("materials/brick.material.json"));
        assertTrue(material.contains("textures/wall.png"), "The material must point at the new id");
        assertFalse(material.contains("textures/brick.png"), "The old id must appear nowhere");
        assertTrue(database.missingReferences().isEmpty(), "No reference may be left dangling by a rename");
    }

    @Test
    void renameUndoRestoresFilesDatabaseAndReferences() throws Exception {
        writePng("textures/brick.png", 8, 8);
        write("materials/brick.material.json", "{\"albedoMap\": \"textures/brick.png\"}");
        AssetDatabase database = new AssetDatabase(temp);
        database.rebuild();
        String materialBefore = Files.readString(temp.resolve("materials/brick.material.json"));

        database.rename("textures/brick.png", "textures/wall.png");
        assertTrue(database.undo(), "A rename must be undoable");

        assertTrue(Files.exists(temp.resolve("textures/brick.png")));
        assertFalse(Files.exists(temp.resolve("textures/wall.png")));
        assertTrue(database.contains("textures/brick.png"));
        assertEquals(materialBefore, Files.readString(temp.resolve("materials/brick.material.json")),
                "Undo must restore the referencing file byte for byte");
        assertFalse(database.canUndo(), "One undo consumes the one rename");
        assertFalse(database.undo(), "A second undo has nothing to undo");
    }

    @Test
    void renameToAnExistingIdFailsAndChangesNothing() throws Exception {
        writePng("textures/brick.png", 8, 8);
        writePng("textures/wall.png", 8, 8);
        AssetDatabase database = new AssetDatabase(temp);
        database.rebuild();

        assertThrows(IllegalArgumentException.class,
                () -> database.rename("textures/brick.png", "textures/wall.png"));
        assertTrue(database.contains("textures/brick.png"));
        assertTrue(database.contains("textures/wall.png"));
        assertTrue(database.missingReferences().isEmpty());
    }

    @Test
    void renameAcrossTypesFails() throws Exception {
        writePng("textures/brick.png", 8, 8);
        AssetDatabase database = new AssetDatabase(temp);
        database.rebuild();
        assertThrows(IllegalArgumentException.class,
                () -> database.rename("textures/brick.png", "textures/brick.wav"));
        assertTrue(database.contains("textures/brick.png"), "A failed rename changes nothing");
    }

    @Test
    void invalidTextureIsRecordedNotHidden() throws Exception {
        Path broken = temp.resolve("textures/broken.png");
        Files.createDirectories(broken.getParent());
        Files.writeString(broken, "not a png");
        AssetDatabase database = new AssetDatabase(temp);
        database.rebuild();
        AssetRecord record = database.get("textures/broken.png").orElseThrow();
        assertFalse(record.valid(), "A corrupt texture is recorded as invalid");
        assertNotEquals(null, record.error());
        assertTrue(record.error().contains("textures/broken.png"));
    }

    @Test
    void thumbnailsAndHiddenFilesAreIgnored() throws Exception {
        writePng("textures/brick.png", 8, 8);
        writePng(".thumbnails/brick.png", 8, 8);
        write("notes.txt", "not an asset");
        Files.createDirectories(temp.resolve(".hidden"));
        writePng(".hidden/secret.png", 8, 8);
        AssetDatabase database = new AssetDatabase(temp);
        database.rebuild();
        assertTrue(database.contains("textures/brick.png"));
        assertTrue(database.contains("notes.txt"), "An unknown extension is still an asset of type OTHER");
        assertFalse(database.contains(".thumbnails/brick.png"), "Thumbnails must not be re-imported");
        assertFalse(database.contains(".hidden/secret.png"), "Hidden files are ignored");
    }

    private String minimalScene(String name) {
        return "{\"format\": \"engine-scene\", \"formatVersion\": 1, \"name\": \"" + name
                + "\", \"entities\": []}";
    }

    private Path write(String relative, String content) throws Exception {
        Path file = temp.resolve(relative);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
        return file;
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
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "jpg", file.toFile());
        return file;
    }

    private Path writeWav(String relative, int channels, int sampleRate, int frames) throws Exception {
        Path file = temp.resolve(relative);
        Files.createDirectories(file.getParent());
        AudioFormat format = new AudioFormat(sampleRate, 16, channels, true, false);
        byte[] samples = new byte[frames * channels * 2];
        try (AudioInputStream stream = new AudioInputStream(
                new ByteArrayInputStream(samples), format, frames)) {
            AudioSystem.write(stream, AudioFileFormat.Type.WAVE, file.toFile());
        }
        return file;
    }
}
