package video;

import core.render.RenderBackend;
import renderEngine.PbrRenderer;
import renderEngine.PostProcessingSettings;

import java.util.Objects;

/**
 * Video settings (Chapter 07 §7.2): the single source of truth
 * for everything visual, persisted in
 * {@code config/user-settings.json} under {@code "video"} and
 * applied through {@link #apply(RenderBackend.Context,
 * PbrRenderer)}. No system reads a video value from anywhere
 * else. Defaults are chosen for a modest laptop (§7.3), not for
 * the developer's machine.
 *
 * <p>Preset vs custom (§7.2): choosing a preset sets every
 * individual value in the §7.3 table. Changing any individual
 * value afterwards makes {@link #computedPreset()} read CUSTOM.
 * The preset is a summary of the values, computed from them —
 * it is never stored separately, so the preset can never claim
 * HIGH while shadows are off.</p>
 *
 * <p>One deliberate exception: {@link #computedPreset()} does
 * not compare the resolution. The §7.2 defaults are 1280×720
 * with a MEDIUM preset, and the resolution is also a property
 * of the monitor and the window — a fresh install at 1280×720
 * must read MEDIUM, not CUSTOM, and a player who drags the
 * window smaller has not changed quality. Presets still
 * <em>set</em> the resolution when applied (§7.3). See ADR
 * 0013.</p>
 *
 * <p>MSAA and FXAA cannot both be on (§7.7): when both are
 * requested, MSAA wins and FXAA is dropped when the post
 * settings are built ({@link #postProcessingSettings()}). The
 * stored values are left alone, so the UI can show what the
 * player asked for and the effective values are what applies.</p>
 */
public final class VideoSettings {

    /** Display modes (§7.4). */
    public enum DisplayMode {
        WINDOWED, FULLSCREEN, BORDERLESS;

        /** The JSON name, lower-case. */
        public String jsonName() {
            return name().toLowerCase();
        }

        /** Parses a JSON name; unknown names fall back to WINDOWED. */
        public static DisplayMode byJsonName(String name) {
            if (name == null) {
                return WINDOWED;
            }
            return switch (name.toLowerCase()) {
                case "fullscreen" -> FULLSCREEN;
                case "borderless" -> BORDERLESS;
                default -> WINDOWED;
            };
        }
    }

    /** Quality presets (§7.3) plus CUSTOM for a hand-tuned mix. */
    public enum QualityPreset {
        LOW, MEDIUM, HIGH, ULTRA, CUSTOM;

        /** The JSON name, lower-case. */
        public String jsonName() {
            return name().toLowerCase();
        }
    }

    /** Texture quality (§7.3): half resolution via mip bias, full, or full with 8× anisotropy. */
    public enum TextureQuality {
        HALF, FULL, ANISOTROPY_8X;

        /** The JSON name. */
        public String jsonName() {
            return switch (this) {
                case HALF -> "half";
                case FULL -> "full";
                case ANISOTROPY_8X -> "anisotropy8x";
            };
        }

        /** Parses a JSON name; unknown names fall back to FULL. */
        public static TextureQuality byJsonName(String name) {
            if (name == null) {
                return FULL;
            }
            return switch (name.toLowerCase()) {
                case "half" -> HALF;
                case "anisotropy8x", "anisotropy_8x", "ultra" -> ANISOTROPY_8X;
                default -> FULL;
            };
        }
    }

    /** FPS caps (§7.2): 30, 60, 120, 144, and 0 = unlimited. 240 was cut (§7.2). */
    public static final int[] ALLOWED_FPS_CAPS = {30, 60, 120, 144};

    /** MSAA sample counts (§7.2): 0 means FXAA instead. */
    public static final int[] ALLOWED_MSAA_SAMPLES = {0, 2, 4, 8};

    /** Shadow map sizes (§7.3). */
    public static final int[] ALLOWED_SHADOW_MAP_SIZES = {512, 1024, 2048, 4096};

    /** The frame-time budget a preset must hold (§7.9/§7.10): 16.6 ms is 60 fps. */
    public static final double TARGET_FRAME_MILLIS = 1000.0 / 60.0;

