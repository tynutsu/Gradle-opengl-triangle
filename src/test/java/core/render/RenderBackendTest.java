package core.render;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("unit")
class RenderBackendTest {

    @Test
    void shaderProgramSourceSelectsMatchingDesktopAndEsVariants() {
        RenderBackend.ShaderProgramSource sources = new RenderBackend.ShaderProgramSource(
                new RenderBackend.ShaderSourceVariants(
                        "#version 330 core\nvoid main() {}", "#version 300 es\nvoid main() {}"),
                new RenderBackend.ShaderSourceVariants(
                        "#version 330 core\nout vec4 color;", "#version 300 es\nprecision mediump float;"));

        RenderBackend.ShaderPair desktop =
                sources.forDialect(RenderBackend.ShaderDialect.DESKTOP_GL_330);
        RenderBackend.ShaderPair es =
                sources.forDialect(RenderBackend.ShaderDialect.OPENGL_ES_300);

        assertTrue(desktop.vertex().startsWith("#version 330 core"));
        assertTrue(desktop.fragment().startsWith("#version 330 core"));
        assertTrue(es.vertex().startsWith("#version 300 es"));
        assertTrue(es.fragment().startsWith("#version 300 es"));
    }

    @Test
    void textureDataRequiresExactPixelPayloadAndExposesReadOnlyBuffer() {
        ByteBuffer pixels = ByteBuffer.allocate(4);

        RenderBackend.TextureData texture =
                new RenderBackend.TextureData(1, 1, RenderBackend.TextureFormat.RGBA8, pixels);

        assertTrue(texture.pixels().isReadOnly());
        assertEquals(4, texture.pixels().remaining());
        assertThrows(IllegalArgumentException.class, () ->
                new RenderBackend.TextureData(
                        2, 1, RenderBackend.TextureFormat.RGBA8, ByteBuffer.allocate(4)));
    }

    @Test
    void drawCommandCopiesModelMatrixAtInputAndOutputBoundaries() {
        float[] matrix = new float[16];
        matrix[0] = 1.0f;
        RenderBackend.DrawCommand<String, String, String> command =
                new RenderBackend.DrawCommand<>("program", "mesh", "texture", matrix);

        matrix[0] = 2.0f;
        float[] returnedMatrix = command.modelMatrix();
        returnedMatrix[0] = 3.0f;

        assertEquals(1.0f, command.modelMatrix()[0]);
        assertFalse(command.modelMatrix() == returnedMatrix);
    }

}
