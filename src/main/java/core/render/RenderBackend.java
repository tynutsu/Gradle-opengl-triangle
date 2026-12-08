package core.render;

import java.nio.ByteBuffer;
import java.util.Map;

/**
 * The one boundary between the engine and the GPU.
 *
 * <p>Spike Issue 03 (ADR 0006): the renderer is written against this
 * interface from Phase 2, and <em>no</em> code outside a backend
 * implementation calls an OpenGL function directly. {@code DesktopGL}
 * is the first implementation; {@code GLES} is a second
 * implementation, not a fork. Chapter 18's Android port depends on
 * this interface existing — it is specified here, in code, not
 * asserted retroactively.</p>
 *
 * <p>The interface owns four areas, and nothing else:</p>
 * <ul>
 *   <li><b>Context</b> — {@link #createContext}: window + GL context
 *       creation, swap, close. Desktop uses GLFW; Android will use
 *       an Activity + GLSurfaceView/EGL (Issue 36).</li>
 *   <li><b>Shader compilation</b> — {@link #compileShader} /
 *       {@link #linkProgram}: the shader <em>body</em> is written
 *       once in the shared GLSL subset; the backend prepends its own
 *       header ({@code #version 330 core} vs {@code #version 300 es}
 *       + precision lines) via {@link GlslDialect}. A body that
 *       carries its own {@code #version} line is rejected by
 *       {@link GlslDialect#prepare}.</li>
 *   <li><b>Texture upload</b> — {@link #uploadTexture}: sRGB vs
 *       linear is a property of the {@link TextureSpec}, decided by
 *       the caller; the backend picks the internal format.</li>
 *   <li><b>Draw submission</b> — {@link #createMesh} /
 *       {@link #drawMesh} / {@link #clear}: meshes are created once
 *       (positions, normals, UVs, optional indices) and drawn by
 *       handle; the caller never touches a VAO/VBO.</li>
 * </ul>
 *
 * <p>Deliberately <em>not</em> in this interface: geometry shaders
 * (GLES has none — there is no geometry stage, so no Phase 2 code
 * can ask for one); tessellation/compute (no Phase 2 use);
 * fixed-function state (core profile has none). Handles are plain
 * {@code int}s, the native object ids, so the resource tracker from
 * Chapter 01 can enumerate them (ADR 0010).</p>
 *
 * <p>Handles are only valid while the backend's context is current,
 * and must be deleted before the context is destroyed — the same
 * rule the existing {@code Loader}/{@code ShaderManager} cleanup
 * follows today.</p>
 */
public interface RenderBackend {

    /** Which GPU API this backend drives. */
    enum BackendKind {
        DESKTOP_GL,
        GLES
    }

    /** Shader stages the interface can compile. No geometry stage: GLES has none. */
    enum ShaderStage {
        VERTEX,
        FRAGMENT
    }

    /** What a texture upload is: size, colour space, alpha. */
    record TextureSpec(int width, int height, boolean srgb, boolean hasAlpha) {
        public TextureSpec {
            if (width <= 0 || height <= 0) {
                throw new IllegalArgumentException(
                        "Texture size must be positive, got " + width + "x" + height);
            }
        }
    }

    /** A depth-only framebuffer and its attached depth texture. */
    record ShadowMap(int framebuffer, int texture, int size) {
        public ShadowMap {
            if (framebuffer <= 0 || texture <= 0 || size <= 0) {
                throw new IllegalArgumentException("Shadow map handles and size must be positive");
            }
        }
    }

    /** A linear HDR colour target, optionally multisampled and depth-backed. */
    record RenderTarget(int framebuffer, int colorTexture, int colorRenderbuffer, int depthRenderbuffer,
                        int width, int height, int samples) {
        public RenderTarget {
            if (framebuffer <= 0 || width <= 0 || height <= 0 || samples < 0
                    || (samples == 0 && colorTexture <= 0)
                    || (samples > 0 && colorRenderbuffer <= 0)) {
                throw new IllegalArgumentException("Invalid render target");
            }
        }

        public boolean multisampled() {
            return samples > 0;
        }
    }

