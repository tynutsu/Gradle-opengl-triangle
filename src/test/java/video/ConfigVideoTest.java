package video;

import core.Config;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import video.VideoSettings.DisplayMode;
import video.VideoSettings.QualityPreset;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the video block in the merged config
 * (Chapter 07 §7.2, §7.6) and the VSync source of truth
 * (§7.5). No GL context.
 */
@Tag("unit")
public class ConfigVideoTest {

    @TempDir
    Path temp;

    private Path write(String name, String json) throws Exception {
        Path file = temp.resolve(name);
        Files.writeString(file, json);
        return file;
    }

    @Test
    void missingFilesMeanVideoDefaults() {
        Config config = Config.load(temp.resolve("engine.json"), temp.resolve("user-settings.json"));
        assertEquals(new VideoSettings(), config.videoSettings());
    }

    @Test
    void videoBlockFromTheUserFileWins() throws Exception {
        Path defaults = write("engine.json", "{\"windowWidth\": 1280}");
        Path user = write("user-settings.json",
                "{\"video\": {\"width\": 1920, \"height\": 1080, \"fpsCap\": 120, \"vsync\": false}}");
        Config config = Config.load(defaults, user);
        assertEquals(1920, config.videoSettings().width());
        assertEquals(1080, config.videoSettings().height());
        assertEquals(120, config.videoSettings().fpsCap());
        assertFalse(config.videoSettings().vsync());
    }

    @Test
    void vsyncReadsTheVideoBlockBeforeTheLegacyKey() throws Exception {
        Path defaults = write("engine.json", "{\"vsync\": true}");
        Path user = write("user-settings.json", "{\"video\": {\"vsync\": false}}");
        Config config = Config.load(defaults, user);
        assertFalse(config.vsync());
        assertFalse(config.videoSettings().vsync());
    }

    @Test
    void vsyncFallsBackToTheLegacyKeyWithoutAVideoBlock() throws Exception {
        Path defaults = write("engine.json", "{\"vsync\": false}");
        Path user = write("user-settings.json", "{}");
        Config config = Config.load(defaults, user);
        assertFalse(config.vsync());
        assertTrue(config.videoSettings().vsync());
    }

    @Test
    void outOfRangeVideoValuesClampWithDefaultsForTheRest() throws Exception {
        Path defaults = write("engine.json", "{}");
        Path user = write("user-settings.json",
                "{\"video\": {\"width\": -400, \"fpsCap\": 999, \"brightness\": 5.0}}");
        Config config = Config.load(defaults, user);
        assertEquals(1280, config.videoSettings().width());
        assertEquals(144, config.videoSettings().fpsCap());
        assertEquals(1.5f, config.videoSettings().brightness());
    }

    @Test
    void corruptUserFileMeansVideoDefaults() throws Exception {
        Path defaults = write("engine.json", "{}");
        Path user = write("user-settings.json", "{ this is not json");
        Config config = Config.load(defaults, user);
        assertEquals(new VideoSettings(), config.videoSettings());
    }

    @Test
    void ultraPresetFromTheUserFileReadsUltra() throws Exception {
        Path defaults = write("engine.json", "{}");
        Path user = write("user-settings.json", "{\"video\": {"
                + "\"width\": 2560, \"height\": 1440, \"vsync\": false, \"fpsCap\": 144,"
                + "\"msaaSamples\": 8, \"fxaa\": false, \"bloom\": true, \"shadows\": true,"
                + "\"shadowMapSize\": 4096, \"textureQuality\": \"anisotropy8x\","
                + "\"viewDistance\": 300, \"fogDensity\": 1.0, \"renderScale\": 1.0}}");
        Config config = Config.load(defaults, user);
        assertEquals(QualityPreset.ULTRA, config.videoSettings().computedPreset());
        assertEquals(DisplayMode.WINDOWED, config.videoSettings().displayMode());
    }
}
