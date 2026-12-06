package editor;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import assets.AssetDatabase;
import assets.AssetRecord;
import scene.Entity;
import scene.MeshRenderer;
import scene.Scene;
import scene.Transform;
import scene.Vec3;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the content browser's data (Chapter 04 §4.4) —
 * folders, breadcrumb, visibility, usage counts. Fails if the
 * browser shows the wrong assets for a folder or a search.
 */
@Tag("unit")
public class ContentBrowserModelTest {

    private static AssetDatabase databaseWithAssets(Path root) throws Exception {
        Path texture = root.resolve("textures/brick.png");
        Files.createDirectories(texture.getParent());
        BufferedImage image = new BufferedImage(32, 32, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(Color.RED);
        graphics.fillRect(0, 0, 32, 32);
        graphics.dispose();
        ImageIO.write(image, "png", texture.toFile());
        Path material = root.resolve("materials/red.material.json");
        Files.createDirectories(material.getParent());
        Files.writeString(material, """
                {"format": "material", "formatVersion": 1, "name": "red",
                 "albedo": [1.0, 0.0, 0.0], "metallic": 0.0, "roughness": 0.9}
                """);
        Path blue = root.resolve("materials/blue.material.json");
        Files.writeString(blue, """
                {"format": "material", "formatVersion": 1, "name": "blue",
                 "albedo": [0.0, 0.0, 1.0], "metallic": 0.0, "roughness": 0.9}
                """);
        Path scene = root.resolve("scenes/room.scene.json");
        Files.createDirectories(scene.getParent());
        Files.writeString(scene, """
                {"format": "engine-scene", "formatVersion": 1, "name": "Room", "entities": []}
                """);
        return new AssetDatabase(root).load();
    }

    @Test
    void folderAndFileNameSplitIds(@TempDir Path temp) {
        assertEquals("textures", ContentBrowserModel.folderOf("textures/brick.png"));
        assertEquals("", ContentBrowserModel.folderOf("brick.png"));
        assertEquals("brick.png", ContentBrowserModel.fileNameOf("textures/brick.png"));
        assertEquals("brick.png", ContentBrowserModel.fileNameOf("brick.png"));
    }

    @Test
    void subfoldersAreTheTopLevelDirectories(@TempDir Path temp) throws Exception {
        AssetDatabase database = databaseWithAssets(temp);
        assertEquals(List.of("materials", "scenes", "textures"),
                ContentBrowserModel.subfolders(database, ""));
        assertEquals(List.of(), ContentBrowserModel.subfolders(database, "materials"));
    }

    @Test
    void breadcrumbBuildsThePath(@TempDir Path temp) {
        assertEquals(List.of(""), ContentBrowserModel.breadcrumb(""));
        assertEquals(List.of("", "textures"), ContentBrowserModel.breadcrumb("textures"));
        assertEquals(List.of("", "textures", "textures/brick"),
                ContentBrowserModel.breadcrumb("textures/brick"));
    }

    @Test
    void rootShowsTheWholeLibraryAndFoldersShowTheirOwnFiles(@TempDir Path temp) throws Exception {
        AssetDatabase database = databaseWithAssets(temp);
        List<AssetRecord> root = ContentBrowserModel.visible(database, "", "");
        assertEquals(4, root.size());
        List<String> materials = ContentBrowserModel.visible(database, "materials", "")
                .stream().map(AssetRecord::id).toList();
        assertEquals(List.of("materials/blue.material.json", "materials/red.material.json"), materials);
        List<String> textures = ContentBrowserModel.visible(database, "textures", "")
                .stream().map(AssetRecord::id).toList();
        assertEquals(List.of("textures/brick.png"), textures);
    }

    @Test
    void searchCoversNamesAndTypesAcrossFolders(@TempDir Path temp) throws Exception {
        AssetDatabase database = databaseWithAssets(temp);
        List<String> png = ContentBrowserModel.visible(database, "", "png")
                .stream().map(AssetRecord::id).toList();
        assertEquals(List.of("textures/brick.png"), png);
        List<String> materials = ContentBrowserModel.visible(database, "", "material")
                .stream().map(AssetRecord::id).toList();
        assertEquals(List.of("materials/blue.material.json", "materials/red.material.json"), materials);
        List<String> room = ContentBrowserModel.visible(database, "materials", "room")
                .stream().map(AssetRecord::id).toList();
        assertEquals(List.of("scenes/room.scene.json"), room);
    }

    @Test
    void usageCountCountsReferencingEntities(@TempDir Path temp) throws Exception {
        AssetDatabase database = databaseWithAssets(temp);
        Scene scene = new Scene("Usage");
        Entity first = scene.createEntity("One");
        scene.addComponent(first, new Transform(Vec3.ZERO, Vec3.ZERO, Vec3.ONE));
        scene.addComponent(first, new MeshRenderer("primitive:cube", "materials/red.material.json", true, 0));
        Entity second = scene.createEntity("Two");
        scene.addComponent(second, new Transform(Vec3.ZERO, Vec3.ZERO, Vec3.ONE));
        scene.addComponent(second, new MeshRenderer("primitive:cube", "materials/red.material.json", true, 0));
        assertEquals(2, ContentBrowserModel.usageCount(scene, "materials/red.material.json"));
        assertEquals(0, ContentBrowserModel.usageCount(scene, "materials/blue.material.json"));
        assertEquals(0, ContentBrowserModel.usageCount(scene, "textures/brick.png"));
    }
}
