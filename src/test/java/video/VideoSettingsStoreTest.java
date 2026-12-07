package video;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import video.VideoSettings.DisplayMode;
import video.VideoSettings.QualityPreset;
import video.VideoSettings.TextureQuality;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: persistence, validation and the display-mode
 * safety net (Chapter 07 §7.4, §7.6). No GL context.
 */
@Tag("unit")
public class VideoSettingsStoreTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Test
    void missingFileLoadsDefaults(@TempDir Path temp) {
        VideoSettings settings = VideoSettingsStore.load(temp.resolve("user-settings.json"));
        assertEquals(new VideoSettings(), settings);
    }

    @Test
    void saveAndLoadRoundTripPreservesEveryField(@TempDir Path temp) throws IOException {
        Path file = temp.resolve("user-settings.json");
        VideoSettings saved = new VideoSettings();
        saved.applyPreset(QualityPreset.ULTRA);
        saved.setDisplayMode(DisplayMode.BORDERLESS);
        saved.setBrightness(1.3f);
        saved.setFieldOfView(90.0f);
        saved.setRenderScale(0.75f);
        VideoSettingsStore.save(file, saved);

        VideoSettings loaded = VideoSettingsStore.load(file);
        assertEquals(saved, loaded);
        assertEquals(DisplayMode.BORDERLESS, loaded.displayMode());
        assertEquals(1.3f, loaded.brightness());
        assertEquals(90.0f, loaded.fieldOfView());
        assertEquals(0.75f, loaded.renderScale());
        // Brightness, FOV and render scale are not ULTRA's
        // table values, so the mix reads CUSTOM — the preset
        // is a summary of the values, not a stored label.
        assertEquals(QualityPreset.CUSTOM, loaded.computedPreset());
    }

    @Test
    void savePreservesOtherKeysAndWritesTheVersion(@TempDir Path temp) throws IOException {
        Path file = temp.resolve("user-settings.json");
        ObjectNode root = MAPPER.createObjectNode();
        ObjectNode audio = MAPPER.createObjectNode();
        audio.put("master", 0.5);
        root.set("audio", audio);
        Files.writeString(file, MAPPER.writeValueAsString(root));

        VideoSettingsStore.save(file, new VideoSettings());

        ObjectNode reloaded = (ObjectNode) MAPPER.readTree(file.toFile());
        assertEquals(0.5, reloaded.get("audio").get("master").asDouble());
        assertEquals(1, reloaded.get("settingsVersion").asInt());
        assertTrue(reloaded.has("video"));
    }

    @Test
    void corruptFileLoadsDefaults(@TempDir Path temp) throws IOException {
        Path file = temp.resolve("user-settings.json");
        Files.writeString(file, "{ this is not json");
        assertEquals(new VideoSettings(), VideoSettingsStore.load(file));
    }

    @Test
    void truncatedFileLoadsDefaults(@TempDir Path temp) throws IOException {
        Path file = temp.resolve("user-settings.json");
        Files.writeString(file, "{\"video\": {\"width\": 1920, ");
        assertEquals(new VideoSettings(), VideoSettingsStore.load(file));
    }

    @Test
    void wrongTypedValueFallsTheWholeSectionBackToDefaults(@TempDir Path temp) throws IOException {
        Path file = temp.resolve("user-settings.json");
        ObjectNode root = MAPPER.createObjectNode();
        ObjectNode video = MAPPER.createObjectNode();
        video.put("width", 1920);
        video.put("fpsCap", "sixty");
        root.set("video", video);
        Files.writeString(file, MAPPER.writeValueAsString(root));

        // The width is fine but the section cannot be trusted
        // as a whole (§7.6): defaults, not a half-applied mix.
        assertEquals(new VideoSettings(), VideoSettingsStore.load(file));
    }

    @Test
    void outOfRangeValuesClamp(@TempDir Path temp) throws IOException {
        Path file = temp.resolve("user-settings.json");
        ObjectNode root = MAPPER.createObjectNode();
        ObjectNode video = MAPPER.createObjectNode();
        video.put("width", -400);
        video.put("fpsCap", 999);
        video.put("brightness", 5.0);
        video.put("fieldOfView", 200.0);
        root.set("video", video);
        Files.writeString(file, MAPPER.writeValueAsString(root));

        VideoSettings loaded = VideoSettingsStore.load(file);
        assertEquals(1280, loaded.width());
        assertEquals(144, loaded.fpsCap());
        assertEquals(1.5f, loaded.brightness());
        assertEquals(110.0f, loaded.fieldOfView());
    }

    @Test
    void unknownKeysAreIgnored(@TempDir Path temp) throws IOException {
        Path file = temp.resolve("user-settings.json");
        ObjectNode root = MAPPER.createObjectNode();
        ObjectNode video = MAPPER.createObjectNode();
        video.put("width", 1920);
        video.put("rayTracing", true);
        root.set("video", video);
        Files.writeString(file, MAPPER.writeValueAsString(root));

        VideoSettings loaded = VideoSettingsStore.load(file);
        assertEquals(1920, loaded.width());
    }

    @Test
    void newerVersionLoadsWhatItRecognises(@TempDir Path temp) throws IOException {
        Path file = temp.resolve("user-settings.json");
        ObjectNode root = MAPPER.createObjectNode();
        root.put("settingsVersion", 99);
        ObjectNode video = MAPPER.createObjectNode();
        video.put("fpsCap", 120);
        root.set("video", video);
        Files.writeString(file, MAPPER.writeValueAsString(root));

        VideoSettings loaded = VideoSettingsStore.load(file);
        assertEquals(120, loaded.fpsCap());
        assertEquals(1280, loaded.width());
    }

    @Test
    void saveBumpsTheVersionToCurrent(@TempDir Path temp) throws IOException {
        Path file = temp.resolve("user-settings.json");
        ObjectNode root = MAPPER.createObjectNode();
        root.put("settingsVersion", 99);
        Files.writeString(file, MAPPER.writeValueAsString(root));

        VideoSettingsStore.save(file, new VideoSettings());

        ObjectNode reloaded = (ObjectNode) MAPPER.readTree(file.toFile());
        assertEquals(VideoSettingsStore.CURRENT_VERSION, reloaded.get("settingsVersion").asInt());
    }

    @Test
    void displayModeConfirmedDefaultsToTrue(@TempDir Path temp) throws IOException {
        Path file = temp.resolve("user-settings.json");
        VideoSettingsStore.save(file, new VideoSettings());
        assertTrue(VideoSettingsStore.isDisplayModeConfirmed(file));
    }

    @Test
    void unconfirmedBackupRestoresOnNextStart(@TempDir Path temp) throws IOException {
        Path file = temp.resolve("user-settings.json");
        VideoSettings before = new VideoSettings();
        before.setWidth(1280);
        VideoSettingsStore.save(file, before, true);
        // A display-mode change that was never confirmed.
        VideoSettingsStore.copyBackup(file);
        VideoSettings changed = new VideoSettings();
        changed.setWidth(1920);
        changed.setDisplayMode(DisplayMode.FULLSCREEN);
        VideoSettingsStore.save(file, changed, false);

        assertTrue(VideoSettingsStore.recoverUnconfirmedDisplayMode(file));

        VideoSettings restored = VideoSettingsStore.load(file);
        assertEquals(1280, restored.width());
        assertEquals(DisplayMode.WINDOWED, restored.displayMode());
        assertFalse(Files.exists(VideoSettingsStore.backupPath(file)));
    }

    @Test
    void confirmedChangeIsNotRestored(@TempDir Path temp) throws IOException {
        Path file = temp.resolve("user-settings.json");
        VideoSettingsStore.save(file, new VideoSettings(), true);
        VideoSettingsStore.copyBackup(file);
        VideoSettings changed = new VideoSettings();
        changed.setWidth(1920);
        VideoSettingsStore.save(file, changed, true);

        assertFalse(VideoSettingsStore.recoverUnconfirmedDisplayMode(file));
        assertEquals(1920, VideoSettingsStore.load(file).width());
    }

    @Test
    void noBackupMeansNothingToRestore(@TempDir Path temp) throws IOException {
        Path file = temp.resolve("user-settings.json");
        VideoSettingsStore.save(file, new VideoSettings(), false);
        assertFalse(VideoSettingsStore.recoverUnconfirmedDisplayMode(file));
    }

    @Test
    void textureQualityAndDisplayModeNamesRoundTrip(@TempDir Path temp) throws IOException {
        Path file = temp.resolve("user-settings.json");
        VideoSettings saved = new VideoSettings();
        saved.setTextureQuality(TextureQuality.ANISOTROPY_8X);
        saved.setDisplayMode(DisplayMode.FULLSCREEN);
        VideoSettingsStore.save(file, saved);
        VideoSettings loaded = VideoSettingsStore.load(file);
        assertEquals(TextureQuality.ANISOTROPY_8X, loaded.textureQuality());
        assertEquals(DisplayMode.FULLSCREEN, loaded.displayMode());
    }
}
