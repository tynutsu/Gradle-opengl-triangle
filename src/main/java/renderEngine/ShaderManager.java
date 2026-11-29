package renderEngine;

import java.util.HashMap;
import java.util.Map;

/**
 * Owns the lifecycle of every shader program in the app.
 *
 * <p>Why this class lives in {@code renderEngine}, and why there is no
 * separate {@code shaders} package: the packages in this project are
 * organised by responsibility, not by asset type. {@code applicationMain}
 * is the entry point and orchestrator, {@code renderEngine} owns all
 * OpenGL state (the window in RenderManager, drawing in Renderer, the
 * model in Model), {@code loader} owns geometry loading (VAOs/VBOs) and
 * {@code constants} owns shared constants. A shader program is OpenGL
 * state used only by the Renderer, so it belongs with the rest of the
 * rendering code. A new package for two classes that only
 * {@code renderEngine} would use would split that ownership for no
 * gain. The GLSL files themselves are kept separate, as resources, in
 * {@code src/main/resources/shaders/}.</p>
 *
 * <p>Responsibilities are split like this:</p>
 * <ul>
 *   <li>{@link ShaderProgram} is one compiled program: it loads its GLSL
 *       from the classpath, compiles, links, binds and deletes itself.
 *       It knows nothing about other programs.</li>
 *   <li>{@code ShaderManager} owns all programs: it creates them lazily
 *       (only after the GL context exists), caches them by name so the
 *       same program is never compiled twice, and deletes all of them
 *       on {@link #cleanUp()}.</li>
 *   <li>{@link Renderer} is the only consumer: it asks the manager for
 *       the program it needs when drawing.</li>
 *   <li>Cleanup is triggered by the orchestrator ({@code Main}, and the
 *       GL test) before {@code RenderManager.closeDisplay()} destroys
 *       the context. {@code RenderManager} owns the window/context only
 *       and never touches shaders, and {@code Loader} only deletes the
 *       VAOs/VBOs it created itself.</li>
 * </ul>
 */
public class ShaderManager {

    private static final Map<String, ShaderProgram> programs = new HashMap<>();

    private ShaderManager() {
        // Static manager only; never instantiated.
    }

    /**
     * Returns the program registered under {@code name}, creating and
     * compiling it from the given shader files on first use. Must be
     * called after the GL context exists (i.e. after
     * {@code RenderManager.createDisplay()}).
     *
     * @param attributeLocations vertex attribute name to location,
     *                           bound with glBindAttribLocation before
     *                           linking - the GLSL 150 / OpenGL 3.2
     *                           replacement for layout(location = ...)
     *                           in the vertex shader
     */
    public static ShaderProgram getProgram(String name, String vertexShaderPath,
                                           String fragmentShaderPath,
                                           Map<String, Integer> attributeLocations) {
        ShaderProgram program = programs.get(name);
        if (program == null) {
            program = new ShaderProgram(vertexShaderPath, fragmentShaderPath, attributeLocations);
            programs.put(name, program);
        }
        return program;
    }

    /** Binds a program previously created with {@link #getProgram}. */
    public static void useProgram(String name) {
        ShaderProgram program = programs.get(name);
        if (program == null) {
            throw new IllegalStateException(
                    "No shader program registered under name: " + name
                    + " - call getProgram() first");
        }
        program.use();
    }

    /**
     * Deletes every program this manager created. Call while the GL
     * context is still current, before the window is destroyed.
     */
    public static void cleanUp() {
        programs.values().forEach(ShaderProgram::cleanUp);
        programs.clear();
    }
}