    /** Chapter 07 §7.2 defaults (a modest laptop, MEDIUM quality). */
    public static final int DEFAULT_WIDTH = 1280;
    public static final int DEFAULT_HEIGHT = 720;
    public static final DisplayMode DEFAULT_DISPLAY_MODE = DisplayMode.WINDOWED;
    public static final boolean DEFAULT_VSYNC = true;
    public static final int DEFAULT_FPS_CAP = 60;
    public static final int DEFAULT_MSAA_SAMPLES = 0;
    public static final boolean DEFAULT_FXAA = true;
    public static final float DEFAULT_BRIGHTNESS = 1.0f;
    public static final float DEFAULT_FIELD_OF_VIEW = 60.0f;
    public static final float DEFAULT_RENDER_SCALE = 1.0f;
    public static final boolean DEFAULT_BLOOM = true;
    public static final boolean DEFAULT_SHADOWS = true;
    public static final int DEFAULT_SHADOW_MAP_SIZE = 1024;
    public static final TextureQuality DEFAULT_TEXTURE_QUALITY = TextureQuality.FULL;
    public static final int DEFAULT_VIEW_DISTANCE = 120;
    public static final float DEFAULT_FOG_DENSITY = 1.0f;

    /** Resolution clamps (§7.4: an invalid value falls back with a WARN). */
    public static final int MIN_WIDTH = 320;
    public static final int MAX_WIDTH = 7680;
    public static final int MIN_HEIGHT = 240;
    public static final int MAX_HEIGHT = 4320;

    /** Brightness is a gamma/exposure offset (§7.5): 0.5–1.5, default 1.0. */
    public static final float MIN_BRIGHTNESS = 0.5f;
    public static final float MAX_BRIGHTNESS = 1.5f;

    /** Field of view (§7.5): 50–110°, default 60°. */
    public static final float MIN_FIELD_OF_VIEW = 50.0f;
    public static final float MAX_FIELD_OF_VIEW = 110.0f;

    /** Render scale (§7.2): 0.5–1.0, renders at a fraction then upscales. */
    public static final float MIN_RENDER_SCALE = 0.5f;
    public static final float MAX_RENDER_SCALE = 1.0f;

    /** View distance (§7.3): the culling distance in metres. */
    public static final int MIN_VIEW_DISTANCE = 10;
    public static final int MAX_VIEW_DISTANCE = 1000;

    /** Fog/particle density (§7.3): 0.5 is half density, 1.0 is full. */
    public static final float MIN_FOG_DENSITY = 0.0f;
    public static final float MAX_FOG_DENSITY = 1.0f;

    private int width = DEFAULT_WIDTH;
    private int height = DEFAULT_HEIGHT;
    private DisplayMode displayMode = DEFAULT_DISPLAY_MODE;
    private boolean vsync = DEFAULT_VSYNC;
    private int fpsCap = DEFAULT_FPS_CAP;
    private int msaaSamples = DEFAULT_MSAA_SAMPLES;
    private boolean fxaa = DEFAULT_FXAA;
    private float brightness = DEFAULT_BRIGHTNESS;
    private float fieldOfView = DEFAULT_FIELD_OF_VIEW;
    private float renderScale = DEFAULT_RENDER_SCALE;
    private boolean bloom = DEFAULT_BLOOM;
    private boolean shadows = DEFAULT_SHADOWS;
    private int shadowMapSize = DEFAULT_SHADOW_MAP_SIZE;
    private TextureQuality textureQuality = DEFAULT_TEXTURE_QUALITY;
    private int viewDistance = DEFAULT_VIEW_DISTANCE;
    private float fogDensity = DEFAULT_FOG_DENSITY;

    public VideoSettings() {
    }

    /** Copy constructor. */
    public VideoSettings(VideoSettings other) {
        copyFrom(other);
    }

    /** Copies every field from another settings object (Issue 17: the settings screen's Apply). */
    public void copyFrom(VideoSettings other) {
        if (other == null) {
            throw new IllegalArgumentException("Cannot copy video settings from null");
        }
        this.width = other.width;
        this.height = other.height;
        this.displayMode = other.displayMode;
        this.vsync = other.vsync;
        this.fpsCap = other.fpsCap;
        this.msaaSamples = other.msaaSamples;
        this.fxaa = other.fxaa;
        this.brightness = other.brightness;
        this.fieldOfView = other.fieldOfView;
        this.renderScale = other.renderScale;
        this.bloom = other.bloom;
        this.shadows = other.shadows;
        this.shadowMapSize = other.shadowMapSize;
        this.textureQuality = other.textureQuality;
        this.viewDistance = other.viewDistance;
        this.fogDensity = other.fogDensity;
    }

