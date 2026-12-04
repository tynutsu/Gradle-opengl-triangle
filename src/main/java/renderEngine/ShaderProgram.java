package renderEngine;

import loader.GpuResourceTracker;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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
import static org.lwjgl.opengl.GL20.glLinkProgram;
import static org.lwjgl.opengl.GL20.glShaderSource;
import static org.lwjgl.opengl.GL20.glUseProgram;

/**
 * Minimal shader program: just enough for OpenGL 3.2 core profile.
 *
 * <p>Core profile has no default (fixed-function) shader, so drawing
 * without a program draws nothing at all. This program passes the
 * vertex position straight through and paints every fragment white,
 * which is all this triangle app needs. The triangle's colour is
 * therefore white (255, 255, 255), never the clear colour.</p>
 *
 * <p>The GLSL source lives in files, not in Java strings:
 * {@code src/main/resources/shaders/triangle-legacy.vert} and
 * {@code src/main/resources/shaders/triangle-legacy.frag}. This constructor
 * takes their classpath paths and loads them with
 * {@code getResourceAsStream}, failing clearly if a file is missing.</p>
 *
 * <p>Attribute locations: the shaders are GLSL 150, matching the
 * OpenGL 3.2 core context. Explicit attribute locations
 * ({@code layout(location = 0)}) need GLSL 330 / OpenGL 3.3, so they
 * cannot be used here - the driver rejects them with "shader input
 * explicit location requires GL_ARB_explicit_attrib_location
 * extension or GLSL 3.30". Instead the vertex shader declares a
 * plain {@code in vec3 position;} and the location is bound in code
 * with {@code glBindAttribLocation}, before linking, from the
 * {@code attributeLocations} map passed to the constructor.</p>
 */
public class ShaderProgram {

    private static final Logger LOGGER = LoggerFactory.getLogger(ShaderProgram.class);

    private final int programId;

    /**
     * @param vertexShaderPath   classpath path of the vertex shader,
     *                           e.g. "/shaders/triangle-legacy.vert"
     * @param fragmentShaderPath classpath path of the fragment shader,
     *                           e.g. "/shaders/triangle-legacy.frag"
     * @param attributeLocations vertex attribute name to location,
     *                           e.g. {"position": 0}; bound with
     *                           glBindAttribLocation before linking
     */
    public ShaderProgram(String vertexShaderPath, String fragmentShaderPath,
                         Map<String, Integer> attributeLocations) {
        int vertexShader = compileShader(GL_VERTEX_SHADER, loadSource(vertexShaderPath));
        int fragmentShader = compileShader(GL_FRAGMENT_SHADER, loadSource(fragmentShaderPath));
        programId = glCreateProgram();
        GpuResourceTracker.register("program", programId);
        glAttachShader(programId, vertexShader);
        glAttachShader(programId, fragmentShader);
        // Must happen before glLinkProgram: this is the GLSL 150 /
        // OpenGL 3.2 replacement for layout(location = ...) in the
        // vertex shader, which needs GLSL 330.
        for (Map.Entry<String, Integer> binding : attributeLocations.entrySet()) {
            glBindAttribLocation(programId, binding.getValue(), binding.getKey());
        }
        glLinkProgram(programId);
        if (glGetProgrami(programId, GL_LINK_STATUS) == 0) {
            throw new IllegalStateException(
                    "Failed to link shader program: " + glGetProgramInfoLog(programId));
        }
        LOGGER.info("Compiled and linked shader program {} ({} + {})",
                programId, vertexShaderPath, fragmentShaderPath);
        glDetachShader(programId, vertexShader);
        glDetachShader(programId, fragmentShader);
        glDeleteShader(vertexShader);
        glDeleteShader(fragmentShader);
    }

    public void use() {
        glUseProgram(programId);
    }

    /**
     * Uploads a 4x4 column-major matrix to a {@code mat4} uniform
     * (Phase 1: the entity world matrix, {@code modelMatrix} in the
     * triangle shader). A uniform the shader does not declare
     * (location -1) is silently ignored — the program is still
     * usable without it. Call after {@link #use()}.
     */
    public void setMat4(String name, float[] columnMajorMatrix) {
        if (columnMajorMatrix.length != 16) {
            throw new IllegalArgumentException("A mat4 needs 16 floats, got " + columnMajorMatrix.length);
        }
        int location = org.lwjgl.opengl.GL20.glGetUniformLocation(programId, name);
        if (location < 0) {
            return;
        }
        java.nio.FloatBuffer buffer = org.lwjgl.BufferUtils.createFloatBuffer(16);
        buffer.put(columnMajorMatrix).flip();
        org.lwjgl.opengl.GL20.glUniformMatrix4fv(location, false, buffer);
    }

    /** Deletes the program. Call while the GL context is still current. */
    public void cleanUp() {
        glUseProgram(0);
        glDeleteProgram(programId);
        GpuResourceTracker.unregister("program", programId);
    }

    /** Reads a shader file from the classpath, or fails with a clear message. */
    private static String loadSource(String resourcePath) {
        try (InputStream in = ShaderProgram.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new IllegalStateException(
                        "Shader resource not found on the classpath: " + resourcePath
                        + " (expected under src/main/resources)");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Failed to read shader resource: " + resourcePath, e);
        }
    }

    private static int compileShader(int type, String source) {
        int shader = glCreateShader(type);
        glShaderSource(shader, source);
        glCompileShader(shader);
        if (glGetShaderi(shader, GL_COMPILE_STATUS) == 0) {
            throw new IllegalStateException(
                    "Failed to compile shader: " + glGetShaderInfoLog(shader));
        }
        return shader;
    }
}
