package core.render;

import loader.GpuResourceTracker;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.lwjgl.opengl.GL;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static org.lwjgl.glfw.GLFW.GLFW_CONTEXT_VERSION_MAJOR;
import static org.lwjgl.glfw.GLFW.GLFW_CONTEXT_VERSION_MINOR;
import static org.lwjgl.glfw.GLFW.GLFW_DECORATED;
import static org.lwjgl.glfw.GLFW.GLFW_DONT_CARE;
import static org.lwjgl.glfw.GLFW.GLFW_FALSE;
import static org.lwjgl.glfw.GLFW.GLFW_OPENGL_CORE_PROFILE;
import static org.lwjgl.glfw.GLFW.GLFW_OPENGL_FORWARD_COMPAT;
import static org.lwjgl.glfw.GLFW.GLFW_OPENGL_PROFILE;
import static org.lwjgl.glfw.GLFW.GLFW_RESIZABLE;
import static org.lwjgl.glfw.GLFW.GLFW_SRGB_CAPABLE;
import static org.lwjgl.glfw.GLFW.GLFW_TRUE;
import static org.lwjgl.glfw.GLFW.GLFW_VISIBLE;
import static org.lwjgl.glfw.GLFW.glfwCreateWindow;
import static org.lwjgl.glfw.GLFW.glfwGetFramebufferSize;
import static org.lwjgl.glfw.GLFW.glfwDefaultWindowHints;
import static org.lwjgl.glfw.GLFW.glfwDestroyWindow;
import static org.lwjgl.glfw.GLFW.glfwGetPrimaryMonitor;
import static org.lwjgl.glfw.GLFW.glfwGetVideoMode;
import static org.lwjgl.glfw.GLFW.glfwGetVideoModes;
import static org.lwjgl.glfw.GLFW.glfwGetWindowPos;
import static org.lwjgl.glfw.GLFW.glfwGetWindowSize;
import static org.lwjgl.glfw.GLFW.glfwInit;
import static org.lwjgl.glfw.GLFW.glfwMakeContextCurrent;
import static org.lwjgl.glfw.GLFW.glfwPollEvents;
import static org.lwjgl.glfw.GLFW.glfwSetWindowAttrib;
import static org.lwjgl.glfw.GLFW.glfwSetWindowMonitor;
import static org.lwjgl.glfw.GLFW.glfwSetWindowSize;
import static org.lwjgl.glfw.GLFW.glfwSetWindowTitle;
import static org.lwjgl.glfw.GLFW.glfwSetWindowShouldClose;
import static org.lwjgl.glfw.GLFW.glfwShowWindow;
import static org.lwjgl.glfw.GLFW.glfwSwapBuffers;
import static org.lwjgl.glfw.GLFW.glfwSwapInterval;
import static org.lwjgl.glfw.GLFW.glfwTerminate;
import static org.lwjgl.glfw.GLFW.glfwWindowHint;
import static org.lwjgl.glfw.GLFW.glfwWindowShouldClose;
import static org.lwjgl.opengl.GL11.GL_BLEND;
import static org.lwjgl.opengl.GL11.GL_COLOR_BUFFER_BIT;
import static org.lwjgl.opengl.GL11.GL_BACK;
import static org.lwjgl.opengl.GL11.GL_CULL_FACE;
import static org.lwjgl.opengl.GL11.GL_DEPTH_COMPONENT;
import static org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT;
import static org.lwjgl.opengl.GL11.GL_DEPTH_TEST;
import static org.lwjgl.opengl.GL11.GL_FLOAT;
import static org.lwjgl.opengl.GL11.GL_LINEAR;
import static org.lwjgl.opengl.GL11.GL_LINEAR_MIPMAP_LINEAR;
import static org.lwjgl.opengl.GL11.GL_MAX_TEXTURE_SIZE;
import static org.lwjgl.opengl.GL11.GL_NEAREST;
import static org.lwjgl.opengl.GL11.GL_NONE;
import static org.lwjgl.opengl.GL11.GL_ONE_MINUS_SRC_ALPHA;
import static org.lwjgl.opengl.GL11.GL_POLYGON_OFFSET_FILL;
import static org.lwjgl.opengl.GL11.GL_RENDERER;
import static org.lwjgl.opengl.GL11.GL_RGBA;
import static org.lwjgl.opengl.GL11.GL_RGBA8;
import static org.lwjgl.opengl.GL11.GL_SCISSOR_TEST;
import static org.lwjgl.opengl.GL11.GL_SRC_ALPHA;
import static org.lwjgl.opengl.GL21.GL_SRGB8_ALPHA8;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_2D;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_BINDING_2D;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_MAG_FILTER;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_MIN_FILTER;
import static org.lwjgl.opengl.GL11.GL_TRIANGLES;
import static org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE;
import static org.lwjgl.opengl.GL11.GL_UNSIGNED_INT;
import static org.lwjgl.opengl.GL11.GL_VENDOR;
import static org.lwjgl.opengl.GL11.GL_VERSION;
import static org.lwjgl.opengl.GL11.GL_CCW;
import static org.lwjgl.opengl.GL11.glBindTexture;
import static org.lwjgl.opengl.GL11.glClear;
import static org.lwjgl.opengl.GL11.glClearColor;
import static org.lwjgl.opengl.GL11.glCullFace;
import static org.lwjgl.opengl.GL11.glDeleteTextures;
import static org.lwjgl.opengl.GL11.glDrawBuffer;
import static org.lwjgl.opengl.GL11.glDrawArrays;
import static org.lwjgl.opengl.GL11.glDrawElements;
import static org.lwjgl.opengl.GL11.glFrontFace;
import static org.lwjgl.opengl.GL11.glGenTextures;
import static org.lwjgl.opengl.GL11.glGetInteger;
import static org.lwjgl.opengl.GL11.glGetString;
import static org.lwjgl.opengl.GL11.glPolygonOffset;
import static org.lwjgl.opengl.GL11.glReadBuffer;
import static org.lwjgl.opengl.GL11.glTexImage2D;
import static org.lwjgl.opengl.GL11.glTexParameteri;
import static org.lwjgl.opengl.GL11.glViewport;
import static org.lwjgl.opengl.GL15.GL_ARRAY_BUFFER;
import static org.lwjgl.opengl.GL15.GL_ELEMENT_ARRAY_BUFFER;
import static org.lwjgl.opengl.GL15.GL_STATIC_DRAW;
import static org.lwjgl.opengl.GL15.glBindBuffer;
import static org.lwjgl.opengl.GL15.glBufferData;
import static org.lwjgl.opengl.GL15.glDeleteBuffers;
import static org.lwjgl.opengl.GL15.glGenBuffers;
import static org.lwjgl.opengl.GL11.GL_REPEAT;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_WRAP_S;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_WRAP_T;
import static org.lwjgl.opengl.GL13.GL_TEXTURE0;
import static org.lwjgl.opengl.GL13.glActiveTexture;
import static org.lwjgl.opengl.GL14.GL_TEXTURE_LOD_BIAS;
import static org.lwjgl.opengl.GL11.glBlendFunc;
import static org.lwjgl.opengl.GL11.glDepthMask;
import static org.lwjgl.opengl.GL11.glDisable;
import static org.lwjgl.opengl.GL11.glEnable;
import static org.lwjgl.opengl.GL11.glScissor;
import static org.lwjgl.opengl.GL11.glGetFloat;
import static org.lwjgl.opengl.GL11.glTexParameterf;
import static org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE;
import static org.lwjgl.opengl.EXTTextureFilterAnisotropic.GL_MAX_TEXTURE_MAX_ANISOTROPY_EXT;
import static org.lwjgl.opengl.EXTTextureFilterAnisotropic.GL_TEXTURE_MAX_ANISOTROPY_EXT;
import static org.lwjgl.opengl.GL20.GL_COMPILE_STATUS;
import static org.lwjgl.opengl.GL20.GL_FRAGMENT_SHADER;
import static org.lwjgl.opengl.GL20.GL_LINK_STATUS;
import static org.lwjgl.opengl.GL20.GL_VERTEX_SHADER;
import static org.lwjgl.opengl.GL20.glAttachShader;
import static org.lwjgl.opengl.GL20.glBindAttribLocation;
import static org.lwjgl.opengl.GL20.glCompileShader;
import static org.lwjgl.opengl.GL20.glCreateProgram;
import static org.lwjgl.opengl.GL20.glCreateShader;
import static org.lwjgl.opengl.GL20.glDeleteProgram;
import static org.lwjgl.opengl.GL20.glDeleteShader;
import static org.lwjgl.opengl.GL20.glDetachShader;
import static org.lwjgl.opengl.GL20.glGetProgramInfoLog;
import static org.lwjgl.opengl.GL20.glGetProgrami;
import static org.lwjgl.opengl.GL20.glGetShaderInfoLog;
import static org.lwjgl.opengl.GL20.glGetShaderi;
import static org.lwjgl.opengl.GL20.glGetUniformLocation;
import static org.lwjgl.opengl.GL20.glLinkProgram;
import static org.lwjgl.opengl.GL20.glShaderSource;
import static org.lwjgl.opengl.GL20.glUniform1f;
import static org.lwjgl.opengl.GL20.glUniform1i;
import static org.lwjgl.opengl.GL20.glUniform3f;
import static org.lwjgl.opengl.GL20.glUniformMatrix4fv;
import static org.lwjgl.opengl.GL20.glUniformMatrix3fv;
import static org.lwjgl.opengl.GL20.glUseProgram;
import static org.lwjgl.opengl.GL20.glVertexAttribPointer;
import static org.lwjgl.opengl.GL14.GL_DEPTH_COMPONENT24;
import static org.lwjgl.opengl.GL30.GL_DEPTH_ATTACHMENT;
import static org.lwjgl.opengl.GL30.GL_COLOR_ATTACHMENT0;
import static org.lwjgl.opengl.GL30.GL_DRAW_FRAMEBUFFER;
import static org.lwjgl.opengl.GL30.GL_DRAW_FRAMEBUFFER_BINDING;
import static org.lwjgl.opengl.GL30.GL_FRAMEBUFFER;
import static org.lwjgl.opengl.GL30.GL_FRAMEBUFFER_COMPLETE;
import static org.lwjgl.opengl.GL30.GL_FRAMEBUFFER_SRGB;
import static org.lwjgl.opengl.GL30.GL_MAX_RENDERBUFFER_SIZE;
import static org.lwjgl.opengl.GL30.GL_MAX_SAMPLES;
import static org.lwjgl.opengl.GL30.GL_READ_FRAMEBUFFER;
import static org.lwjgl.opengl.GL30.GL_READ_FRAMEBUFFER_BINDING;
import static org.lwjgl.opengl.GL30.GL_RENDERBUFFER;
import static org.lwjgl.opengl.GL30.GL_RENDERBUFFER_BINDING;
import static org.lwjgl.opengl.GL30.GL_RGBA16F;
import static org.lwjgl.opengl.GL30.glBindFramebuffer;
import static org.lwjgl.opengl.GL30.glBindRenderbuffer;
import static org.lwjgl.opengl.GL30.glBindVertexArray;
import static org.lwjgl.opengl.GL30.glBlitFramebuffer;
import static org.lwjgl.opengl.GL30.glCheckFramebufferStatus;
import static org.lwjgl.opengl.GL30.glDeleteFramebuffers;
import static org.lwjgl.opengl.GL30.glDeleteRenderbuffers;
import static org.lwjgl.opengl.GL30.glDeleteVertexArrays;
import static org.lwjgl.opengl.GL30.glFramebufferTexture2D;
import static org.lwjgl.opengl.GL30.glFramebufferRenderbuffer;
import static org.lwjgl.opengl.GL30.glGenFramebuffers;
import static org.lwjgl.opengl.GL30.glGenRenderbuffers;
import static org.lwjgl.opengl.GL30.glGenVertexArrays;
import static org.lwjgl.opengl.GL30.glGenerateMipmap;
import static org.lwjgl.opengl.GL30.glRenderbufferStorage;
import static org.lwjgl.opengl.GL30.glRenderbufferStorageMultisample;
import static org.lwjgl.system.MemoryUtil.NULL;