    /**
     * Applies a preset (§7.3): sets every individual value in
     * the table, including the resolution. No field is left at a
     * previous preset's value — the classic HIGH→LOW bug in
     * §7.10 is that MSAA stays at 4×.
     */
    public void applyPreset(QualityPreset preset) {
        switch (preset) {
            case LOW -> {
                width = 1280;
                height = 720;
                renderScale = 0.75f;
                shadows = false;
                shadowMapSize = DEFAULT_SHADOW_MAP_SIZE;
                msaaSamples = 0;
                fxaa = false;
                bloom = false;
                fogDensity = 0.5f;
                textureQuality = TextureQuality.HALF;
                viewDistance = 60;
                vsync = true;
                fpsCap = 30;
            }
            case MEDIUM -> {
                width = 1920;
                height = 1080;
                renderScale = 1.0f;
                shadows = true;
                shadowMapSize = 1024;
                msaaSamples = 0;
                fxaa = true;
                bloom = true;
                fogDensity = 1.0f;
                textureQuality = TextureQuality.FULL;
                viewDistance = 120;
                vsync = true;
                fpsCap = 60;
            }
            case HIGH -> {
                width = 1920;
                height = 1080;
                renderScale = 1.0f;
                shadows = true;
                shadowMapSize = 2048;
                msaaSamples = 4;
                fxaa = false;
                bloom = true;
                fogDensity = 1.0f;
                textureQuality = TextureQuality.FULL;
                viewDistance = 200;
                vsync = true;
                fpsCap = 60;
            }
            case ULTRA -> {
                width = 2560;
                height = 1440;
                renderScale = 1.0f;
                shadows = true;
                shadowMapSize = 4096;
                msaaSamples = 8;
                fxaa = false;
                bloom = true;
                fogDensity = 1.0f;
                textureQuality = TextureQuality.ANISOTROPY_8X;
                viewDistance = 300;
                vsync = false;
                fpsCap = 144;
            }
            case CUSTOM -> {
                // CUSTOM is a reading, not a setting: there is
                // nothing to apply.
            }
        }
    }

    /**
     * The preset these values match (§7.2), or CUSTOM. The
     * resolution is not compared — see the class javadoc.
     */
    public QualityPreset computedPreset() {
        for (QualityPreset preset : new QualityPreset[]{QualityPreset.LOW, QualityPreset.MEDIUM,
                QualityPreset.HIGH, QualityPreset.ULTRA}) {
            VideoSettings candidate = new VideoSettings();
            candidate.applyPreset(preset);
            if (matchesQuality(candidate)) {
                return preset;
            }
        }
        return QualityPreset.CUSTOM;
    }

    private boolean matchesQuality(VideoSettings other) {
        return Float.compare(renderScale, other.renderScale) == 0
                && shadows == other.shadows
                && (!shadows || shadowMapSize == other.shadowMapSize)
                && msaaSamples == other.msaaSamples
                && fxaa == other.fxaa
                && bloom == other.bloom
                && Float.compare(fogDensity, other.fogDensity) == 0
                && textureQuality == other.textureQuality
                && viewDistance == other.viewDistance
                && vsync == other.vsync
                && fpsCap == other.fpsCap;
    }

    /**
     * The post-processing switches for the current values
     * (§7.5): brightness is the tone-mapping exposure, bloom
     * and FXAA/MSAA come straight from the settings. MSAA
     * wins over FXAA when both are set (§7.7).
     */
    public PostProcessingSettings postProcessingSettings() {
        boolean effectiveFxaa = fxaa && msaaSamples == 0;
        return new PostProcessingSettings(brightness, bloom, false, effectiveFxaa, msaaSamples);
    }

    /** The scene-render size at the current render scale (§7.2): renders at a fraction, then upscales. */
    public int effectiveRenderWidth(int framebufferWidth) {
        return Math.max(1, Math.round(framebufferWidth * renderScale));
    }

    /** The scene-render height at the current render scale (§7.2). */
    public int effectiveRenderHeight(int framebufferHeight) {
        return Math.max(1, Math.round(framebufferHeight * renderScale));
    }

