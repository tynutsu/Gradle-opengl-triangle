package renderEngine;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import core.render.RenderBackend;
import scene.Camera;
import scene.CameraSystem;
import scene.CutawaySystem;
import scene.Entity;
import scene.Fog;
import scene.Mat4;
import scene.MeshRenderer;
import scene.Scene;
import scene.SpriteRenderer;
import scene.TextRenderer;
import scene.Transform;
import scene.Vec3;

/**
 * The Phase 2 renderer (Chapter 03 §3.2–§3.4, §3.7): draws a
 * scene through its main camera with PBR materials. It is
 * written against the {@link RenderBackend} interface only —
 * it never touches GLFW or GL calls directly — so the same
 * renderer drives the desktop backend and, later, the GLES
 * backend (Chapter 03 §3.1a).
 *
 * <p>One frame, in order:</p>
 * <ol>
 *   <li>Resolve the camera, collect visible draw items and sort
 *       opaque front-to-back and transparent back-to-front.</li>
 *   <li>Prepare scene lights and render their shadow maps.</li>
 *   <li>Clear the framebuffer and draw the procedural sky.</li>
 *   <li>Draw opaque geometry with depth testing, then transparent
 *       geometry with blending and depth writes disabled.</li>
 *   <li>Draw textured sprites and SDF text, then present through
 *       the HDR post-processing pass.</li>
 * </ol>
 *
 * <p>Lights are scene components. Opaque geometry is culled against
 * the camera frustum and sorted front-to-back; transparent geometry
 * remains sorted back-to-front. Directional and spot lights can
 * render depth-map shadows, and the sky and fog are evaluated per
 * frame from scene data.</p>
 *
 * <p>Missing meshes and materials follow the plan's rule: a
 * missing mesh renders as a magenta cube, a missing material
 * renders magenta, a missing texture renders as a magenta
 * checkerboard — each with a WARN, once per id, naming the
 * entity. Nothing in a scene file can crash the renderer.</p>
 *
 * <p>Not thread-safe: the renderer is called from the render
 * thread only. The program is compiled lazily on the first
 * frame, so constructing a renderer never needs a GL context —
 * tests can build one and inspect its draw lists without one.</p>
 */
public final class PbrRenderer {

    private static final Logger LOG = LoggerFactory.getLogger(PbrRenderer.class);

    /** Linear fallback clear colour; the procedural sky covers the target after this clear. */
    public static final float[] CLEAR_COLOUR = {0.75f, 0.91f, 0.96f};

    private final RenderBackend backend;
    private final MeshCache meshCache;
    private final MaterialLibrary materials;
    private final FrameProfiler profiler = new FrameProfiler();
    private final Set<String> warnedMissingTextures = new HashSet<>();
    private final Set<String> unavailableTextures = new HashSet<>();
    private final Map<String, TextureResource> textures = new HashMap<>();
    private final SceneLighting lighting;
    private final PostProcessor postProcessor;
    private final SceneSpriteRenderer spriteRenderer;
    private final SceneTextRenderer textRenderer;
    private final Path assetsRoot;

    private int program = -1;
    private PostProcessingSettings postProcessingSettings = PostProcessingSettings.DEFAULT;
    /** The weather wetness, 0 (dry) to 1 (soaked): raises every material's wetness (Chapter 21). */
    private float weatherWetness;

    /** Video settings (Chapter 07 §7.3): false renders no shadow maps at all (LOW preset). */
    private boolean shadowsEnabled = true;
    /** Video settings (Chapter 07 §7.3): the shadow map size cap in pixels (0 = no cap). */
    private int shadowMapSizeCap;
    /** Video settings (Chapter 07 §7.2): the scene renders at this fraction, then upscales. */
    private float renderScale = 1.0f;
    /** Video settings (Chapter 07 §7.3): the culling distance in metres (<= 0 = unlimited). */
    private float viewDistanceMetres;
    /** Video settings (Chapter 07 §7.3): the scene fog density is scaled by this (1.0 = as authored). */
    private float fogDensityScale = 1.0f;
    /** The cutaway system (Chapter 15 §15.6), or null when none is set. */
    private CutawaySystem cutawaySystem;
    /** Video settings (Chapter 07 §7.5): null means the scene camera's own field of view. */
    private Float fieldOfViewOverride;