/**
 * The desktop backend: GLFW window + OpenGL 3.3 core, via LWJGL.
 *
 * <p>Spike Issue 03: this is the <em>first</em> implementation of
 * {@link RenderBackend} and the proof that the interface works —
 * the spike shader pair compiles and links through it (see
 * {@code RenderBackendIntegrationTest}). It requests a 3.3 core
 * context, which is the Phase 2 minimum the plan decided in
 * Chapter 00: the existing triangle's 3.2 context cannot compile
 * {@code #version 330 core} shaders, so the backend, not the
 * triangle, is where the version moves.</p>
 *
 * <p>Vertex attribute locations follow the existing layout:
 * positions 0 ({@code AttributeList.POSITIONS}); normals 1 and UVs
 * 2 when present. Issue 08 should promote 1 and 2 into
 * {@code AttributeList} instead of leaving them as literals here.</p>
 *
 * <p>One context at a time: {@link Context#close()} destroys the
 * window and terminates GLFW, as {@code RenderManager} does today.
 * Handles are registered with {@code GpuResourceTracker} so a
 * leaked handle is visible in the shutdown log (ADR 0010).</p>
 */
public class DesktopGlBackend implements RenderBackend {

    private static final Logger LOGGER = LoggerFactory.getLogger(DesktopGlBackend.class);