    /** Mesh data as the caller sees it; {@code indices} null means a non-indexed draw. */
    record MeshData(float[] positions, float[] normals, float[] uvs, int[] indices) {
        public MeshData {
            if (positions == null || positions.length == 0 || positions.length % 3 != 0) {
                throw new IllegalArgumentException(
                        "Mesh positions must be a non-empty multiple of 3 floats");
            }
            if (normals != null && normals.length != positions.length) {
                throw new IllegalArgumentException("Normals must match positions in length");
            }
            if (uvs != null && uvs.length != positions.length / 3 * 2) {
                throw new IllegalArgumentException("UVs must be 2 floats per vertex");
            }
        }

        /** Vertex count, derived from the positions. */
        public int vertexCount() {
            return positions.length / 3;
        }
    }

    /**
     * A video mode the monitor supports (Chapter 07 §7.4):
     * width, height and refresh rate, with the monitor's
     * native mode marked recommended.
     */
    record VideoMode(int width, int height, int refreshRateHz, boolean recommended) {
    }

    /** Window modes for {@link Context#setWindowMode}: a normal resizable window. */
    int WINDOW_MODE_WINDOWED = 0;
    /** Window modes for {@link Context#setWindowMode}: exclusive fullscreen via the monitor. */
    int WINDOW_MODE_FULLSCREEN = 1;
    /** Window modes for {@link Context#setWindowMode}: borderless, at the monitor's full size. */
    int WINDOW_MODE_BORDERLESS = 2;

    /** A window + GL context, owned by the backend that created it. */
    interface Context extends AutoCloseable {
        void makeCurrent();
        void swapBuffers();
        boolean shouldClose();
        /** Asks the window to close (the main loop exits at the next frame check). */
        void requestClose();

        /**
         * Sets the close flag directly — the editor's save prompt
         * (Chapter 04 §4.5) needs to cancel a close the user
         * started when the scene is dirty ("Cancel" aborts the
         * close). Backends without a window leave the default:
         * the flag is never set there in the first place.
         */
        default void setShouldClose(boolean shouldClose) {
        }
        void setViewport(int x, int y, int width, int height);
        /**
         * The native window handle, for input only. The editor
         * (Chapter 04 §4.3) reads GLFW input directly in Phase 3 —
         * action maps arrive in Phase 5 — and it needs the window
         * to poll. Returns -1 when the backend has no native
         * window handle to hand out (e.g. GLES, Issue 36). Never
         * used for GL calls: those stay behind this interface.
         */
        default long windowHandle() {
            return -1;
        }
        /** The driver version string, for the startup log. */
        String versionString();

        /**
         * Renames the window — the editor shows the open scene
         * in its title ("Triangle Engine - Triangle"). A default
         * no-op: backends without a window have nothing to rename.
         */
        default void setTitle(String title) {
        }

        /**
         * Sets vertical sync live (Chapter 07 §7.5):
         * {@code glfwSwapInterval(1)} on, {@code 0} off. A
         * backend without a window leaves the default: a
         * no-op. This is the live path for the video
         * settings — the review finding was that VSync was
         * hardcoded on and the config-honouring code lived
         * on the dead {@code RenderManager} path.
         */
        default void setVsync(boolean vsync) {
        }

        /**
         * Changes the window mode live (Chapter 07 §7.4):
         * {@link #WINDOW_MODE_WINDOWED},
         * {@link #WINDOW_MODE_FULLSCREEN} (exclusive, the
         * mode switch that can black-screen — the caller
         * wraps it in the 15-second revert session) or
         * {@link #WINDOW_MODE_BORDERLESS}. A backend
         * without a window leaves the default: a no-op.
         * {@code width} and {@code height} are the wanted
         * window size in windowed mode; fullscreen and
         * borderless use the monitor's size.
         */
        default void setWindowMode(int mode, int width, int height) {
        }

