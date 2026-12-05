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
import scene.CameraSystem;
import scene.Entity;
import scene.Mat4;
import scene.MeshRenderer;
import scene.Scene;
import scene.Transform;
import scene.Vec3;

/**
 * The Phase 2A renderer (Chapter 03 §3.2–§3.4, §3.7): draws a
 * scene through its main camera with PBR materials. It is
 * written against the {@link RenderBackend} interface only —
 * it never touches GLFW or GL calls directly — so the same
 * renderer drives the desktop backend and, later, the GLES
 * backend (Chapter 03 §3.1a).
 *
 * <p>One frame, in order:</p>
 * <ol>
 *   <li>Resolve the camera ({@link CameraSystem#resolve}) and
 *       set the viewport from the framebuffer size.</li>
 *   <li>Clear colour and depth, enable depth testing and the
 *       sRGB framebuffer conversion.</li>
 *   <li>Draw the opaque pass: every visible entity whose
 *       material is opaque, in scene order (the renderer does
 *       not sort opaque draws — depth testing decides what is
 *       visible, and submission order does not matter).</li>
 *   <li>Draw the transparent pass: every visible entity whose
 *       material is transparent, sorted back to front by
 *       distance from the camera, with blending on and depth
 *       writes off, so a transparent surface never hides what
 *       is behind it.</li>
 * </ol>
 *
 * <p>Lighting in Issue 08 is one fixed directional light — a
 * stand-in for the sun, so the PBR maths has something to
 * light with. Real lights, shadows and image-based lighting
 * are Issue 09; this renderer must not grow them. The light
 * direction and colour are constants on this class, chosen to
 * match the calibration scene: a warm sun from above and
 * slightly behind the camera.</p>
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

    /**
     * The fixed directional light for Issue 08: a warm sun
     * shining from above and behind the camera, towards the
     * origin. Direction is the direction the light travels
     * (from the sun to the scene). Issue 09 replaces this with
     * real lights; until then the constants are here, in one
     * place, so the calibration scene's expected pixels are
     * reproducible.
     */
    public static final Vec3 LIGHT_DIRECTION = new Vec3(-0.3f, -1.0f, -0.4f).normalised();
    /** The light's colour, linear-space warm white. */
    public static final float[] LIGHT_COLOUR = {1.0f, 0.96f, 0.88f};
    /** The light's intensity in lux-like units; 3.0 makes a white rough surface read near-white. */
    public static final float LIGHT_INTENSITY = 3.0f;
    /** The ambient light: a dim, neutral fill so shadowed faces are never pure black. */
    public static final float[] AMBIENT_COLOUR = {0.03f, 0.03f, 0.03f};

    /**
     * The sky colour the frame clears to, in sRGB — the colour
     * the screen shows. {@code GL_FRAMEBUFFER_SRGB} converts
     * fragment output but <em>not</em> clear values (verified
     * against Mesa llvmpipe: a linear clear colour comes back
     * unconverted), so the clear colour is specified in sRGB
     * directly. This is the sRGB encoding of the linear sky
     * (0.53, 0.81, 0.92).
     */
    public static final float[] CLEAR_COLOUR = {0.75f, 0.91f, 0.96f};

    private final RenderBackend backend;
    private final MeshCache meshCache;
    private final MaterialLibrary materials;
    private final FrameProfiler profiler = new FrameProfiler();
    private final Set<String> warnedMissingTextures = new HashSet<>();
    private final Map<String, Integer> textureHandles = new HashMap<>();
    private final Path assetsRoot;

    private int program = -1;
    /** The weather wetness, 0 (dry) to 1 (soaked): raises every material's wetness (Chapter 21). */
    private float weatherWetness;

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

    /**
     * Resolves every mesh, material and texture the scene uses,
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
    }

    /**
     * Draws one frame of the scene. The camera comes from
     * {@link CameraSystem#resolve}; the viewport comes from the
     * framebuffer size, never the window size.
     */
    public void render(Scene scene, RenderBackend.Context context) {
        profiler.beginFrame();
        ensureProgram();
        float aspect = (float) context.framebufferWidth() / context.framebufferHeight();
        CameraSystem.ResolvedCamera camera = CameraSystem.resolve(scene, aspect);
        context.setViewport(0, 0, context.framebufferWidth(), context.framebufferHeight());
        backend.clear(CLEAR_COLOUR[0], CLEAR_COLOUR[1], CLEAR_COLOUR[2], 1.0f);
        backend.setDepthTest(true);
        backend.setFramebufferSrgb(true);
        backend.useProgram(program);
        backend.setVec3(program, "uLightDirection", LIGHT_DIRECTION.x(), LIGHT_DIRECTION.y(), LIGHT_DIRECTION.z());
        backend.setVec3(program, "uLightColour", LIGHT_COLOUR[0], LIGHT_COLOUR[1], LIGHT_COLOUR[2]);
        backend.setFloat(program, "uLightIntensity", LIGHT_INTENSITY);
        backend.setVec3(program, "uAmbientColour", AMBIENT_COLOUR[0], AMBIENT_COLOUR[1], AMBIENT_COLOUR[2]);
        Vec3 cameraPosition = positionFromViewMatrix(camera.view());
        backend.setVec3(program, "uCameraPosition", cameraPosition.x(), cameraPosition.y(), cameraPosition.z());

        List<DrawItem> opaque = new ArrayList<>();
        List<DrawItem> transparent = new ArrayList<>();
        collectDrawItems(scene, camera, opaque, transparent);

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
        profiler.endFrame();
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

    /** One entity to draw: its mesh handle, material, model matrix and distance from the camera. */
    record DrawItem(int meshHandle, Material material, Mat4 model, float distanceFromCamera) {
    }

    private void collectDrawItems(Scene scene, CameraSystem.ResolvedCamera camera,
                                  List<DrawItem> opaque, List<DrawItem> transparent) {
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
            float distanceSquared = worldPosition.subtract(cameraPosition).dot(worldPosition.subtract(cameraPosition));
            DrawItem item = new DrawItem(meshHandle, material, model, distanceSquared);
            if (material.isTransparent()) {
                transparent.add(item);
            } else {
                opaque.add(item);
            }
        }
        sortTransparent(transparent);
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
        float[] albedo = material.albedoLinear();
        backend.setVec3(program, "uAlbedo", albedo[0], albedo[1], albedo[2]);
        backend.setFloat(program, "uMetallic", material.metallic());
        backend.setFloat(program, "uRoughness", material.roughness());
        backend.setFloat(program, "uAlpha", material.alpha());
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
            return checkerboardHandle();
        }
        Integer cached = textureHandles.get(textureId);
        if (cached != null) {
            return cached;
        }
        Path file = assetsRoot.resolve(textureId);
        try {
            TextureLoader.LoadedTexture loaded = TextureLoader.load(file);
            int handle = backend.uploadTexture(
                    new RenderBackend.TextureSpec(loaded.width(), loaded.height(), true, true), loaded.rgba());
            textureHandles.put(textureId, handle);
            return handle;
        } catch (IOException e) {
            if (warnedMissingTextures.add(textureId)) {
                LOG.warn("Texture '{}' could not be loaded ({}): using the magenta checkerboard instead",
                        textureId, e.getMessage());
            }
            return checkerboardHandle();
        }
    }

    private int checkerboardHandle() {
        Integer cached = textureHandles.get("texture:magenta-checkerboard");
        if (cached != null) {
            return cached;
        }
        TextureLoader.LoadedTexture checkerboard = TextureLoader.magentaCheckerboard();
        int handle = backend.uploadTexture(
                new RenderBackend.TextureSpec(checkerboard.width(), checkerboard.height(), true, true),
                checkerboard.rgba());
        textureHandles.put("texture:magenta-checkerboard", handle);
        return handle;
    }

    /**
     * Drops a cached texture handle, so the next frame re-reads
     * the file. Called by the hot-reload service when a texture
     * file changes (Issue 07's hot reload, extended to textures
     * in Issue 08). The old GPU texture is deleted.
     */
    public void invalidateTexture(String textureAssetId) {
        Integer handle = textureHandles.remove(textureAssetId);
        if (handle != null) {
            backend.deleteTexture(handle);
        }
    }

    /** The number of texture handles currently cached — for tests. */
    int cachedTextureCount() {
        return textureHandles.size();
    }

    /** The compiled PBR program handle, or −1 before the first frame. */
    int program() {
        return program;
    }

    private void ensureProgram() {
        if (program >= 0) {
            return;
        }
        String vertexBody = loadShaderBody("pbr.vert");
        String fragmentBody = loadShaderBody("pbr.frag");
        int vertex = backend.compileShader(RenderBackend.ShaderStage.VERTEX, vertexBody);
        int fragment = backend.compileShader(RenderBackend.ShaderStage.FRAGMENT, fragmentBody);
        program = backend.linkProgram(vertex, fragment, Map.of(
                "aPosition", constants.AttributeList.POSITIONS,
                "aNormal", constants.AttributeList.NORMALS,
                "aUv", constants.AttributeList.UVS));
        LOG.info("PBR program compiled (handle {})", program);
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
        if (program >= 0) {
            backend.deleteProgram(program);
            program = -1;
        }
        meshCache.clear();
        for (int handle : textureHandles.values()) {
            backend.deleteTexture(handle);
        }
        textureHandles.clear();
        warnedMissingTextures.clear();
    }
}