    private static final int MAJOR_VERSION = 3;
    private static final int MINOR_VERSION = 3;

    private static final int POSITION_LOCATION = 0;
    private static final int NORMAL_LOCATION = 1;
    private static final int UV_LOCATION = 2;

    private record MeshInfo(int vao, int vertexCount, int indexCount, java.util.List<Integer> vbos) {
    }

    private final Map<Integer, MeshInfo> meshes = new HashMap<>();

    /** MSAA requests already warned about when clamped to the device limit (§7.3). */
    private final java.util.Set<Integer> warnedMsaaClamp = new java.util.HashSet<>();

    @Override
    public BackendKind kind() {
        return BackendKind.DESKTOP_GL;
    }

    @Override
    public GlslDialect glslDialect() {
        return GlslDialect.DESKTOP_330_CORE;
    }

    /** Texture quality (Chapter 07 §7.3): the LOD bias new uploads get (LOW: +1.0, half res). */
    private float textureLodBias;

    /** Texture quality (Chapter 07 §7.3): the anisotropy cap new uploads get (ULTRA: 8×). */
    private float maxAnisotropy = 8.0f;

    @Override
    public void setTextureLodBias(float bias) {
        textureLodBias = bias;
    }

    @Override
    public void setMaxAnisotropy(float max) {
        maxAnisotropy = Math.max(1.0f, max);
    }

    @Override
    public Context createContext(int width, int height, String title, boolean visible) {
        // The 4-argument form keeps the old behaviour (VSync
        // on); callers with video settings use the overload
        // below so the setting is honoured from the first
        // frame (Chapter 07 §7.5).
        return createContext(width, height, title, visible, true);
    }

