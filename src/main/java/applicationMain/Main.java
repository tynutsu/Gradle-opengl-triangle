package applicationMain;

import assets.AssetDatabase;
import assets.HotReloadService;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.LoggerContext;
import core.Config;
import loader.GpuResourceTracker;
import org.lwjgl.Version;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import renderEngine.Model;
import renderEngine.PrimitiveMeshes;
import scene.Entity;
import scene.MeshRenderer;
import scene.Scene;
import scene.SceneLoadException;
import scene.SceneSerializer;
import scene.SystemScheduler;
import scene.Transform;
import scene.TransformSystem;

import java.nio.file.Path;
import java.nio.file.Paths;

import static loader.Loader.cleanMemory;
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
 *
 * <p>Phase 1 (Issue 06): the triangle is no longer hard-coded.
 * Main loads a {@code .scene.json} file (default
 * {@code assets/scenes/triangle.scene.json}, or the path in
 * {@code args[0]}), runs it through a {@link SystemScheduler}
 * (transform system first, so world matrices are current before
 * rendering), and draws every visible entity that carries a
 * {@link Transform} and a {@link MeshRenderer}. The loop is the
 * plan's: read input → scheduler.update(scene, dt) → render(scene)
 * (Chapter 02 §2.3.4).</p>
 *
 * <p>Phase 11a (Issue 07): before the window opens, Main loads
 * the asset database ({@code assets/.assetdb.json}, rebuilt by
 * scanning when it is missing) and starts hot reload when
 * {@code engine.hotReload} is on. A texture edited on disk while
 * the game runs is re-imported and swapped in without a restart;
 * a failed re-import keeps the previous version running. There
 * is no texture on screen yet — the renderer still draws
 * primitives — so hot reload currently swaps the imported data
 * and logs the change; the GPU swap lands with texture upload
 * in Phase 2.</p>
 */
public class Main {

    private static final Logger LOGGER = LoggerFactory.getLogger(Main.class);

    /** The scene loaded when no path is given on the command line. */
    static final Path DEFAULT_SCENE = Paths.get("assets", "scenes", "triangle.scene.json");

    public static void main(String[] args) {
        Config config = Config.loadDefault();
        applyLogLevel(config.logLevel());

        LOGGER.info("Starting Gradle OpenGL Triangle");
        LOGGER.info("Java version: {}", System.getProperty("java.version"));
        LOGGER.info("LWJGL version: {}", Version.getVersion());
        LOGGER.info("Window: {}x{}, vsync {}", config.windowWidth(),
                config.windowHeight(), config.vsync());

        HotReloadService hotReload = startHotReload(config);

        long startedAtMillis = System.currentTimeMillis();
        createDisplay(config);

        Path scenePath = args.length > 0 ? Paths.get(args[0]) : DEFAULT_SCENE;
        final Scene scene;
        try {
            scene = new SceneSerializer().load(scenePath);
        } catch (SceneLoadException e) {
            throw new IllegalStateException("Cannot load scene " + scenePath + ": " + e.getMessage(), e);
        }
        LOGGER.info("Loaded scene '{}' ({} entities) from {}", scene.name(), scene.entityCount(), scenePath);

        SystemScheduler scheduler = new SystemScheduler();
        scheduler.add(new TransformSystem(), 0);

        long frames = 0;
        long lastFrameNanos = System.nanoTime();
        while (!isCloseRequested()) {
            long nowNanos = System.nanoTime();
            float deltaTimeSeconds = (nowNanos - lastFrameNanos) / 1_000_000_000.0f;
            lastFrameNanos = nowNanos;
            scheduler.update(scene, deltaTimeSeconds);
            clearScreen();
            renderScene(scene);
            updateDisplay();
            frames++;
        }

        cleanMemory();
        PrimitiveMeshes.clear();
        cleanUp();
        closeDisplay();
        hotReload.stop();

        long elapsedMillis = System.currentTimeMillis() - startedAtMillis;
        LOGGER.info("Shutdown: {} frames rendered in {} ms", frames, elapsedMillis);
        GpuResourceTracker.reportLeaks();
    }

    /**
     * Loads the asset database and starts hot reload (Chapter 13
     * §13.2–13.4). A database that cannot load is a WARN, not a
     * failed start — the triangle does not need assets yet, and a
     * corrupt database must never stop the game from launching.
     */
    private static HotReloadService startHotReload(Config config) {
        AssetDatabase database = new AssetDatabase(Paths.get("assets"));
        HotReloadService service = new HotReloadService(database, config.hotReload());
        try {
            service.start();
            LOGGER.info("Asset database: {} assets; missing references: {}",
                    database.size(), database.missingReferences());
        } catch (Exception e) {
            LOGGER.warn("Asset database could not be loaded ({}); continuing without hot reload",
                    e.getMessage());
        }
        return service;
    }

    /** Draws every visible entity with a Transform and a MeshRenderer, in id order. */
    private static void renderScene(Scene scene) {
        for (Entity entity : scene.entitiesWith(Transform.class, MeshRenderer.class)) {
            MeshRenderer meshRenderer = scene.getComponent(entity, MeshRenderer.class);
            if (!meshRenderer.visible()) {
                continue;
            }
            Model model = PrimitiveMeshes.modelFor(meshRenderer.meshAssetId());
            if (model == null) {
                continue;
            }
            Transform transform = scene.getComponent(entity, Transform.class);
            draw(model, transform.worldMatrix().toArray());
        }
    }

    /**
     * Applies the configured log level to the Logback root logger (ADR 0001).
     *
     * <p>SLF4J may hand out a substitute factory while another thread is
     * still initialising the logging backend (SLF4J 2 returns the
     * substitute while initialisation is ongoing, and only the thread
     * doing the initialising gets the real one). The SmokeTest hits
     * exactly that race: its thread loads {@code RenderManager} (and
     * so initialises SLF4J) while this thread loads {@code Config}.
     * A blind cast to {@code LoggerContext} then throws a
     * {@code ClassCastException} before the first log line, and the
     * app thread dies silently. So wait briefly for the real context
     * instead of casting; if it never arrives, leave the level from
     * {@code logback.xml} (INFO) in place rather than crashing the
     * start — a log level is never worth failing to launch over.</p>
     */
    private static void applyLogLevel(String levelName) {
        LoggerContext context = waitForLoggerContext();
        if (context == null) {
            LOGGER.warn("Logging backend was not ready; keeping the level from logback.xml");
            return;
        }
        Level level = Level.toLevel(levelName, Level.INFO);
        context.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME).setLevel(level);
    }

    /** Polls for the real Logback context; null if it never appears within ~2 s. */
    private static LoggerContext waitForLoggerContext() {
        for (int attempt = 0; attempt < 40; attempt++) {
            Object factory = LoggerFactory.getILoggerFactory();
            if (factory instanceof LoggerContext context) {
                return context;
            }
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return null;
            }
        }
        return null;
    }
}