    /**
     * Creates a renderer for the given backend. The mesh cache
     * and material library are created here, sharing the backend
     * and the assets root; {@code assetsRoot} is the directory
     * that holds {@code materials/} and {@code textures/}.
     */
    public PbrRenderer(RenderBackend backend, Path assetsRoot) {
        this.backend = backend;
        this.assetsRoot = assetsRoot;
        this.meshCache = new MeshCache(backend);
        this.materials = new MaterialLibrary(assetsRoot);
        this.lighting = new SceneLighting(backend);
        this.postProcessor = new PostProcessor(backend);
        this.spriteRenderer = new SceneSpriteRenderer(backend, this);
        this.textRenderer = new SceneTextRenderer(backend);
    }

    /** The mesh cache this renderer uses. */
    public MeshCache meshCache() {
        return meshCache;
    }

    /** The material library this renderer uses. */
    public MaterialLibrary materials() {
        return materials;
    }

    /** The frame profiler: the frame-time graph and per-system timings (Chapter 17 §17.2a). */
    public FrameProfiler profiler() {
        return profiler;
    }

    /**
     * Sets the weather wetness for the next frames (Chapter 21):
     * 0 is dry, 1 is soaked. A material's effective wetness is
     * the greater of its own wetness and the weather's — rain
     * makes everything at least as wet as the rain, and a puddle
     * material stays wet on a dry day. The value is clamped to
     * 0..1.
     */
    public void setWeatherWetness(float wetness) {
        this.weatherWetness = Math.clamp(wetness, 0, 1);
    }

    public float weatherWetness() {
        return weatherWetness;
    }

    /** Sets the exposure and independently toggleable post effects for subsequent frames. */
    public void setPostProcessingSettings(PostProcessingSettings settings) {
        this.postProcessingSettings = java.util.Objects.requireNonNull(settings, "settings");
    }

    public PostProcessingSettings postProcessingSettings() {
        return postProcessingSettings;
    }

    /**
     * Overrides the procedural sky's colours — the editor's
     * darker background (2026-12-07 editor UI review, finding
     * 7: the white triangle was 9 RGB steps from its light
     * background). The game never calls this and keeps the
     * light sky. Note the clear colour is not the background:
     * the sky shader covers the whole target after the clear.
     */
    public void setSkyColours(scene.Vec3 zenith, scene.Vec3 horizon) {
        lighting.setSkyColours(zenith, horizon);
    }

    /** Video settings (Chapter 07 §7.3): whether shadow maps render at all. */
    public void setShadowsEnabled(boolean enabled) {
        shadowsEnabled = enabled;
        lighting.setShadowsEnabled(enabled);
    }

    public boolean shadowsEnabled() {
        return shadowsEnabled;
    }

    /** Video settings (Chapter 07 §7.3): the shadow map size cap in pixels (0 = no cap). */
    public void setShadowMapSizeCap(int cap) {
        shadowMapSizeCap = Math.max(0, cap);
        lighting.setShadowMapSizeCap(shadowMapSizeCap);
    }

    public int shadowMapSizeCap() {
        return shadowMapSizeCap;
    }

    /** Video settings (Chapter 07 §7.2): the render scale (0.5–1.0); the scene renders at a fraction, then upscales. */
    public void setRenderScale(float renderScale) {
        this.renderScale = Math.min(1.0f, Math.max(0.5f, renderScale));
    }

    public float renderScale() {
        return renderScale;
    }

    /** Video settings (Chapter 07 §7.3): the culling distance in metres (<= 0 = unlimited). */
    public void setViewDistanceMetres(float viewDistanceMetres) {
        this.viewDistanceMetres = viewDistanceMetres;
    }

    public float viewDistanceMetres() {
        return viewDistanceMetres;
    }

    /** Video settings (Chapter 07 §7.3): the factor the scene fog density is scaled by (1.0 = as authored). */
    public void setFogDensityScale(float fogDensityScale) {
        this.fogDensityScale = Math.max(0.0f, fogDensityScale);
    }