        /**
         * The video modes the monitor supports (Chapter 07
         * §7.4), sorted by pixel count, with the native
         * mode marked recommended. Backends without a
         * monitor leave the default: an empty list.
         */
        default java.util.List<VideoMode> supportedVideoModes() {
            return java.util.List.of();
        }
        /**
         * The framebuffer size in pixels. On high-DPI displays this
         * differs from the window size — the camera aspect ratio
         * comes from here, never from the window size (Chapter 03
         * §3.2.1).
         */
        int framebufferWidth();
        /** The framebuffer height in pixels; see {@link #framebufferWidth()}. */
        int framebufferHeight();
        @Override
        void close();
    }

    BackendKind kind();

    /** The GLSL dialect this backend compiles: version line + precision header per stage. */
    GlslDialect glslDialect();

    /**
     * Creates a window and makes its GL context current on this
     * thread. The context version is the backend's: 3.3 core for
     * {@code DESKTOP_GL}. Throws {@code IllegalStateException} when
     * the window cannot be created.
     */
    Context createContext(int width, int height, String title, boolean visible);

    /**
     * Compiles one shader stage from a body in the shared GLSL
     * subset (no {@code #version} line — the backend prepends its
     * own header). Returns the native shader handle. Throws
     * {@link ShaderCompileException} with the driver info log on
     * failure; the shader is deleted on failure, never leaked.
     */
    int compileShader(ShaderStage stage, String shaderBody);

    /**
     * Links a vertex + fragment shader into a program, binding the
     * given attribute names to locations before linking (the
     * {@code layout(location = ...)} replacement that works in both
     * dialects). Returns the native program handle. Throws
     * {@link ShaderCompileException} with the link log on failure.
     */
    int linkProgram(int vertexShader, int fragmentShader,
                    Map<String, Integer> attributeLocations);

    void useProgram(int program);

    void deleteProgram(int program);

    /**
     * Uploads a 4x4 column-major matrix to a {@code mat4} uniform.
     * A uniform the program does not declare is silently ignored.
     * Call after {@link #useProgram(int)}.
     */
    void setMat4(int program, String name, float[] columnMajorMatrix);

    /** Uploads a 3x3 column-major matrix to a {@code mat3} uniform. */
    void setMat3(int program, String name, float[] columnMajorMatrix);

    /**
     * Uploads an {@code int} uniform (sampler bindings, flags).
     * A uniform the program does not declare is silently ignored.
     * Call after {@link #useProgram(int)}.
     */
    void setInt(int program, String name, int value);

    /**
     * Uploads a {@code float} uniform. A uniform the program does
     * not declare is silently ignored. Call after
     * {@link #useProgram(int)}.
     */
    void setFloat(int program, String name, float value);

    /**
     * Uploads a {@code vec3} uniform. A uniform the program does
     * not declare is silently ignored. Call after
     * {@link #useProgram(int)}.
     */
    void setVec3(int program, String name, float x, float y, float z);

    /**
     * Binds a texture uploaded by {@link #uploadTexture} to a
     * texture unit, so a sampler uniform set to that unit with
     * {@link #setInt} samples it. Unit 0 is the first unit.
     */
    void bindTexture(int texture, int unit);

    /**
     * Enables or disables depth testing (Issue 08: on while
     * drawing the 3D scene, so nearer fragments win regardless
     * of submission order).
     */
    void setDepthTest(boolean enabled);

    /**
     * Enables or disables writing to the depth buffer. Transparent
     * draws turn it off (Issue 08: depth-write off, blending on),
     * so a transparent surface never hides what is behind it.
     */
    void setDepthMask(boolean write);

    /**
     * Enables or disables alpha blending
     * ({@code SRC_ALPHA, ONE_MINUS_SRC_ALPHA}). Transparent
     * materials draw with it on, opaque materials with it off.
     */
    void setBlending(boolean enabled);

