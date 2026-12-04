package applicationMain;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.LoggerContext;
import core.Config;
import loader.GpuResourceTracker;
import org.lwjgl.Version;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import renderEngine.Model;

import static loader.Loader.cleanMemory;
import static loader.Loader.createModel;
import static renderEngine.RenderManager.closeDisplay;
import static renderEngine.RenderManager.createDisplay;
import static renderEngine.RenderManager.isCloseRequested;
import static renderEngine.RenderManager.updateDisplay;
import static renderEngine.Renderer.cleanUp;
import static renderEngine.Renderer.clearScreen;
import static renderEngine.Renderer.draw;

/**
 * Created by tynut on 10/09/2016.
 * LWJGL 3.4.1: only the source of isCloseRequested changed.
 * It now comes from RenderManager (GLFW) instead of
 * org.lwjgl.opengl.Display, which does not exist in LWJGL 3.
 *
 * <p>Phase 0 (Issue 05): Main loads {@link Config} first, applies the
 * configured log level, and logs the run at startup and shutdown, so
 * the log file alone reconstructs what happened — Java and LWJGL
 * versions, window size, shader compile results, frames rendered,
 * elapsed time, and any GPU resource not freed.</p>
 */
public class Main {

    private static final Logger LOGGER = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        Config config = Config.loadDefault();
        applyLogLevel(config.logLevel());

        LOGGER.info("Starting Gradle OpenGL Triangle");
        LOGGER.info("Java version: {}", System.getProperty("java.version"));
        LOGGER.info("LWJGL version: {}", Version.getVersion());
        LOGGER.info("Window: {}x{}, vsync {}", config.windowWidth(),
                config.windowHeight(), config.vsync());

        long startedAtMillis = System.currentTimeMillis();
        createDisplay(config);

        final float[] positions = {
                -0.66f, -0.66f, +0.0f,
                +0.66f, -0.66f, +0.0f,
                +0.00f, +0.66f, +0.0f
        };

        Model model = createModel(positions);

        long frames = 0;
        while (!isCloseRequested()) {
            clearScreen();
            draw(model);
            updateDisplay();
            frames++;
        }

        cleanMemory();
        cleanUp();
        closeDisplay();

        long elapsedMillis = System.currentTimeMillis() - startedAtMillis;
        LOGGER.info("Shutdown: {} frames rendered in {} ms", frames, elapsedMillis);
        GpuResourceTracker.reportLeaks();
    }

    /** Applies the configured log level to the Logback root logger (ADR 0001). */
    private static void applyLogLevel(String levelName) {
        LoggerContext context = (LoggerContext) LoggerFactory.getILoggerFactory();
        Level level = Level.toLevel(levelName, Level.INFO);
        context.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME).setLevel(level);
    }
}