    /**
     * The cutaway system (Chapter 15 §15.6): the director (game)
     * or the editor owns one, updates it once per frame, and the
     * renderer multiplies each entity's material alpha by its
     * cutaway opacity. Null (the default) means no cutaway —
     * every entity draws at its material alpha.
     */
    public void setCutawaySystem(CutawaySystem cutawaySystem) {
        this.cutawaySystem = cutawaySystem;
    }

    /** The cutaway system, or null when none is set. */
    public CutawaySystem cutawaySystem() {
        return cutawaySystem;
    }

    public float fogDensityScale() {
        return fogDensityScale;
    }

    /**
     * Video settings (Chapter 07 §7.5): the field of view in
     * degrees that overrides the scene camera's own FOV. Null
     * means no override — the camera renders as authored.
     */
    public void setFieldOfViewOverride(Float fieldOfViewDegrees) {
        fieldOfViewOverride = fieldOfViewDegrees;
    }

    public Float fieldOfViewOverride() {
        return fieldOfViewOverride;
    }

    /**
     * Video settings (Chapter 07 §7.3): the texture quality
     * for textures uploaded after this call — the LOD bias
     * (LOW: +1.0, half res) and the anisotropy cap (ULTRA:
     * 8×). Already-uploaded textures keep the quality they
     * were uploaded with.
     */
    public void setTextureQuality(video.VideoSettings.TextureQuality quality) {
        switch (quality) {
            case HALF -> {
                backend.setTextureLodBias(1.0f);
                backend.setMaxAnisotropy(1.0f);
            }
            case FULL -> {
                backend.setTextureLodBias(0.0f);
                backend.setMaxAnisotropy(8.0f);
            }
            case ANISOTROPY_8X -> {
                backend.setTextureLodBias(0.0f);
                backend.setMaxAnisotropy(8.0f);
            }
        }
    }

    /**
     * Resolves every mesh, material, texture and text glyph mesh the scene uses,
     * before the first frame. Each unknown id logs its WARN
     * here, at load time — so a scene with a typo reports it
     * once, up front, instead of once per frame while rendering.
     * It also warms the caches, so the first frame does not
     * hitch on uploads. Call after the GL context exists.
     */
    public void preload(Scene scene) {
        for (Entity entity : scene.entitiesWith(MeshRenderer.class, Transform.class)) {
            MeshRenderer renderer = scene.getComponent(entity, MeshRenderer.class);
            if (!renderer.visible()) {
                continue;
            }
            meshCache.handleFor(renderer.meshAssetId(), scene.nameOf(entity));
            Material material = materials.materialFor(renderer.materialAssetId(), scene.nameOf(entity));
            textureHandleFor(material);
        }
        for (Entity entity : scene.entitiesWith(SpriteRenderer.class, Transform.class)) {
            SpriteRenderer sprite = scene.getComponent(entity, SpriteRenderer.class);
            if (sprite.visible()) {
                textureResourceForAsset(sprite.textureAssetId(), scene.nameOf(entity));
            }
        }
        textRenderer.preload(scene);
    }

    /**
     * Draws one frame of the scene. The camera comes from
     * {@link CameraSystem#resolve}; the viewport comes from the
     * framebuffer size, never the window size.
     */
    /**
     * Renders the scene through its own camera (Chapter 02: the
     * main camera, or the documented default when there is none).
     */
    public void render(Scene scene, RenderBackend.Context context) {
        int framebufferHeight = Math.max(1, context.framebufferHeight());
        int framebufferWidth = Math.max(1, context.framebufferWidth());
        float aspect = (float) framebufferWidth / framebufferHeight;
        CameraSystem.ResolvedCamera camera = CameraSystem.resolve(scene, aspect);
        // Video settings (Chapter 07 §7.5): the field-of-view
        // override applies to the game camera only — the editor
        // passes its own camera to the overload below, and the
        // setting must not move the editor's view.
        camera = applyFieldOfViewOverride(camera, aspect);
        render(scene, context, camera, aspect);
    }

