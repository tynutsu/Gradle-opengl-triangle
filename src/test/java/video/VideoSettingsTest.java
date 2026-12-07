package video;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import renderEngine.PostProcessingSettings;
import video.VideoSettings.DisplayMode;
import video.VideoSettings.QualityPreset;
import video.VideoSettings.TextureQuality;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the preset table, clamping, CUSTOM detection
 * and the post-processing mapping (Chapter 07 §7.2–§7.3,
 * §7.10). No GL context.
 */
@Tag("unit")
public class VideoSettingsTest {

    @Test
    void defaultsAreMediumAt1280x720() {
        VideoSettings settings = new VideoSettings();
        assertEquals(1280, settings.width());
        assertEquals(720, settings.height());
        assertEquals(DisplayMode.WINDOWED, settings.displayMode());
        assertTrue(settings.vsync());
        assertEquals(60, settings.fpsCap());
        assertEquals(QualityPreset.MEDIUM, settings.computedPreset());
    }

    @Test
    void lowPresetSetsEveryFieldFromTheTable() {
        VideoSettings settings = new VideoSettings();
        settings.applyPreset(QualityPreset.LOW);
        assertEquals(1280, settings.width());
        assertEquals(720, settings.height());
        assertEquals(0.75f, settings.renderScale());
        assertFalse(settings.shadows());
        assertEquals(0, settings.msaaSamples());
        assertFalse(settings.fxaa());
        assertFalse(settings.bloom());
        assertEquals(0.5f, settings.fogDensity());
        assertEquals(TextureQuality.HALF, settings.textureQuality());
        assertEquals(60, settings.viewDistance());
        assertTrue(settings.vsync());
        assertEquals(30, settings.fpsCap());
        assertEquals(QualityPreset.LOW, settings.computedPreset());
    }

    @Test
    void mediumPresetSetsEveryFieldFromTheTable() {
        VideoSettings settings = new VideoSettings();
        settings.applyPreset(QualityPreset.MEDIUM);
        assertEquals(1920, settings.width());
        assertEquals(1080, settings.height());
        assertEquals(1.0f, settings.renderScale());
        assertTrue(settings.shadows());
        assertEquals(1024, settings.shadowMapSize());
        assertEquals(0, settings.msaaSamples());
        assertTrue(settings.fxaa());
        assertTrue(settings.bloom());
        assertEquals(1.0f, settings.fogDensity());
        assertEquals(TextureQuality.FULL, settings.textureQuality());
        assertEquals(120, settings.viewDistance());
        assertTrue(settings.vsync());
        assertEquals(60, settings.fpsCap());
        assertEquals(QualityPreset.MEDIUM, settings.computedPreset());
    }

    @Test
    void highPresetSetsEveryFieldFromTheTable() {
        VideoSettings settings = new VideoSettings();
        settings.applyPreset(QualityPreset.HIGH);
        assertEquals(1920, settings.width());
        assertEquals(1080, settings.height());
        assertTrue(settings.shadows());
        assertEquals(2048, settings.shadowMapSize());
        assertEquals(4, settings.msaaSamples());
        assertFalse(settings.fxaa());
        assertTrue(settings.bloom());
        assertEquals(TextureQuality.FULL, settings.textureQuality());
        assertEquals(200, settings.viewDistance());
        assertTrue(settings.vsync());
        assertEquals(60, settings.fpsCap());
        assertEquals(QualityPreset.HIGH, settings.computedPreset());
    }

    @Test
    void ultraPresetSetsEveryFieldFromTheTable() {
        VideoSettings settings = new VideoSettings();
        settings.applyPreset(QualityPreset.ULTRA);
        assertEquals(2560, settings.width());
        assertEquals(1440, settings.height());
        assertTrue(settings.shadows());
        assertEquals(4096, settings.shadowMapSize());
        assertEquals(8, settings.msaaSamples());
        assertFalse(settings.fxaa());
        assertTrue(settings.bloom());
        assertEquals(TextureQuality.ANISOTROPY_8X, settings.textureQuality());
        assertEquals(300, settings.viewDistance());
        assertFalse(settings.vsync());
        assertEquals(144, settings.fpsCap());
        assertEquals(QualityPreset.ULTRA, settings.computedPreset());
    }

    @Test
    void switchingHighToLowLeavesNoHighValueBehind() {
        // §7.10's classic bug: HIGH→LOW leaves MSAA at 4×.
        VideoSettings settings = new VideoSettings();
        settings.applyPreset(QualityPreset.HIGH);
        settings.applyPreset(QualityPreset.LOW);
        assertEquals(0, settings.msaaSamples());
        assertEquals(0.75f, settings.renderScale());
        assertFalse(settings.shadows());
        assertFalse(settings.bloom());
        assertEquals(60, settings.viewDistance());
        assertEquals(30, settings.fpsCap());
        assertEquals(QualityPreset.LOW, settings.computedPreset());
    }

