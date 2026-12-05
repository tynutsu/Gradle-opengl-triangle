package renderEngine;

import java.util.Map;

import static constants.AttributeList.POSITIONS;
import static org.lwjgl.opengl.GL11.GL_COLOR_BUFFER_BIT;
import static org.lwjgl.opengl.GL11.GL_TRIANGLES;
import static org.lwjgl.opengl.GL11.glClear;
import static org.lwjgl.opengl.GL11.glClearColor;
import static org.lwjgl.opengl.GL11.glDrawArrays;
import static org.lwjgl.opengl.GL20.glDisableVertexAttribArray;
import static org.lwjgl.opengl.GL20.glEnableVertexAttribArray;
import static org.lwjgl.opengl.GL30.glBindVertexArray;

/**
 * Created by tynut on 12/09/2016.
 *
 * <p>Legacy renderer: the minimal white-triangle program from
 * Phase 0–1. Issue 08 replaced it in Main with
 * {@link PbrRenderer} — this class is kept only for the golden
 * visual test, which renders exactly what it always did, and
 * is deleted with the legacy triangle when the PBR renderer
 * covers every scene (Issue 09). Do not extend it: new
 * rendering goes through {@link PbrRenderer}.</p>
 */
public class Renderer {

    private static final float RED = 0.12f;
    private static final float GREEN = 0.00f;
    private static final float BLUE = 0.97f;
    private static final float ALPHA = 1.00f;

    // OpenGL 3.2 core profile has no default shader: without a program
    // glDrawArrays draws nothing. This minimal program paints the
    // triangle white. The GLSL lives in files under
    // src/main/resources/shaders/ - only the classpath paths are here,
    // no shader source is hardcoded in Java. The program itself is
    // owned by ShaderManager (renderEngine): it is created lazily on
    // the first draw, so headless tests that never draw (and never
    // create a GL context) are unaffected, and it is deleted by
    // cleanUp(), called by Main before the window is destroyed.
    //
    // The vertex shader is GLSL 150, so it cannot use
    // layout(location = 0) - that needs GLSL 330. The "position"
    // attribute is instead bound to location POSITIONS (0) in code,
    // via glBindAttribLocation before linking (see ShaderProgram).
    private static final String TRIANGLE_SHADER = "triangle-legacy";
    private static final String VERTEX_SHADER_PATH = "/shaders/triangle-legacy.vert";
    private static final String FRAGMENT_SHADER_PATH = "/shaders/triangle-legacy.frag";

    public static void clearScreen() {
        glClearColor(RED, GREEN, BLUE, ALPHA);
        glClear(GL_COLOR_BUFFER_BIT);
    }

    /**
     * Draws a model with the identity matrix — the Phase 0 behaviour,
     * kept so the golden test renders exactly what it always did.
     */
    public static void draw(Model model) {
        draw(model, new float[]{
                1, 0, 0, 0,
                0, 1, 0, 0,
                0, 0, 1, 0,
                0, 0, 0, 1
        });
    }

    /**
     * Draws a model transformed by a 4x4 column-major matrix
     * (Phase 1: the entity's world matrix from the scene). The
     * matrix is uploaded as the {@code modelMatrix} uniform.
     */
    public static void draw(Model model, float[] modelMatrix) {
        ShaderProgram program = ShaderManager.getProgram(TRIANGLE_SHADER, VERTEX_SHADER_PATH,
                FRAGMENT_SHADER_PATH, Map.of("position", POSITIONS));
        program.use();
        program.setMat4("modelMatrix", modelMatrix);
        glBindVertexArray(model.getVao());
        glEnableVertexAttribArray(POSITIONS);
        glDrawArrays(GL_TRIANGLES, 0, model.getTotalVertices());
        glDisableVertexAttribArray(POSITIONS);
    }

    /** Deletes every shader program via ShaderManager. Call while the GL context is still current. */
    public static void cleanUp() {
        ShaderManager.cleanUp();
    }
}
