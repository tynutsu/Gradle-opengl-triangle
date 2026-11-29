package renderEngine;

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
 */
public class Renderer {

    private static final float RED = 0.12f;
    private static final float GREEN = 0.00f;
    private static final float BLUE = 0.97f;
    private static final float ALPHA = 1.00f;

    // OpenGL 3.2 core profile has no default shader: without a program
    // glDrawArrays draws nothing. This minimal program paints the
    // triangle white. It is created lazily on the first draw, so
    // headless tests that never draw (and never create a GL context)
    // are unaffected, and it is deleted by cleanUp().
    private static final String VERTEX_SHADER =
            "#version 150 core\n"
            + "layout(location = 0) in vec3 position;\n"
            + "void main() {\n"
            + "    gl_Position = vec4(position, 1.0);\n"
            + "}\n";
    private static final String FRAGMENT_SHADER =
            "#version 150 core\n"
            + "out vec4 fragColor;\n"
            + "void main() {\n"
            + "    fragColor = vec4(1.0, 1.0, 1.0, 1.0);\n"
            + "}\n";

    private static ShaderProgram shader;

    public static void clearScreen() {
        glClearColor(RED, GREEN, BLUE, ALPHA);
        glClear(GL_COLOR_BUFFER_BIT);
    }

    public static void draw(Model model) {
        if (shader == null) {
            shader = new ShaderProgram(VERTEX_SHADER, FRAGMENT_SHADER);
        }
        shader.use();
        glBindVertexArray(model.getVao());
        glEnableVertexAttribArray(POSITIONS);
        glDrawArrays(GL_TRIANGLES, 0, model.getTotalVertices());
        glDisableVertexAttribArray(POSITIONS);
    }

    /** Deletes the shader program. Call while the GL context is still current. */
    public static void cleanUp() {
        if (shader != null) {
            shader.cleanUp();
            shader = null;
        }
    }
}