    /**
     * Applies the field-of-view override (Chapter 07 §7.5) to a
     * caller-supplied game camera: the camera director's
     * resolved camera is a game camera too, so the setting
     * must move it exactly as it moves the scene-resolved one.
     * The editor's own camera never passes through here.
     */
    public CameraSystem.ResolvedCamera applyFieldOfViewOverride(
            CameraSystem.ResolvedCamera camera, float aspect) {
        if (fieldOfViewOverride != null
                && camera.camera().projection() == Camera.Projection.PERSPECTIVE) {
            Camera overridden = new Camera(camera.camera().projection(), fieldOfViewOverride,
                    camera.camera().orthoHalfHeight(), camera.camera().near(),
                    camera.camera().far(), camera.camera().isMain(), camera.camera().mode());
            return new CameraSystem.ResolvedCamera(overridden, camera.view(),
                    overridden.projectionMatrix(aspect));
        }
        return camera;
    }

    /**
     * Renders the scene through a caller-supplied camera. The
     * editor (Chapter 04) uses this: its camera is independent
     * of any game camera, and its projection already carries the
     * viewport aspect — {@code aspect} is only used for the sky
     * and shadow cameras, so the caller passes the same aspect
     * its camera was resolved with. The scene is still rendered
     * to the whole framebuffer; the editor draws its panels over
     * the parts outside the viewport (Chapter 04 §4.2a), so the
     * visible image is a crop, never a stretch — rendering the
     * scene into a viewport-sized target is a follow-up, not
     * part of Issue 11.
     */
    public void render(Scene scene, RenderBackend.Context context,
                       CameraSystem.ResolvedCamera camera, float aspect) {
        profiler.beginFrame();
        ensurePrograms();
        int framebufferHeight = Math.max(1, context.framebufferHeight());
        int framebufferWidth = Math.max(1, context.framebufferWidth());
        List<DrawItem> opaque = new ArrayList<>();
        List<DrawItem> transparent = new ArrayList<>();
        List<DrawItem> shadowCasters = new ArrayList<>();
        Frustum frustum = Frustum.from(camera.projection().multiply(camera.view()));
        collectDrawItems(scene, camera, frustum, opaque, transparent, shadowCasters);
        profiler.begin("shadows");
        List<SceneLighting.FrameLight> lights = lighting.prepare(scene, camera, aspect, shadowCasters);
        profiler.end("shadows");

        // Video settings (Chapter 07 §7.2): the scene renders
        // at the render scale, then the post pass upscales it
        // to the window — the finish call takes the window
        // size, not the scene size.
        int sceneWidth = Math.max(1, Math.round(framebufferWidth * renderScale));
        int sceneHeight = Math.max(1, Math.round(framebufferHeight * renderScale));
        postProcessor.beginScene(sceneWidth, sceneHeight, postProcessingSettings.msaaSamples());
        backend.setFramebufferSrgb(false);
        backend.clear(CLEAR_COLOUR[0], CLEAR_COLOUR[1], CLEAR_COLOUR[2], 1.0f);
        backend.setDepthTest(false);
        backend.setDepthMask(false);
        backend.setBlending(false);
        backend.setCullFace(false);
        profiler.begin("sky");
        lighting.renderSky(camera, aspect, lights);
        profiler.end("sky");
        backend.setDepthMask(true);
        backend.setDepthTest(true);
        backend.setCullFace(true);
        backend.useProgram(program);

        Vec3 cameraPosition = positionFromViewMatrix(camera.view());
        backend.setVec3(program, "uCameraPosition", cameraPosition.x(), cameraPosition.y(), cameraPosition.z());
        lighting.uploadUniforms(program, effectiveFog(scene.fog()), lights, scene);

        profiler.begin("opaque");
        backend.setBlending(false);
        backend.setDepthMask(true);
        for (DrawItem item : opaque) {
            drawItem(item, camera);
        }
        profiler.end("opaque");

        profiler.begin("transparent");
        backend.setBlending(true);
        backend.setDepthMask(false);
        for (DrawItem item : transparent) {
            drawItem(item, camera);
        }
        profiler.end("transparent");
        backend.setBlending(false);
        backend.setDepthMask(true);
        profiler.begin("sprites");
        spriteRenderer.render(scene, camera);
        profiler.end("sprites");
        profiler.begin("text");
        textRenderer.render(scene, camera);
        profiler.end("text");
        profiler.begin("post");
        postProcessor.finishScene(postProcessingSettings, framebufferWidth, framebufferHeight);
        profiler.end("post");
        profiler.endFrame();
    }