    /**
     * Creates a window and makes its GL context current on
     * this thread, with VSync from the video settings
     * (Chapter 07 §7.5) instead of the old hardcoded
     * {@code glfwSwapInterval(1)}.
     */
    public Context createContext(int width, int height, String title, boolean visible, boolean vsync) {
        if (!glfwInit()) {
            throw new IllegalStateException("Unable to initialize GLFW");
        }
        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_VISIBLE, visible ? GLFW_TRUE : GLFW_FALSE);
        glfwWindowHint(GLFW_RESIZABLE, GLFW_TRUE);
        // The PBR renderer outputs linear colour and relies on
        // GL_FRAMEBUFFER_SRGB to encode it — but that conversion
        // only happens for an sRGB-capable framebuffer, so the
        // window must ask for one (Chapter 03 §3.7). Without
        // this hint the enable is a no-op and the picture comes
        // out dark.
        glfwWindowHint(GLFW_SRGB_CAPABLE, GLFW_TRUE);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, MAJOR_VERSION);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, MINOR_VERSION);
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
        glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);

        long window = glfwCreateWindow(width, height, title, NULL, NULL);
        if (window == NULL) {
            glfwTerminate();
            throw new IllegalStateException("Failed to create the GLFW window");
        }
        glfwMakeContextCurrent(window);
        glfwSwapInterval(vsync ? 1 : 0);
        if (visible) {
            glfwShowWindow(window);
        }
        GL.createCapabilities();
        glViewport(0, 0, width, height);
        LOGGER.info("DesktopGL context: OpenGL {}, vendor {}, renderer {}",
                glGetString(GL_VERSION), glGetString(GL_VENDOR), glGetString(GL_RENDERER));
        return new GlContext(window);
    }

    @Override
    public int compileShader(ShaderStage stage, String shaderBody) {
        String source = glslDialect().prepare(stage, shaderBody);
        int type = stage == ShaderStage.VERTEX ? GL_VERTEX_SHADER : GL_FRAGMENT_SHADER;
        int shader = glCreateShader(type);
        glShaderSource(shader, source);
        glCompileShader(shader);
        if (glGetShaderi(shader, GL_COMPILE_STATUS) == 0) {
            String log = glGetShaderInfoLog(shader);
            glDeleteShader(shader);
            throw new ShaderCompileException(kind(), stage, log);
        }
        return shader;
    }

    @Override
    public int linkProgram(int vertexShader, int fragmentShader,
                           Map<String, Integer> attributeLocations) {
        int program = glCreateProgram();
        GpuResourceTracker.register("program", program);
        glAttachShader(program, vertexShader);
        glAttachShader(program, fragmentShader);
        for (Map.Entry<String, Integer> binding : attributeLocations.entrySet()) {
            glBindAttribLocation(program, binding.getValue(), binding.getKey());
        }
        glLinkProgram(program);
        glDetachShader(program, vertexShader);
        glDetachShader(program, fragmentShader);
        glDeleteShader(vertexShader);
        glDeleteShader(fragmentShader);
        if (glGetProgrami(program, GL_LINK_STATUS) == 0) {
            String log = glGetProgramInfoLog(program);
            glDeleteProgram(program);
            GpuResourceTracker.unregister("program", program);
            throw new ShaderCompileException(kind(), "program link", log);
        }
        return program;
    }

    @Override
    public void useProgram(int program) {
        glUseProgram(program);
    }

    @Override
    public void deleteProgram(int program) {
        glUseProgram(0);
        glDeleteProgram(program);
        GpuResourceTracker.unregister("program", program);
    }

    @Override
    public void setMat4(int program, String name, float[] columnMajorMatrix) {
        if (columnMajorMatrix.length != 16) {
            throw new IllegalArgumentException("A mat4 needs 16 floats, got " + columnMajorMatrix.length);
        }
        int location = glGetUniformLocation(program, name);
        if (location < 0) {
            return;
        }
        java.nio.FloatBuffer buffer = org.lwjgl.BufferUtils.createFloatBuffer(16);
        buffer.put(columnMajorMatrix).flip();
        glUniformMatrix4fv(location, false, buffer);
    }

    @Override
    public void setMat3(int program, String name, float[] columnMajorMatrix) {
        if (columnMajorMatrix.length != 9) {
            throw new IllegalArgumentException("A mat3 needs 9 floats, got " + columnMajorMatrix.length);
        }
        int location = glGetUniformLocation(program, name);
        if (location < 0) {
            return;
        }
        java.nio.FloatBuffer buffer = org.lwjgl.BufferUtils.createFloatBuffer(9);
        buffer.put(columnMajorMatrix).flip();
        glUniformMatrix3fv(location, false, buffer);
    }

    @Override
    public void setInt(int program, String name, int value) {
        int location = glGetUniformLocation(program, name);
        if (location >= 0) {
            glUniform1i(location, value);
        }
    }

    @Override
    public void setFloat(int program, String name, float value) {
        int location = glGetUniformLocation(program, name);
        if (location >= 0) {
            glUniform1f(location, value);
        }
    }

    @Override
    public void setVec3(int program, String name, float x, float y, float z) {
        int location = glGetUniformLocation(program, name);
        if (location >= 0) {
            glUniform3f(location, x, y, z);
        }
    }

    @Override
    public void bindTexture(int texture, int unit) {
        glActiveTexture(GL_TEXTURE0 + unit);
        glBindTexture(GL_TEXTURE_2D, texture);
    }

    @Override
    public void setDepthTest(boolean enabled) {
        if (enabled) {
            glEnable(GL_DEPTH_TEST);
        } else {
            glDisable(GL_DEPTH_TEST);
        }
    }

    @Override
    public void setDepthMask(boolean write) {
        glDepthMask(write);
    }

    @Override
    public void setBlending(boolean enabled) {
        if (enabled) {
            glEnable(GL_BLEND);
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        } else {
            glDisable(GL_BLEND);
        }
    }

    @Override
    public void setScissor(int x, int y, int width, int height) {
        glEnable(GL_SCISSOR_TEST);
        glScissor(x, y, Math.max(0, width), Math.max(0, height));
    }

    @Override
    public void clearScissor() {
        glDisable(GL_SCISSOR_TEST);
    }

    @Override
    public void setFramebufferSrgb(boolean enabled) {
        if (enabled) {
            glEnable(GL_FRAMEBUFFER_SRGB);
        } else {
            glDisable(GL_FRAMEBUFFER_SRGB);
        }
    }

    @Override
    public void setCullFace(boolean enabled) {
        if (enabled) {
            glEnable(GL_CULL_FACE);
            glCullFace(GL_BACK);
            glFrontFace(GL_CCW);
        } else {
            glDisable(GL_CULL_FACE);
        }
    }

    @Override
    public void setPolygonOffset(boolean enabled, float factor, float units) {
        if (enabled) {
            glEnable(GL_POLYGON_OFFSET_FILL);
            glPolygonOffset(factor, units);
        } else {
            glDisable(GL_POLYGON_OFFSET_FILL);
        }
    }

    @Override
    public ShadowMap createShadowMap(int size) {
        int maxSize = glGetInteger(GL_MAX_TEXTURE_SIZE);
        if (size <= 0 || size > maxSize) {
            throw new IllegalArgumentException(
                    "Shadow map size must be between 1 and the device limit " + maxSize + ", got " + size);
        }
        int texture = glGenTextures();
        GpuResourceTracker.register("texture", texture);
        glBindTexture(GL_TEXTURE_2D, texture);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_DEPTH_COMPONENT24, size, size, 0,
                GL_DEPTH_COMPONENT, GL_UNSIGNED_INT, (ByteBuffer) null);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);

        int framebuffer = glGenFramebuffers();
        GpuResourceTracker.register("framebuffer", framebuffer);
        glBindFramebuffer(GL_FRAMEBUFFER, framebuffer);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_TEXTURE_2D, texture, 0);
        glDrawBuffer(GL_NONE);
        glReadBuffer(GL_NONE);
        int status = glCheckFramebufferStatus(GL_FRAMEBUFFER);
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        glBindTexture(GL_TEXTURE_2D, 0);
        if (status != GL_FRAMEBUFFER_COMPLETE) {
            glDeleteFramebuffers(framebuffer);
            GpuResourceTracker.unregister("framebuffer", framebuffer);
            glDeleteTextures(texture);
            GpuResourceTracker.unregister("texture", texture);
            throw new IllegalStateException("Shadow framebuffer is incomplete (status 0x"
                    + Integer.toHexString(status) + ")");
        }
        return new ShadowMap(framebuffer, texture, size);
    }

    @Override
    public void beginShadowMap(ShadowMap shadowMap) {
        glBindFramebuffer(GL_FRAMEBUFFER, shadowMap.framebuffer());
        glViewport(0, 0, shadowMap.size(), shadowMap.size());
        glClear(GL_DEPTH_BUFFER_BIT);
    }

    @Override
    public void endShadowMap() {
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
    }

    @Override
    public void deleteShadowMap(ShadowMap shadowMap) {
        glDeleteFramebuffers(shadowMap.framebuffer());
        GpuResourceTracker.unregister("framebuffer", shadowMap.framebuffer());
        deleteTexture(shadowMap.texture());
    }

    @Override
    public RenderTarget createRenderTarget(int width, int height, int samples, boolean depthBuffer) {
        if (width <= 0 || height <= 0 || samples < 0 || samples == 1) {
            throw new IllegalArgumentException("Invalid render target size or sample count");
        }
        int maxSize = glGetInteger(GL_MAX_RENDERBUFFER_SIZE);
        if (width > maxSize || height > maxSize) {
            throw new IllegalArgumentException(
                    "Render target dimensions exceed the device limit " + maxSize + ": "
                            + width + "x" + height);
        }
        int maxSamples = glGetInteger(GL_MAX_SAMPLES);
        if (samples > maxSamples) {
            // Chapter 07 §7.3: ULTRA asks for 8× MSAA, but a
            // device may only support 4× (llvmpipe) — clamping
            // here, with a WARN, beats crashing the game the
            // moment a player picks ULTRA on such hardware.
            // The effective sample count is what the settings
            // report; the requested one is what the player
            // asked for.
            if (warnedMsaaClamp.add(samples)) {
                LOGGER.warn("MSAA {}x exceeds the device limit {}x; clamping to {}x",
                        samples, maxSamples, Math.max(0, maxSamples < 2 ? 0 : maxSamples));
            }
            samples = maxSamples < 2 ? 0 : maxSamples;
        }

        int previousDrawFramebuffer = glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING);
        int previousReadFramebuffer = glGetInteger(GL_READ_FRAMEBUFFER_BINDING);
        int previousTexture = glGetInteger(GL_TEXTURE_BINDING_2D);
        int previousRenderbuffer = glGetInteger(GL_RENDERBUFFER_BINDING);
        int framebuffer = 0;
        int colorTexture = 0;
        int colorRenderbuffer = 0;
        int depthRenderbuffer = 0;
        try {
            framebuffer = glGenFramebuffers();
            GpuResourceTracker.register("framebuffer", framebuffer);
            glBindFramebuffer(GL_FRAMEBUFFER, framebuffer);
            if (samples == 0) {
                colorTexture = glGenTextures();
                GpuResourceTracker.register("texture", colorTexture);
                glBindTexture(GL_TEXTURE_2D, colorTexture);
                glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA16F, width, height, 0,
                        GL_RGBA, GL_FLOAT, (ByteBuffer) null);
                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
                glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0,
                        GL_TEXTURE_2D, colorTexture, 0);
            } else {
                colorRenderbuffer = glGenRenderbuffers();
                GpuResourceTracker.register("renderbuffer", colorRenderbuffer);
                glBindRenderbuffer(GL_RENDERBUFFER, colorRenderbuffer);
                glRenderbufferStorageMultisample(
                        GL_RENDERBUFFER, samples, GL_RGBA16F, width, height);
                glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0,
                        GL_RENDERBUFFER, colorRenderbuffer);
            }

            if (depthBuffer) {
                depthRenderbuffer = glGenRenderbuffers();
                GpuResourceTracker.register("renderbuffer", depthRenderbuffer);
                glBindRenderbuffer(GL_RENDERBUFFER, depthRenderbuffer);
                if (samples == 0) {
                    glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH_COMPONENT24, width, height);
                } else {
                    glRenderbufferStorageMultisample(
                            GL_RENDERBUFFER, samples, GL_DEPTH_COMPONENT24, width, height);
                }
                glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT,
                        GL_RENDERBUFFER, depthRenderbuffer);
            }

            glDrawBuffer(GL_COLOR_ATTACHMENT0);
            glReadBuffer(GL_COLOR_ATTACHMENT0);
            int status = glCheckFramebufferStatus(GL_FRAMEBUFFER);
            if (status != GL_FRAMEBUFFER_COMPLETE) {
                throw new IllegalStateException("HDR framebuffer is incomplete (status 0x"
                        + Integer.toHexString(status) + ")");
            }
            return new RenderTarget(framebuffer, colorTexture, colorRenderbuffer, depthRenderbuffer,
                    width, height, samples);
        } catch (RuntimeException | Error failure) {
            deleteRenderTargetObjects(framebuffer, colorTexture, colorRenderbuffer, depthRenderbuffer);
            throw failure;
        } finally {
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER, previousDrawFramebuffer);
            glBindFramebuffer(GL_READ_FRAMEBUFFER, previousReadFramebuffer);
            glBindTexture(GL_TEXTURE_2D, previousTexture);
            glBindRenderbuffer(GL_RENDERBUFFER, previousRenderbuffer);
        }
    }

    @Override
    public void bindRenderTarget(RenderTarget renderTarget) {
        if (renderTarget == null) {
            throw new IllegalArgumentException("Render target must not be null");
        }
        glBindFramebuffer(GL_FRAMEBUFFER, renderTarget.framebuffer());
        glViewport(0, 0, renderTarget.width(), renderTarget.height());
    }

    @Override
    public void bindDefaultFramebuffer(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Default framebuffer dimensions must be positive");
        }
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        glViewport(0, 0, width, height);
    }

    @Override
    public void resolveRenderTarget(RenderTarget source, RenderTarget destination) {
        if (source == null || destination == null || !source.multisampled() || destination.multisampled()
                || source.width() != destination.width() || source.height() != destination.height()) {
            throw new IllegalArgumentException("Resolve requires matching multisample and single-sample targets");
        }
        int previousDrawFramebuffer = glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING);
        int previousReadFramebuffer = glGetInteger(GL_READ_FRAMEBUFFER_BINDING);
        try {
            glBindFramebuffer(GL_READ_FRAMEBUFFER, source.framebuffer());
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER, destination.framebuffer());
            glBlitFramebuffer(0, 0, source.width(), source.height(),
                    0, 0, destination.width(), destination.height(),
                    GL_COLOR_BUFFER_BIT, GL_NEAREST);
        } finally {
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER, previousDrawFramebuffer);
            glBindFramebuffer(GL_READ_FRAMEBUFFER, previousReadFramebuffer);
        }
    }

    @Override
    public void deleteRenderTarget(RenderTarget renderTarget) {
        if (renderTarget == null) {
            return;
        }
        deleteRenderTargetObjects(renderTarget.framebuffer(), renderTarget.colorTexture(),
                renderTarget.colorRenderbuffer(), renderTarget.depthRenderbuffer());
    }

    private void deleteRenderTargetObjects(int framebuffer, int colorTexture,
                                           int colorRenderbuffer, int depthRenderbuffer) {
        if (framebuffer > 0) {
            glDeleteFramebuffers(framebuffer);
            GpuResourceTracker.unregister("framebuffer", framebuffer);
        }
        if (colorTexture > 0) {
            deleteTexture(colorTexture);
        }
        if (colorRenderbuffer > 0) {
            glDeleteRenderbuffers(colorRenderbuffer);
            GpuResourceTracker.unregister("renderbuffer", colorRenderbuffer);
        }
        if (depthRenderbuffer > 0) {
            glDeleteRenderbuffers(depthRenderbuffer);
            GpuResourceTracker.unregister("renderbuffer", depthRenderbuffer);
        }
    }

    @Override
    public int uploadTexture(TextureSpec spec, ByteBuffer pixels) {
        int expected = spec.width() * spec.height() * 4;
        if (pixels.remaining() != expected) {
            throw new IllegalArgumentException("Texture pixels must be "
                    + expected + " bytes (RGBA8) for " + spec.width() + "x" + spec.height()
                    + ", got " + pixels.remaining());
        }
        int previousBinding = glGetInteger(GL_TEXTURE_BINDING_2D);
        int texture = glGenTextures();
        GpuResourceTracker.register("texture", texture);
        try {
            glBindTexture(GL_TEXTURE_2D, texture);
            int internalFormat = spec.srgb() ? GL_SRGB8_ALPHA8 : GL_RGBA8;
            glTexImage2D(GL_TEXTURE_2D, 0, internalFormat, spec.width(), spec.height(),
                    0, GL_RGBA, GL_UNSIGNED_BYTE, pixels);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_REPEAT);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_REPEAT);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
            // Mipmaps so a texture viewed at an angle or from far away
            // does not shimmer (Chapter 03 §3.7). The anisotropy is
            // capped at the video setting (ULTRA: 8x — a higher value
            // costs fill rate for a gain the reference scenes do not
            // need), and the LOD bias is the LOW preset's half-res
            // mip bias (Chapter 07 §7.3).
            glGenerateMipmap(GL_TEXTURE_2D);
            if (textureLodBias != 0.0f) {
                glTexParameterf(GL_TEXTURE_2D, GL_TEXTURE_LOD_BIAS, textureLodBias);
            }
            if (GL.getCapabilities().GL_EXT_texture_filter_anisotropic) {
                float max = glGetFloat(GL_MAX_TEXTURE_MAX_ANISOTROPY_EXT);
                glTexParameterf(GL_TEXTURE_2D, GL_TEXTURE_MAX_ANISOTROPY_EXT, Math.min(maxAnisotropy, max));
            }
        } finally {
            glBindTexture(GL_TEXTURE_2D, previousBinding);
        }
        return texture;
    }

    @Override
    public void deleteTexture(int texture) {
        glDeleteTextures(texture);
        GpuResourceTracker.unregister("texture", texture);
    }

    @Override
    public int createMesh(MeshData data) {
        int vao = glGenVertexArrays();
        GpuResourceTracker.register("VAO", vao);
        glBindVertexArray(vao);
        java.util.List<Integer> vbos = new java.util.ArrayList<>();
        vbos.add(uploadAttribute(POSITION_LOCATION, data.positions(), 3));
        if (data.normals() != null) {
            vbos.add(uploadAttribute(NORMAL_LOCATION, data.normals(), 3));
        }
        if (data.uvs() != null) {
            vbos.add(uploadAttribute(UV_LOCATION, data.uvs(), 2));
        }
        int indexCount = 0;
        if (data.indices() != null) {
            indexCount = data.indices().length;
            java.nio.IntBuffer buffer = org.lwjgl.BufferUtils.createIntBuffer(indexCount);
            buffer.put(data.indices()).flip();
            int ebo = glGenBuffers();
            GpuResourceTracker.register("VBO", ebo);
            vbos.add(ebo);
            glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, ebo);
            glBufferData(GL_ELEMENT_ARRAY_BUFFER, buffer, GL_STATIC_DRAW);
        }
        glBindVertexArray(0);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        meshes.put(vao, new MeshInfo(vao, data.vertexCount(), indexCount, vbos));
        return vao;
    }

    @Override
    public void deleteMesh(int mesh) {
        MeshInfo info = meshes.remove(mesh);
        if (info == null) {
            return;
        }
        for (int vbo : info.vbos()) {
            glDeleteBuffers(vbo);
            GpuResourceTracker.unregister("VBO", vbo);
        }
        glDeleteVertexArrays(mesh);
        GpuResourceTracker.unregister("VAO", mesh);
    }

    @Override
    public void drawMesh(int mesh) {
        MeshInfo info = meshes.get(mesh);
        if (info == null) {
            throw new IllegalArgumentException("Unknown mesh handle: " + mesh);
        }
        glBindVertexArray(mesh);
        if (info.indexCount() > 0) {
            glDrawElements(GL_TRIANGLES, info.indexCount(), GL_UNSIGNED_INT, 0);
        } else {
            glDrawArrays(GL_TRIANGLES, 0, info.vertexCount());
        }
        glBindVertexArray(0);
    }

    @Override
    public void clear(float red, float green, float blue, float alpha) {
        glClearColor(red, green, blue, alpha);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
    }

    @Override
    public String versionString() {
        return glGetString(GL_VERSION);
    }

    private static int uploadAttribute(int location, float[] data, int components) {
        java.nio.FloatBuffer buffer = org.lwjgl.BufferUtils.createFloatBuffer(data.length);
        buffer.put(data).flip();
        int vbo = glGenBuffers();
        GpuResourceTracker.register("VBO", vbo);
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glBufferData(GL_ARRAY_BUFFER, buffer, GL_STATIC_DRAW);
        glVertexAttribPointer(location, components, GL_FLOAT, false, 0, 0);
        org.lwjgl.opengl.GL20.glEnableVertexAttribArray(location);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        return vbo;
    }

    private static final class GlContext implements Context {
        private final long window;

        /** The windowed geometry, remembered across fullscreen/borderless so WINDOWED restores it (§7.4). */
        private int windowedX = 100;
        private int windowedY = 100;
        private int windowedWidth;
        private int windowedHeight;
        private boolean windowedGeometryKnown;

        /** The mode the window is in now; creation always makes a windowed window. */
        private int currentMode = WINDOW_MODE_WINDOWED;

        GlContext(long window) {
            this.window = window;
        }

        @Override
        public void setVsync(boolean vsync) {
            glfwSwapInterval(vsync ? 1 : 0);
        }

        @Override
        public void setWindowMode(int mode, int width, int height) {
            // Already in this mode: only resize a windowed
            // window, in place — a startup apply must not
            // move the window to a remembered position it
            // never had.
            if (mode == currentMode) {
                if (mode == WINDOW_MODE_WINDOWED) {
                    glfwSetWindowSize(window, width, height);
                }
                return;
            }
            long monitor = glfwGetPrimaryMonitor();
            if (mode == WINDOW_MODE_FULLSCREEN && monitor != 0) {
                rememberWindowedGeometry();
                org.lwjgl.glfw.GLFWVidMode videoMode = bestVideoMode(monitor, width, height);
                glfwSetWindowMonitor(window, monitor, 0, 0,
                        videoMode.width(), videoMode.height(), videoMode.refreshRate());
                currentMode = WINDOW_MODE_FULLSCREEN;
            } else if (mode == WINDOW_MODE_BORDERLESS && monitor != 0) {
                rememberWindowedGeometry();
                org.lwjgl.glfw.GLFWVidMode videoMode = glfwGetVideoMode(monitor);
                glfwSetWindowAttrib(window, GLFW_DECORATED, GLFW_FALSE);
                glfwSetWindowMonitor(window, 0, 0, 0,
                        videoMode.width(), videoMode.height(), GLFW_DONT_CARE);
                currentMode = WINDOW_MODE_BORDERLESS;
            } else {
                glfwSetWindowAttrib(window, GLFW_DECORATED, GLFW_TRUE);
                if (windowedGeometryKnown) {
                    glfwSetWindowMonitor(window, 0, windowedX, windowedY,
                            windowedWidth, windowedHeight, GLFW_DONT_CARE);
                } else {
                    glfwSetWindowMonitor(window, 0, windowedX, windowedY, width, height, GLFW_DONT_CARE);
                }
                currentMode = WINDOW_MODE_WINDOWED;
            }
        }

        @Override
        public List<VideoMode> supportedVideoModes() {
            long monitor = glfwGetPrimaryMonitor();
            if (monitor == 0) {
                return List.of();
            }
            org.lwjgl.glfw.GLFWVidMode.Buffer modes = glfwGetVideoModes(monitor);
            org.lwjgl.glfw.GLFWVidMode nativeMode = glfwGetVideoMode(monitor);
            List<VideoMode> result = new ArrayList<>();
            for (int i = 0; i < modes.capacity(); i++) {
                org.lwjgl.glfw.GLFWVidMode mode = modes.get(i);
                boolean recommended = nativeMode != null
                        && mode.width() == nativeMode.width()
                        && mode.height() == nativeMode.height()
                        && mode.refreshRate() == nativeMode.refreshRate();
                result.add(new VideoMode(mode.width(), mode.height(), mode.refreshRate(), recommended));
            }
            result.sort(Comparator.comparingInt((VideoMode mode) -> mode.width() * mode.height())
                    .thenComparingInt(VideoMode::refreshRateHz));
            return List.copyOf(result);
        }

        private void rememberWindowedGeometry() {
            if (windowedGeometryKnown) {
                return;
            }
            int[] x = new int[1];
            int[] y = new int[1];
            int[] w = new int[1];
            int[] h = new int[1];
            glfwGetWindowPos(window, x, y);
            glfwGetWindowSize(window, w, h);
            windowedX = x[0];
            windowedY = y[0];
            windowedWidth = w[0];
            windowedHeight = h[0];
            windowedGeometryKnown = true;
        }

        private static org.lwjgl.glfw.GLFWVidMode bestVideoMode(long monitor, int width, int height) {
            org.lwjgl.glfw.GLFWVidMode.Buffer modes = glfwGetVideoModes(monitor);
            org.lwjgl.glfw.GLFWVidMode best = null;
            for (int i = 0; i < modes.capacity(); i++) {
                org.lwjgl.glfw.GLFWVidMode mode = modes.get(i);
                if (best == null
                        || Math.abs(mode.width() * mode.height() - width * height)
                        < Math.abs(best.width() * best.height() - width * height)) {
                    best = mode;
                }
            }
            return best != null ? best : glfwGetVideoMode(monitor);
        }

        @Override
        public void makeCurrent() {
            glfwMakeContextCurrent(window);
            GL.createCapabilities();
        }

        @Override
        public void swapBuffers() {
            glfwSwapBuffers(window);
            glfwPollEvents();
        }

        @Override
        public boolean shouldClose() {
            return glfwWindowShouldClose(window);
        }

        @Override
        public void requestClose() {
            glfwSetWindowShouldClose(window, true);
        }

        @Override
        public void setShouldClose(boolean shouldClose) {
            glfwSetWindowShouldClose(window, shouldClose);
        }

        @Override
        public void setViewport(int x, int y, int width, int height) {
            glViewport(x, y, width, height);
        }

        @Override
        public void setTitle(String title) {
            glfwSetWindowTitle(window, title);
        }

        @Override
        public long windowHandle() {
            return window;
        }

        @Override
        public String versionString() {
            return glGetString(GL_VERSION);
        }

        @Override
        public int framebufferWidth() {
            int[] width = new int[1];
            int[] height = new int[1];
            glfwGetFramebufferSize(window, width, height);
            return width[0];
        }

        @Override
        public int framebufferHeight() {
            int[] width = new int[1];
            int[] height = new int[1];
            glfwGetFramebufferSize(window, width, height);
            return height[0];
        }

        @Override
        public void close() {
            glfwDestroyWindow(window);
            glfwTerminate();
        }
    }
}