    @Test
    void changingOneValueAfterHighReadsCustom() {
        VideoSettings settings = new VideoSettings();
        settings.applyPreset(QualityPreset.HIGH);
        settings.setShadows(false);
        assertEquals(QualityPreset.CUSTOM, settings.computedPreset());
    }

    @Test
    void changingOnlyTheResolutionKeepsThePreset() {
        // The resolution is not part of the computed preset
        // (ADR 0013): a fresh install at 1280×720 reads
        // MEDIUM, and dragging the window smaller does not
        // change quality.
        VideoSettings settings = new VideoSettings();
        settings.applyPreset(QualityPreset.MEDIUM);
        settings.setWidth(1280);
        settings.setHeight(720);
        assertEquals(QualityPreset.MEDIUM, settings.computedPreset());
    }

    @Test
    void widthMinus400FallsBackToDefault() {
        assertEquals(1280, VideoSettings.clampWidth(-400));
        assertEquals(720, VideoSettings.clampHeight(-400));
        assertEquals(1280, VideoSettings.clampWidth(99999));
    }

    @Test
    void fpsCap999ClampsTo144() {
        assertEquals(144, VideoSettings.clampFpsCap(999));
        assertEquals(0, VideoSettings.clampFpsCap(0));
        assertEquals(60, VideoSettings.clampFpsCap(55));
        assertEquals(120, VideoSettings.clampFpsCap(100));
        assertEquals(30, VideoSettings.clampFpsCap(30));
    }

    @Test
    void brightnessFiveClampsToOnePointFive() {
        assertEquals(1.5f, VideoSettings.clampBrightness(5.0f));
        assertEquals(0.5f, VideoSettings.clampBrightness(0.1f));
        assertEquals(1.0f, VideoSettings.clampBrightness(1.0f));
    }

    @Test
    void msaaSnapsToTheAllowedSet() {
        assertEquals(0, VideoSettings.clampMsaaSamples(1));
        assertEquals(2, VideoSettings.clampMsaaSamples(3));
        assertEquals(8, VideoSettings.clampMsaaSamples(16));
    }

    @Test
    void shadowMapSizeSnapsToTheAllowedSet() {
        assertEquals(1024, VideoSettings.clampShadowMapSize(1000));
        assertEquals(4096, VideoSettings.clampShadowMapSize(9999));
    }

    @Test
    void fieldOfViewRenderScaleAndFogDensityClamp() {
        assertEquals(50.0f, VideoSettings.clampFieldOfView(20.0f));
        assertEquals(110.0f, VideoSettings.clampFieldOfView(200.0f));
        assertEquals(0.5f, VideoSettings.clampRenderScale(0.1f));
        assertEquals(1.0f, VideoSettings.clampRenderScale(2.0f));
        assertEquals(0.0f, VideoSettings.clampFogDensity(-1.0f));
        assertEquals(1.0f, VideoSettings.clampFogDensity(2.0f));
    }

    @Test
    void postProcessingSettingsCarryBrightnessBloomAndAntiAliasing() {
        VideoSettings settings = new VideoSettings();
        settings.setBrightness(1.2f);
        PostProcessingSettings post = settings.postProcessingSettings();
        assertEquals(1.2f, post.exposure());
        assertTrue(post.bloom());
        assertTrue(post.fxaa());
        assertEquals(0, post.msaaSamples());
    }

    @Test
    void msaaWinsOverFxaaInPostProcessing() {
        VideoSettings settings = new VideoSettings();
        settings.applyPreset(QualityPreset.HIGH);
        settings.setFxaa(true);
        PostProcessingSettings post = settings.postProcessingSettings();
        assertEquals(4, post.msaaSamples());
        assertFalse(post.fxaa());
    }

    @Test
    void effectiveRenderSizeFollowsRenderScale() {
        VideoSettings settings = new VideoSettings();
        settings.applyPreset(QualityPreset.LOW);
        assertEquals(960, settings.effectiveRenderWidth(1280));
        assertEquals(540, settings.effectiveRenderHeight(720));
        settings.applyPreset(QualityPreset.MEDIUM);
        assertEquals(1920, settings.effectiveRenderWidth(1920));
    }

    @Test
    void copyIsIndependent() {
        VideoSettings original = new VideoSettings();
        original.applyPreset(QualityPreset.ULTRA);
        VideoSettings copy = new VideoSettings(original);
        copy.setFpsCap(30);
        assertEquals(144, original.fpsCap());
        assertEquals(QualityPreset.ULTRA, original.computedPreset());
    }
}