    /**
     * The scene fog with the video fog-density scale applied
     * (Chapter 07 §7.3): the scene itself is never mutated —
     * the scaled copy is what the shaders see. A scale of 1.0
     * returns the scene fog untouched.
     */
    private Fog effectiveFog(Fog fog) {
        if (fog == null || Float.compare(fogDensityScale, 1.0f) == 0) {
            return fog;
        }
        return new Fog(fog.density() * fogDensityScale, fog.heightFalloff(),
                fog.baseHeight(), fog.colour());
    }

    /**
     * Extracts the camera position from a lookAt view matrix.
     * For a view matrix V = [R | −R·eye], the eye is
     * −Rᵀ·t, where t is the translation column. The position is
     * read from the matrix rather than from the camera entity,
     * so the default camera (which has no entity) works the same
     * way — and the specular term needs the position anyway.
     */
    static Vec3 positionFromViewMatrix(Mat4 view) {
        float[] m = view.toArray();
        float tx = m[12];
        float ty = m[13];
        float tz = m[14];
        // R is the upper 3x3 (columns 0–2); eye = −Rᵀ·t.
        return new Vec3(
                -(m[0] * tx + m[1] * ty + m[2] * tz),
                -(m[4] * tx + m[5] * ty + m[6] * tz),
                -(m[8] * tx + m[9] * ty + m[10] * tz));
    }

    /** One entity to draw: its mesh handle, material, model matrix, distance from the camera, and effective alpha (the material alpha times the cutaway opacity — a faded roof or wall draws in the transparent pass). */
    record DrawItem(int meshHandle, Material material, Mat4 model, float distanceFromCamera, float alpha) {
    }

    private void collectDrawItems(Scene scene, CameraSystem.ResolvedCamera camera, Frustum frustum,
                                  List<DrawItem> opaque, List<DrawItem> transparent,
                                  List<DrawItem> shadowCasters) {
        Vec3 cameraPosition = positionFromViewMatrix(camera.view());
        for (Entity entity : scene.entitiesWith(MeshRenderer.class, Transform.class)) {
            MeshRenderer renderer = scene.getComponent(entity, MeshRenderer.class);
            if (!renderer.visible()) {
                continue;
            }
            Transform transform = scene.getComponent(entity, Transform.class);
            Material material = materials.materialFor(renderer.materialAssetId(), scene.nameOf(entity));
            int meshHandle = meshCache.handleFor(renderer.meshAssetId(), scene.nameOf(entity));
            Mat4 model = transform.worldMatrix();
            Vec3 worldPosition = model.transformPoint(Vec3.ZERO);
            Vec3 cameraDelta = worldPosition.subtract(cameraPosition);
            float distanceSquared = cameraDelta.dot(cameraDelta);
            // Video settings (Chapter 07 §7.3): beyond the view
            // distance an entity is culled entirely — it neither
            // draws nor casts a shadow. A non-positive distance
            // means unlimited (the pre-Phase-6 behaviour).
            if (viewDistanceMetres > 0 && distanceSquared > viewDistanceMetres * viewDistanceMetres) {
                continue;
            }
            // Cutaway (Chapter 15 §15.6): the material alpha
            // times the cutaway opacity. Fully faded draws
            // nothing and casts no shadow; partly faded draws
            // in the transparent pass, sorted back to front.
            float effectiveAlpha = material.alpha()
                    * (cutawaySystem == null ? 1.0f : cutawaySystem.opacityFor(entity));
            if (effectiveAlpha <= 0.0f) {
                continue;
            }
            DrawItem item = new DrawItem(meshHandle, material, model, distanceSquared, effectiveAlpha);
            if (effectiveAlpha < 1.0f) {
                if (frustum.intersects(meshCache.resolveMesh(renderer.meshAssetId(), scene.nameOf(entity)).bounds(),
                        model)) {
                    transparent.add(item);
                }
            } else {
                shadowCasters.add(item);
                if (frustum.intersects(meshCache.resolveMesh(renderer.meshAssetId(), scene.nameOf(entity)).bounds(),
                        model)) {
                    opaque.add(item);
                }
            }
        }
        sortOpaque(opaque);
        sortTransparent(transparent);
    }