    /**
     * Restricts all later draws to the given rectangle, in
     * framebuffer pixels with y-up from the bottom-left (GL
     * scissor coordinates — the caller flips from UI space).
     * The UI renderer uses it so a panel's content cannot spill
     * onto the panel below (2026-12-07 editor UI review).
     */
    void setScissor(int x, int y, int width, int height);

    /** Turns off the scissor rect set by {@link #setScissor}. */
    void clearScissor();

    /**
     * Enables or disables sRGB encoding of the framebuffer
     * ({@code GL_FRAMEBUFFER_SRGB}). The PBR shader outputs linear
     * colour; with this on, the framebuffer converts it to sRGB
     * (Chapter 03 §3.7: the encoding is enabled explicitly, never
     * relied on as a default).
     */
    void setFramebufferSrgb(boolean enabled);

    /** Enables or disables back-face culling; front faces remain counter-clockwise. */
    void setCullFace(boolean enabled);

    /** Enables or disables polygon offset for depth-only shadow rendering. */
    void setPolygonOffset(boolean enabled, float factor, float units);

    /** Creates a depth-component shadow texture and framebuffer of the requested size. */
    ShadowMap createShadowMap(int size);

    /** Binds a shadow framebuffer, sets its viewport and clears its depth buffer. */
    void beginShadowMap(ShadowMap shadowMap);

    /** Restores the default framebuffer after a shadow pass. */
    void endShadowMap();

    /** Deletes both GPU objects owned by the shadow map. */
    void deleteShadowMap(ShadowMap shadowMap);

    /** Creates a linear RGBA16F target; samples 0 means single-sampled. */
    RenderTarget createRenderTarget(int width, int height, int samples, boolean depthBuffer);

    /** Binds a render target and sets its pixel viewport. */
    void bindRenderTarget(RenderTarget renderTarget);

    /** Binds the window framebuffer and sets its pixel viewport. */
    void bindDefaultFramebuffer(int width, int height);

    /** Resolves a multisampled target into a same-sized single-sample target. */
    void resolveRenderTarget(RenderTarget source, RenderTarget destination);

    /** Deletes every GPU object owned by a render target. */
    void deleteRenderTarget(RenderTarget renderTarget);

    /**
     * Uploads texture pixels (8-bit RGBA, row-major, top row first)
     * and returns the native texture handle. {@code srgb} selects
     * the sRGB internal format (albedo maps); linear data (normal,
     * metallic, roughness) uses the linear format. Throws
     * {@code IllegalArgumentException} when the pixel buffer is the
     * wrong size for the spec.
     */
    int uploadTexture(TextureSpec spec, ByteBuffer pixels);

    /**
     * The mip LOD bias applied to textures uploaded after
     * this call (Chapter 07 §7.3): +1.0 is one mip coarser,
     * the LOW preset's "half res (mip bias)". Backends that
     * cannot set a LOD bias leave the default: a no-op.
     * Applies to new uploads only — already-uploaded
     * textures keep the bias they were uploaded with.
     */
    default void setTextureLodBias(float bias) {
    }

    /**
     * The anisotropy cap applied to textures uploaded after
     * this call (Chapter 07 §7.3): the ULTRA preset's 8×.
     * Backends that cannot set anisotropy leave the
     * default: a no-op. Applies to new uploads only.
     */
    default void setMaxAnisotropy(float max) {
    }

    void deleteTexture(int texture);

    /** Creates a mesh (VAO + buffers) from CPU-side data; returns its handle. */
    int createMesh(MeshData data);

    void deleteMesh(int mesh);

    /**
     * Draws a mesh created by {@link #createMesh} as triangles,
     * using the vertex/index counts recorded at creation.
     */
    void drawMesh(int mesh);

    /**
     * Clears the colour buffer to the given colour, and the depth
     * buffer to 1.0 (Issue 08: a 3D scene clears depth every frame
     * with colour, so a stale depth value can never hide a draw).
     */
    void clear(float red, float green, float blue, float alpha);

    /** The driver version string for the context, for the startup log. */
    String versionString();
}
