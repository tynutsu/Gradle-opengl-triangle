package core.render;

import java.nio.ByteBuffer;
import java.util.Objects;

/**
 * Platform boundary for rendering. Implementations own all native context and
 * graphics API calls; callers deal only in backend-provided handles and data.
 *
 * <p>Each implementation selects the matching shader source variant for its
 * context before compiling. Desktop OpenGL uses GLSL 330 core; OpenGL ES uses
 * GLSL 300 es. No graphics API types appear in this contract.</p>
 */
public interface RenderBackend<ProgramHandle, TextureHandle, MeshHandle> extends AutoCloseable {

    void createContext(ContextConfig config);

    ShaderDialect shaderDialect();

    ProgramHandle compileProgram(ShaderProgramSource sources);

    void deleteProgram(ProgramHandle program);

    TextureHandle uploadTexture(TextureData texture);

    void deleteTexture(TextureHandle texture);

    void submit(DrawCommand<ProgramHandle, TextureHandle, MeshHandle> command);

    boolean isCloseRequested();

    void present();

    @Override
    void close();

    enum ShaderDialect {
        DESKTOP_GL_330,
        OPENGL_ES_300
    }

    enum TextureFormat {
        R8(1),
        RGB8(3),
        RGBA8(4),
        RGBA8_SRGB(4);

        private final int bytesPerPixel;

        TextureFormat(int bytesPerPixel) {
            this.bytesPerPixel = bytesPerPixel;
        }
    }

    record ContextConfig(int width, int height, String title, boolean vsync) {
        public ContextConfig {
            if (width <= 0 || height <= 0) {
                throw new IllegalArgumentException("Context dimensions must be positive");
            }
            if (title == null || title.isBlank()) {
                throw new IllegalArgumentException("Context title must not be blank");
            }
        }
    }

    /** One shader stage's source variants, kept together to prevent profile mixing. */
    record ShaderSourceVariants(String desktopGl330, String openGles300) {
        public ShaderSourceVariants {
            requireSource(desktopGl330, "desktop GLSL 330 core");
            requireSource(openGles300, "OpenGL ES GLSL 300 es");
        }

        public String forDialect(ShaderDialect dialect) {
            return switch (Objects.requireNonNull(dialect, "dialect")) {
                case DESKTOP_GL_330 -> desktopGl330;
                case OPENGL_ES_300 -> openGles300;
            };
        }
    }

    record ShaderProgramSource(ShaderSourceVariants vertex, ShaderSourceVariants fragment) {
        public ShaderProgramSource {
            Objects.requireNonNull(vertex, "vertex");
            Objects.requireNonNull(fragment, "fragment");
        }

        public ShaderPair forDialect(ShaderDialect dialect) {
            return new ShaderPair(vertex.forDialect(dialect), fragment.forDialect(dialect));
        }
    }

    record ShaderPair(String vertex, String fragment) {
        public ShaderPair {
            requireSource(vertex, "vertex shader");
            requireSource(fragment, "fragment shader");
        }
    }

    /**
     * Pixel data is tightly packed in row-major order, with the top row first.
     * Backends must consume the read-only buffer during
     * {@link #uploadTexture(TextureData)} and must not retain it after that
     * call returns.
     */
    record TextureData(int width, int height, TextureFormat format, ByteBuffer pixels) {
        public TextureData {
            if (width <= 0 || height <= 0) {
                throw new IllegalArgumentException("Texture dimensions must be positive");
            }
            Objects.requireNonNull(format, "format");
            Objects.requireNonNull(pixels, "pixels");
            int expectedBytes = Math.multiplyExact(
                    Math.multiplyExact(width, height), format.bytesPerPixel);
            if (pixels.remaining() != expectedBytes) {
                throw new IllegalArgumentException(
                        "Expected " + expectedBytes + " pixel bytes, got " + pixels.remaining());
            }
            pixels = pixels.asReadOnlyBuffer();
        }
    }

    /**
     * Mesh handles are supplied by the mesh-resource layer; defining mesh
     * creation/upload is outside this interface spike.
     */
    record DrawCommand<ProgramHandle, TextureHandle, MeshHandle>(
            ProgramHandle program, MeshHandle mesh, TextureHandle texture, float[] modelMatrix) {
        public DrawCommand {
            Objects.requireNonNull(program, "program");
            Objects.requireNonNull(mesh, "mesh");
            Objects.requireNonNull(texture, "texture");
            Objects.requireNonNull(modelMatrix, "modelMatrix");
            if (modelMatrix.length != 16) {
                throw new IllegalArgumentException(
                        "A model matrix needs 16 floats, got " + modelMatrix.length);
            }
            modelMatrix = modelMatrix.clone();
        }

        @Override
        public float[] modelMatrix() {
            return modelMatrix.clone();
        }
    }

    private static void requireSource(String source, String description) {
        if (source == null || source.isBlank()) {
            throw new IllegalArgumentException(description + " source must not be blank");
        }
    }
}