    /** Sorts opaque draws front-to-back to improve early depth rejection. */
    static void sortOpaque(List<DrawItem> items) {
        items.sort(Comparator.comparingDouble(DrawItem::distanceFromCamera));
    }

    /**
     * Sorts the transparent draws back to front by squared
     * distance from the camera, so the farthest transparent
     * surface draws first and blending composes correctly.
     * Squared distance is enough — the square root changes
     * nothing about the order.
     */
    static void sortTransparent(List<DrawItem> items) {
        items.sort(Comparator.comparingDouble(DrawItem::distanceFromCamera).reversed());
    }

    private void drawItem(DrawItem item, CameraSystem.ResolvedCamera camera) {
        Material material = item.material();
        backend.setMat4(program, "uModel", item.model().toArray());
        backend.setMat4(program, "uView", camera.view().toArray());
        backend.setMat4(program, "uProjection", camera.projection().toArray());
        backend.setMat3(program, "uNormalMatrix", normalMatrix(item.model()));
        float[] albedo = material.albedoLinear();
        backend.setVec3(program, "uAlbedo", albedo[0], albedo[1], albedo[2]);
        backend.setFloat(program, "uMetallic", material.metallic());
        backend.setFloat(program, "uRoughness", material.roughness());
        backend.setFloat(program, "uAlpha", item.alpha());
        backend.setFloat(program, "uWetness", Math.max(material.wetness(), weatherWetness));
        float[] emissive = material.emissiveLinear();
        backend.setVec3(program, "uEmissive", emissive[0], emissive[1], emissive[2]);
        backend.setFloat(program, "uEmissiveIntensity", material.emissiveIntensity());
        int textureHandle = textureHandleFor(material);
        backend.bindTexture(textureHandle, 0);
        backend.setInt(program, "uUseAlbedoMap", material.albedoTexture() == null ? 0 : 1);
        backend.setInt(program, "uAlbedoMap", 0);
        backend.drawMesh(item.meshHandle());
    }

    /**
     * The backend handle for a material's albedo texture,
     * uploading it on first use. A missing or unreadable texture
     * uploads the magenta checkerboard instead, with a WARN
     * once per id.
     */
    int textureHandleFor(Material material) {
        String textureId = material.albedoTexture();
        if (textureId == null) {
            return checkerboardTexture().handle();
        }
        return textureResourceForAsset(textureId, "material").handle();
    }

    TextureResource textureResourceForAsset(String textureId, String entityName) {
        TextureResource cached = textures.get(textureId);
        if (cached != null) {
            return cached;
        }
        if (unavailableTextures.contains(textureId)) {
            return checkerboardTexture();
        }
        Path file = assetsRoot.resolve(textureId);
        try {
            TextureLoader.LoadedTexture loaded = TextureLoader.load(file);
            int handle = backend.uploadTexture(
                    new RenderBackend.TextureSpec(loaded.width(), loaded.height(), true, true), loaded.rgba());
            TextureResource resource = new TextureResource(handle, loaded.width(), loaded.height());
            textures.put(textureId, resource);
            return resource;
        } catch (IOException e) {
            unavailableTextures.add(textureId);
            if (warnedMissingTextures.add(textureId)) {
                LOG.warn("Texture '{}' on '{}' could not be loaded ({}): using the magenta checkerboard instead",
                        textureId, entityName, e.getMessage());
            }
            return checkerboardTexture();
        }
    }

    private TextureResource checkerboardTexture() {
        TextureResource cached = textures.get("texture:magenta-checkerboard");
        if (cached != null) {
            return cached;
        }
        TextureLoader.LoadedTexture checkerboard = TextureLoader.magentaCheckerboard();
        int handle = backend.uploadTexture(
                new RenderBackend.TextureSpec(checkerboard.width(), checkerboard.height(), true, true),
                checkerboard.rgba());
        TextureResource resource = new TextureResource(handle, checkerboard.width(), checkerboard.height());
        textures.put("texture:magenta-checkerboard", resource);
        return resource;
    }