    /**
     * Applies every value that has a runtime control (§7.10):
     * VSync and the display mode go to the window, the
     * post-processing switches, shadows, render scale, view
     * distance, fog density, field of view and texture quality
     * go to the renderer. The FPS cap is not applied here — it
     * belongs to the frame loop ({@link FramePacer}), which the
     * caller owns. Either argument may be null (a headless
     * caller applies only the half it has); a null here is
     * never an error.
     */
    public void apply(RenderBackend.Context context, PbrRenderer renderer) {
        if (context != null) {
            context.setVsync(vsync);
            int mode = switch (displayMode) {
                case WINDOWED -> RenderBackend.WINDOW_MODE_WINDOWED;
                case FULLSCREEN -> RenderBackend.WINDOW_MODE_FULLSCREEN;
                case BORDERLESS -> RenderBackend.WINDOW_MODE_BORDERLESS;
            };
            context.setWindowMode(mode, width, height);
        }
        if (renderer != null) {
            renderer.setPostProcessingSettings(postProcessingSettings());
            renderer.setShadowsEnabled(shadows);
            renderer.setShadowMapSizeCap(shadowMapSize);
            renderer.setRenderScale(renderScale);
            renderer.setViewDistanceMetres(viewDistance);
            renderer.setFogDensityScale(fogDensity);
            renderer.setFieldOfViewOverride(fieldOfView);
            renderer.setTextureQuality(textureQuality);
        }
    }

    // -- Clamping (§7.6: out-of-range values clamp with a WARN naming the key, the value and the clamp) --

    /**
     * Width: out of range falls back to the default (§7.10:
     * width −400 → default with WARN). A resolution is not a
     * slider — a typo must not produce a 320-pixel window.
     */
    public static int clampWidth(int width) {
        return width < MIN_WIDTH || width > MAX_WIDTH ? DEFAULT_WIDTH : width;
    }

    /** Height: out of range falls back to the default, as {@link #clampWidth(int)}. */
    public static int clampHeight(int height) {
        return height < MIN_HEIGHT || height > MAX_HEIGHT ? DEFAULT_HEIGHT : height;
    }

    /**
     * FPS cap snapped to the allowed set (§7.10: 999 → 144).
     * Zero or negative means unlimited and is kept; anything
     * else snaps to the nearest allowed cap, ties rounding up.
     */
    public static int clampFpsCap(int fpsCap) {
        if (fpsCap <= 0) {
            return 0;
        }
        int best = ALLOWED_FPS_CAPS[ALLOWED_FPS_CAPS.length - 1];
        for (int allowed : ALLOWED_FPS_CAPS) {
            if (Math.abs(fpsCap - allowed) < Math.abs(fpsCap - best)) {
                best = allowed;
            }
        }
        return best;
    }

    /** MSAA snapped to the allowed set (0, 2, 4, 8); ties round down. */
    public static int clampMsaaSamples(int samples) {
        int best = ALLOWED_MSAA_SAMPLES[0];
        for (int allowed : ALLOWED_MSAA_SAMPLES) {
            if (Math.abs(samples - allowed) < Math.abs(samples - best)) {
                best = allowed;
            }
        }
        return best;
    }

    /** Shadow map size snapped to the allowed set (512–4096); ties round up. */
    public static int clampShadowMapSize(int size) {
        int best = ALLOWED_SHADOW_MAP_SIZES[ALLOWED_SHADOW_MAP_SIZES.length - 1];
        for (int allowed : ALLOWED_SHADOW_MAP_SIZES) {
            if (Math.abs(size - allowed) < Math.abs(size - best)) {
                best = allowed;
            }
        }
        return best;
    }

    /** Brightness clamped to 0.5–1.5 (§7.10: 5.0 → 1.5). */
    public static float clampBrightness(float brightness) {
        return Math.min(MAX_BRIGHTNESS, Math.max(MIN_BRIGHTNESS, brightness));
    }

    /** Field of view clamped to 50–110°. */
    public static float clampFieldOfView(float fieldOfView) {
        return Math.min(MAX_FIELD_OF_VIEW, Math.max(MIN_FIELD_OF_VIEW, fieldOfView));
    }

    /** Render scale clamped to 0.5–1.0. */
    public static float clampRenderScale(float renderScale) {
        return Math.min(MAX_RENDER_SCALE, Math.max(MIN_RENDER_SCALE, renderScale));
    }

    /** View distance clamped to 10–1000 m. */
    public static int clampViewDistance(int viewDistance) {
        return Math.min(MAX_VIEW_DISTANCE, Math.max(MIN_VIEW_DISTANCE, viewDistance));
    }

    /** Fog/particle density clamped to 0.0–1.0. */
    public static float clampFogDensity(float fogDensity) {
        return Math.min(MAX_FOG_DENSITY, Math.max(MIN_FOG_DENSITY, fogDensity));
    }

