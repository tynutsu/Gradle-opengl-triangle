package core.render;

import core.render.RenderBackend.BackendKind;
import core.render.RenderBackend.ShaderStage;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the shader-version split is pure string work — no GL
 * context needed — so it is tested here, fast, with no display.
 * Spike Issue 03: the split is proven when the same body produces
 * two different compilable sources, differing only in the header
 * the backend prepends, and when a body that breaks the shared
 * subset is rejected instead of silently compiling on one backend
 * and failing on the other.
 */
@Tag("unit")
class RenderBackendTest {

    private static final String VERTEX_BODY =
            "in vec3 position;\nuniform mat4 modelMatrix;\n"
            + "void main() { gl_Position = modelMatrix * vec4(position, 1.0); }\n";
    private static final String FRAGMENT_BODY =
            "out vec4 fragColor;\nvoid main() { fragColor = vec4(1.0, 1.0, 1.0, 1.0); }\n";

    @Test
    void desktopDialectHeaderIsVersion330CoreOnly() {
        assertEquals("#version 330 core", GlslDialect.DESKTOP_330_CORE.vertexHeader());
        assertEquals("#version 330 core", GlslDialect.DESKTOP_330_CORE.fragmentHeader());
    }

    @Test
    void glesDialectHeaderIsVersion300EsWithPrecisionLines() {
        assertEquals("#version 300 es\nprecision highp float;",
                GlslDialect.GLES_300_ES.vertexHeader());
        assertEquals("#version 300 es\nprecision mediump float;\nprecision mediump sampler2D;",
                GlslDialect.GLES_300_ES.fragmentHeader());
    }

    @Test
    void sameBodyProducesTwoSourcesDifferingOnlyInTheHeader() {
        String desktopVert = GlslDialect.DESKTOP_330_CORE.prepare(ShaderStage.VERTEX, VERTEX_BODY);
        String glesVert = GlslDialect.GLES_300_ES.prepare(ShaderStage.VERTEX, VERTEX_BODY);
        String desktopFrag = GlslDialect.DESKTOP_330_CORE.prepare(ShaderStage.FRAGMENT, FRAGMENT_BODY);
        String glesFrag = GlslDialect.GLES_300_ES.prepare(ShaderStage.FRAGMENT, FRAGMENT_BODY);

        // The isolation proof: each source is exactly its backend's
        // header followed by the same body, byte for byte.
        assertEquals("#version 330 core\n" + VERTEX_BODY, desktopVert);
        assertEquals("#version 300 es\nprecision highp float;\n" + VERTEX_BODY, glesVert);
        assertEquals("#version 330 core\n" + FRAGMENT_BODY, desktopFrag);
        assertEquals("#version 300 es\nprecision mediump float;\nprecision mediump sampler2D;\n"
                + FRAGMENT_BODY, glesFrag);
        assertFalse(desktopVert.equals(glesVert));
    }

    @Test
    void glesFragmentSourceDeclaresDefaultFloatPrecision() {
        // GLSL ES requires a default float precision in the fragment
        // shader; without this line the ES shader does not compile.
        String source = GlslDialect.GLES_300_ES.prepare(ShaderStage.FRAGMENT, FRAGMENT_BODY);
        assertTrue(source.contains("precision mediump float;"));
    }

    @Test
    void bodyWithItsOwnVersionLineIsRejected() {
        String body = "#version 330 core\n" + VERTEX_BODY;
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> GlslDialect.DESKTOP_330_CORE.prepare(ShaderStage.VERTEX, body));
        assertTrue(e.getMessage().contains("#version"));
    }

    @Test
    void legacyConstructsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> GlslDialect.DESKTOP_330_CORE.prepare(ShaderStage.FRAGMENT,
                        "void main() { gl_FragColor = vec4(1.0); }"));
        assertThrows(IllegalArgumentException.class,
                () -> GlslDialect.DESKTOP_330_CORE.prepare(ShaderStage.FRAGMENT,
                        "uniform sampler2D tex;\nvoid main() { fragColor = texture2D(tex, vec2(0.0)); }"));
        assertThrows(IllegalArgumentException.class,
                () -> GlslDialect.DESKTOP_330_CORE.prepare(ShaderStage.VERTEX,
                        "attribute vec3 position;\nvoid main() { gl_Position = vec4(position, 1.0); }"));
    }

    @Test
    void emptyBodyIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> GlslDialect.DESKTOP_330_CORE.prepare(ShaderStage.VERTEX, "  "));
    }

    @Test
    void existingTriangleBodiesAreAlreadyBackendIsolable() throws IOException {
        // The triangle shaders as shipped carry their own "#version
        // 150 core" line, so prepare() must reject them unstripped —
        // and accept them once the line (the backend's job) is
        // removed. That is the rule the spike enforces, applied to
        // the shaders the project already has.
        String vert = readResource("/shaders/triangle-legacy.vert");
        String frag = readResource("/shaders/triangle-legacy.frag");
        assertThrows(IllegalArgumentException.class,
                () -> GlslDialect.DESKTOP_330_CORE.prepare(ShaderStage.VERTEX, vert));
        assertThrows(IllegalArgumentException.class,
                () -> GlslDialect.GLES_300_ES.prepare(ShaderStage.FRAGMENT, frag));
        String vertBody = vert.substring(vert.indexOf('\n') + 1);
        String fragBody = frag.substring(frag.indexOf('\n') + 1);
        assertTrue(GlslDialect.DESKTOP_330_CORE.prepare(ShaderStage.VERTEX, vertBody)
                .startsWith("#version 330 core\n"));
        assertTrue(GlslDialect.GLES_300_ES.prepare(ShaderStage.FRAGMENT, fragBody)
                .startsWith("#version 300 es\n"));
    }

    @Test
    void backendsReportTheirKindAndDialectWithoutAGlContext() {
        assertEquals(BackendKind.DESKTOP_GL, new DesktopGlBackend().kind());
        assertEquals(GlslDialect.DESKTOP_330_CORE, new DesktopGlBackend().glslDialect());
        assertEquals(BackendKind.GLES, new GlesBackend().kind());
        assertEquals(GlslDialect.GLES_300_ES, new GlesBackend().glslDialect());
    }

    @Test
    void glesBackendPreparesSourcesButRefusesGlCalls() {
        GlesBackend gles = new GlesBackend();
        assertEquals("#version 300 es\nprecision highp float;\n" + VERTEX_BODY,
                gles.prepareShaderSource(ShaderStage.VERTEX, VERTEX_BODY));
        assertThrows(UnsupportedOperationException.class,
                () -> gles.compileShader(ShaderStage.VERTEX, VERTEX_BODY));
        assertThrows(UnsupportedOperationException.class,
                () -> gles.createContext(100, 100, "test", false));
    }

    @Test
    void meshDataValidationRejectsBadGeometry() {
        assertThrows(IllegalArgumentException.class,
                () -> new RenderBackend.MeshData(new float[]{1.0f, 2.0f}, null, null, null));
        assertThrows(IllegalArgumentException.class,
                () -> new RenderBackend.MeshData(
                        new float[]{0, 0, 0, 1, 0, 0, 0, 1, 0},
                        new float[]{0, 0, 1}, null, null));
        assertThrows(IllegalArgumentException.class,
                () -> new RenderBackend.TextureSpec(0, 16, true, true));
    }

    private static String readResource(String path) throws IOException {
        try (InputStream in = RenderBackendTest.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Test resource missing: " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