    /**
     * Drops a cached texture handle, so the next frame re-reads
     * the file. Called by the hot-reload service when a texture
     * file changes (Issue 07's hot reload, extended to textures
     * in Issue 08). The old GPU texture is deleted.
     */
    public void invalidateTexture(String textureAssetId) {
        TextureResource resource = textures.remove(textureAssetId);
        if (resource != null) {
            backend.deleteTexture(resource.handle());
        }
        unavailableTextures.remove(textureAssetId);
        warnedMissingTextures.remove(textureAssetId);
    }

    /** The number of texture handles currently cached — for tests. */
    int cachedTextureCount() {
        return textures.size();
    }

    record TextureResource(int handle, int width, int height) {
    }

    /** The compiled PBR program handle, or −1 before the first frame. */
    int program() {
        return program;
    }

    private static float[] normalMatrix(Mat4 model) {
        float[] m = model.toArray();
        float a = m[0], b = m[4], c = m[8];
        float d = m[1], e = m[5], f = m[9];
        float g = m[2], h = m[6], i = m[10];
        float c00 = e * i - f * h;
        float c01 = f * g - d * i;
        float c02 = d * h - e * g;
        float c10 = c * h - b * i;
        float c11 = a * i - c * g;
        float c12 = b * g - a * h;
        float c20 = b * f - c * e;
        float c21 = c * d - a * f;
        float c22 = a * e - b * d;
        float determinant = a * c00 + b * c01 + c * c02;
        if (Math.abs(determinant) < 1e-8f) {
            return new float[]{1, 0, 0, 0, 1, 0, 0, 0, 1};
        }
        float inverseDeterminant = 1 / determinant;
        return new float[]{
                c00 * inverseDeterminant, c10 * inverseDeterminant, c20 * inverseDeterminant,
                c01 * inverseDeterminant, c11 * inverseDeterminant, c21 * inverseDeterminant,
                c02 * inverseDeterminant, c12 * inverseDeterminant, c22 * inverseDeterminant
        };
    }

    private void ensurePrograms() {
        if (program >= 0) {
            return;
        }
        program = compileProgram("pbr.vert", "pbr.frag", Map.of(
                "aPosition", constants.AttributeList.POSITIONS,
                "aNormal", constants.AttributeList.NORMALS,
                "aUv", constants.AttributeList.UVS));
        LOG.info("PBR program compiled (handle {})", program);
    }

    private int compileProgram(String vertexName, String fragmentName, Map<String, Integer> attributes) {
        int vertex = backend.compileShader(RenderBackend.ShaderStage.VERTEX, loadShaderBody(vertexName));
        int fragment = backend.compileShader(RenderBackend.ShaderStage.FRAGMENT, loadShaderBody(fragmentName));
        return backend.linkProgram(vertex, fragment, attributes);
    }

    /**
     * Reads a shader body from the classpath
     * ({@code src/main/resources/shaders/}), the same way the
     * legacy shader manager does — so the renderer works from a
     * packaged jar, not only from the repo root.
     */
    private String loadShaderBody(String name) {
        try (java.io.InputStream in = getClass().getResourceAsStream("/shaders/" + name)) {
            if (in == null) {
                throw new IllegalStateException("Shader not found on the classpath: /shaders/" + name);
            }
            return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read shader " + name + ": " + e.getMessage(), e);
        }
    }

    /** Deletes the program and every cached mesh and texture. Call on shutdown; the handles are invalid afterwards. */
    public void clear() {
        postProcessor.clear();
        spriteRenderer.clear();
        textRenderer.clear();
        if (program >= 0) {
            backend.deleteProgram(program);
            program = -1;
        }
        lighting.clear();
        meshCache.clear();
        for (TextureResource texture : textures.values()) {
            backend.deleteTexture(texture.handle());
        }
        textures.clear();
        warnedMissingTextures.clear();
        unavailableTextures.clear();
    }
}
