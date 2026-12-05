package core.render;

import java.util.regex.Pattern;

/**
 * The GLSL dialect one backend speaks: the {@code #version} line and
 * the header lines that go in front of every shader body.
 *
 * <p>Spike Issue 03: the whole point of the {@code RenderBackend}
 * split is that the <em>differences</em> between desktop GLSL and
 * GLSL ES live here and nowhere else. A shader <em>body</em> — the
 * code after the version line — is written once, in the shared subset
 * of GLSL 330 core and GLSL ES 3.00, and each backend prepends its
 * own header. If a body needs something that exists in only one
 * dialect, that is a design error in the body, not a reason to fork
 * the shader: the body is fixed, or the feature is cut.</p>
 *
 * <p>The shared subset, enforced by {@link #prepare}:</p>
 * <ul>
 *   <li>No {@code #version} line in the body — the version line is
 *       the backend's job. A body that carries one is rejected.</li>
 *   <li>No legacy qualifiers or built-ins: {@code attribute},
 *       {@code varying}, {@code gl_FragColor}, {@code texture2D} /
 *       {@code textureCube}. Bodies use {@code in}/{@code out} and
 *       {@code texture()} in both dialects.</li>
 *   <li>No geometry shaders in Phase 2: the interface has no
 *       geometry stage (GLES has none), so a body cannot ask for
 *       one.</li>
 * </ul>
 *
 * <p>What differs, per dialect:</p>
 * <ul>
 *   <li>Desktop: {@code #version 330 core}, no precision lines —
 *       desktop GLSL has no default-precision concept for
 *       {@code float}.</li>
 *   <li>GLES: {@code #version 300 es} plus precision lines —
 *       GLSL ES <em>requires</em> a default float precision in the
 *       fragment shader (no default exists there), and the vertex
 *       header states {@code highp} explicitly so the precision the
 *       vertex shader runs at is written down, not assumed.</li>
 * </ul>
 */
public final class GlslDialect {

    /** Desktop OpenGL 3.3 core: {@code #version 330 core}. */
    public static final GlslDialect DESKTOP_330_CORE =
            new GlslDialect("#version 330 core", "#version 330 core");

    /** OpenGL ES 3.0: {@code #version 300 es} plus precision lines. */
    public static final GlslDialect GLES_300_ES = new GlslDialect(
            "#version 300 es\nprecision highp float;",
            "#version 300 es\nprecision mediump float;\nprecision mediump sampler2D;");

    private static final Pattern VERSION_LINE =
            Pattern.compile("(?m)^\\s*#\\s*version\\b");
    private static final Pattern LEGACY_CONSTRUCTS = Pattern.compile(
            "\\b(attribute|varying|gl_FragColor)\\b|\\btexture2D\\s*\\(|\\btextureCube\\s*\\(");

    private final String vertexHeader;
    private final String fragmentHeader;

    private GlslDialect(String vertexHeader, String fragmentHeader) {
        this.vertexHeader = vertexHeader;
        this.fragmentHeader = fragmentHeader;
    }

    /** The header prepended to a vertex shader body, version line included. */
    public String vertexHeader() {
        return vertexHeader;
    }

    /** The header prepended to a fragment shader body, version line included. */
    public String fragmentHeader() {
        return fragmentHeader;
    }

    /**
     * Returns the full compilable source for a shader body in this
     * dialect: header + body. Rejects bodies that carry their own
     * {@code #version} line or use legacy constructs, so the split
     * cannot silently leak into a body.
     *
     * @param stage VERTEX or FRAGMENT — which header to prepend
     * @param body  GLSL code in the shared subset, no version line
     * @throws IllegalArgumentException if the body violates the shared subset
     */
    public String prepare(RenderBackend.ShaderStage stage, String body) {
        if (body == null || body.isBlank()) {
            throw new IllegalArgumentException("Shader body must not be empty");
        }
        if (VERSION_LINE.matcher(body).find()) {
            throw new IllegalArgumentException(
                    "Shader body must not contain a #version line — the version line "
                    + "is owned by the backend dialect, not the shader body");
        }
        if (LEGACY_CONSTRUCTS.matcher(body).find()) {
            throw new IllegalArgumentException(
                    "Shader body uses a legacy construct (attribute/varying, "
                    + "gl_FragColor, texture2D/textureCube) that is not in the "
                    + "shared GLSL 330 core / GLSL ES 3.00 subset");
        }
        String header = stage == RenderBackend.ShaderStage.VERTEX
                ? vertexHeader : fragmentHeader;
        return header + "\n" + body;
    }
}