    // -- Accessors (every setter clamps) --

    public int width() {
        return width;
    }

    public void setWidth(int width) {
        this.width = clampWidth(width);
    }

    public int height() {
        return height;
    }

    public void setHeight(int height) {
        this.height = clampHeight(height);
    }

    public DisplayMode displayMode() {
        return displayMode;
    }

    public void setDisplayMode(DisplayMode displayMode) {
        this.displayMode = Objects.requireNonNull(displayMode, "displayMode");
    }

    public boolean vsync() {
        return vsync;
    }

    public void setVsync(boolean vsync) {
        this.vsync = vsync;
    }

    /** The FPS cap: 0 means unlimited (§7.2). */
    public int fpsCap() {
        return fpsCap;
    }

    public void setFpsCap(int fpsCap) {
        this.fpsCap = clampFpsCap(fpsCap);
    }

    public int msaaSamples() {
        return msaaSamples;
    }

    public void setMsaaSamples(int msaaSamples) {
        this.msaaSamples = clampMsaaSamples(msaaSamples);
    }

    public boolean fxaa() {
        return fxaa;
    }

    public void setFxaa(boolean fxaa) {
        this.fxaa = fxaa;
    }

    public float brightness() {
        return brightness;
    }

    public void setBrightness(float brightness) {
        this.brightness = clampBrightness(brightness);
    }

    public float fieldOfView() {
        return fieldOfView;
    }

    public void setFieldOfView(float fieldOfView) {
        this.fieldOfView = clampFieldOfView(fieldOfView);
    }

    public float renderScale() {
        return renderScale;
    }

    public void setRenderScale(float renderScale) {
        this.renderScale = clampRenderScale(renderScale);
    }

    public boolean bloom() {
        return bloom;
    }

    public void setBloom(boolean bloom) {
        this.bloom = bloom;
    }

    public boolean shadows() {
        return shadows;
    }

    public void setShadows(boolean shadows) {
        this.shadows = shadows;
    }

    public int shadowMapSize() {
        return shadowMapSize;
    }

    public void setShadowMapSize(int shadowMapSize) {
        this.shadowMapSize = clampShadowMapSize(shadowMapSize);
    }

    public TextureQuality textureQuality() {
        return textureQuality;
    }

    public void setTextureQuality(TextureQuality textureQuality) {
        this.textureQuality = Objects.requireNonNull(textureQuality, "textureQuality");
    }

    public int viewDistance() {
        return viewDistance;
    }

    public void setViewDistance(int viewDistance) {
        this.viewDistance = clampViewDistance(viewDistance);
    }

    public float fogDensity() {
        return fogDensity;
    }

    public void setFogDensity(float fogDensity) {
        this.fogDensity = clampFogDensity(fogDensity);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof VideoSettings that)) {
            return false;
        }
        return width == that.width
                && height == that.height
                && displayMode == that.displayMode
                && vsync == that.vsync
                && fpsCap == that.fpsCap
                && msaaSamples == that.msaaSamples
                && fxaa == that.fxaa
                && Float.compare(brightness, that.brightness) == 0
                && Float.compare(fieldOfView, that.fieldOfView) == 0
                && Float.compare(renderScale, that.renderScale) == 0
                && bloom == that.bloom
                && shadows == that.shadows
                && shadowMapSize == that.shadowMapSize
                && textureQuality == that.textureQuality
                && viewDistance == that.viewDistance
                && Float.compare(fogDensity, that.fogDensity) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(width, height, displayMode, vsync, fpsCap, msaaSamples, fxaa,
                brightness, fieldOfView, renderScale, bloom, shadows, shadowMapSize,
                textureQuality, viewDistance, fogDensity);
    }

    @Override
    public String toString() {
        return "VideoSettings{" + width + "x" + height + " " + displayMode
                + ", vsync=" + vsync + ", fpsCap=" + fpsCap + ", msaa=" + msaaSamples
                + ", fxaa=" + fxaa + ", brightness=" + brightness + ", fov=" + fieldOfView
                + ", renderScale=" + renderScale + ", bloom=" + bloom + ", shadows=" + shadows
                + ", shadowMapSize=" + shadowMapSize + ", textureQuality=" + textureQuality
                + ", viewDistance=" + viewDistance + ", fogDensity=" + fogDensity
                + ", preset=" + computedPreset() + "}";
    }
}
