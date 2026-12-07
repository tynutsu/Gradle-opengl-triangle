package applicationMain;

import assets.AssetDatabase;
import assets.AssetRecord;
import assets.HotReloadService;
import audio.AudioManager;
import audio.AudioSystem;
import audio.FootstepPlayer;
import audio.ReverbPreset;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.LoggerContext;
import core.Config;
import core.render.DesktopGlBackend;
import core.render.RenderBackend;
import input.GlfwInputSource;
import input.InputAction;
import input.InputManager;
import input.InputSettingsStore;
import input.InputSetup;
import input.PlayerController;
import loader.GpuResourceTracker;
import org.lwjgl.Version;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import renderEngine.FrameProfiler;
import renderEngine.PbrRenderer;
import scene.Scene;
import scene.SceneLoadException;
import scene.SceneSerializer;
import scene.SystemScheduler;
import scene.TransformSystem;
import video.FramePacer;
import video.VideoBenchmark;
import video.VideoSettings;
import video.VideoSettingsStore;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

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
 * {@link Transform} and a {@link scene.MeshRenderer}. The loop is the
 * plan's: read input → scheduler.update(scene, dt) → render(scene)
 * (Chapter 02 §2.3.4).</p>
 *
 * <p>Phase 11a (Issue 07): before the window opens, Main loads
 * the asset database ({@code assets/.assetdb.json}, rebuilt by
 * scanning when it is missing) and starts hot reload when
 * {@code engine.hotReload} is on. A texture edited on disk while
 * the game runs is re-imported and swapped in without a restart;
 * a failed re-import keeps the previous version running.</p>
 *
 * <p>Phase 2A (Issue 08): Main no longer draws through the legacy
 * {@code Renderer}. The window and GL context come from the
 * {@link DesktopGlBackend} — an OpenGL 3.3 core context, which
 * the PBR shaders need — and rendering is
 * {@link PbrRenderer#render(Scene, RenderBackend.Context)}:
 * camera, primitives, PBR materials, sRGB textures. The legacy
 * renderer still exists for its tests; Main does not use it.
 * Before the first frame, Main pre-loads every mesh, material
 * and texture the scene uses, so a typo in a scene file is
 * reported once at load time instead of once per frame. Hot
 * reload now reaches the GPU: a changed texture is re-uploaded
 * and a changed material re-read on the next frame.</p>
 *
 * <p>Phase 5 (Issue 15): the game reads input through the
 * {@link input.InputManager} — actions, not keys — and the
 * player controller walks the scene's main camera (or first
 * camera, or PlayerStart) from the keyboard/mouse or a
 * standard gamepad. Losing focus pauses the game (and
 * resumes on focus gain only when the pause came from the
 * focus loss); the Pause action (Esc / gamepad Start) pauses
 * too. Footsteps play from the controller's step events.</p>
 */
public class Main {

    private static final Logger LOGGER = LoggerFactory.getLogger(Main.class);

    /** The scene loaded when no path is given on the command line. */
    static final Path DEFAULT_SCENE = Paths.get("assets", "scenes", "triangle.scene.json");

    /** The reference scene the first-run benchmark renders (Chapter 07 §7.9). */
    static final Path REFERENCE_SCENE = Paths.get("assets", "scenes", "reference-pbr.scene.json");

    /** The assets root: the directory that holds {@code materials/} and {@code textures/}. */
    static final Path ASSETS_ROOT = Paths.get("assets");

    /** True once the window exists and until it is closed — the SmokeTest polls this. */
    private static volatile boolean displayCreated;

    /** The backend context, so {@link #requestClose()} can close the window from another thread. */
    private static volatile RenderBackend.Context context;

    /** True once the window exists (i.e. the context was created and not yet closed). */
    public static boolean isDisplayCreated() {
        return displayCreated;
    }

    /** Asks the main loop to exit at the next frame check. A no-op before a window exists. */
    public static void requestClose() {
        RenderBackend.Context current = context;
        if (current != null) {
            current.requestClose();
        }
    }

    public static void main(String[] args) {
        // Phase 3a (Issue 11): --editor opens the same
        // application as the level editor instead of the game.
        for (String arg : args) {
            if (arg.equals("--editor")) {
                editor.EditorApp.run(args);
                return;
            }
        }
        // Phase 6 (Issue 16): the display-mode safety net
        // (§7.4) runs before the settings load — a mode that
        // was never confirmed (the user did nothing, or the
        // game crashed) restores the previous settings from
        // the backup. A first run is a run with no user file
        // yet: the benchmark (§7.9) runs after the window
        // opens.
        boolean firstRun = !Files.exists(Config.USER_PATH);
        VideoSettingsStore.recoverUnconfirmedDisplayMode(Config.USER_PATH);
        Config config = Config.loadDefault();
        applyLogLevel(config.logLevel());
        VideoSettings videoSettings = config.videoSettings();

        LOGGER.info("Starting Gradle OpenGL Triangle");
        LOGGER.info("Java version: {}", System.getProperty("java.version"));
        LOGGER.info("LWJGL version: {}", Version.getVersion());
        LOGGER.info("Window: {}x{} {}, vsync {}, fps cap {}, preset {}",
                videoSettings.width(), videoSettings.height(), videoSettings.displayMode(),
                videoSettings.vsync(), videoSettings.fpsCap(), videoSettings.computedPreset());

        HotReloadService hotReload = startHotReload(config);

        // Phase 4 (Issue 14): audio starts on its own thread
        // before the window opens, so the first frame already
        // has sound. A machine with no audio device plays
        // silently (WARN, null-device fallback) — never a crash.
        AudioManager audioManager = AudioManager.create(
                config.audioSettings(), ASSETS_ROOT, Config.USER_PATH);

        DesktopGlBackend backend = new DesktopGlBackend();
        RenderBackend.Context currentContext = backend.createContext(
                videoSettings.width(), videoSettings.height(), config.windowTitle(), true,
                videoSettings.vsync());
        context = currentContext;
        displayCreated = true;
        LOGGER.info("OpenGL version: {}", currentContext.versionString());

        long windowHandle = currentContext.windowHandle();
        // Phase 5 (Issue 15): the input manager, the player
        // controller and the footstep player. The controller
        // attaches to the scene's main camera (or first camera,
        // or PlayerStart) and spawns there; a scene it cannot
        // attach to renders from the fixed game camera. The
        // cursor is captured for mouse look — this is the game,
        // not the editor.
        InputManager inputManager = InputSetup.create(
                new GlfwInputSource(windowHandle), Paths.get("config"),
                InputSettingsStore.load(Config.USER_PATH));
        inputManager.setCursorCaptured(true);
        PlayerController playerController = new PlayerController();
        FootstepPlayer footstepPlayer = new FootstepPlayer(audioManager);
        playerController.setStepListener(position -> footstepPlayer.playStep(position));

        Path scenePath = args.length > 0 ? Paths.get(args[0]) : DEFAULT_SCENE;
        final Scene scene;
        try {
            scene = new SceneSerializer().load(scenePath);
        } catch (SceneLoadException e) {
            throw new IllegalStateException("Cannot load scene " + scenePath + ": " + e.getMessage(), e);
        }
        LOGGER.info("Loaded scene '{}' ({} entities) from {}", scene.name(), scene.entityCount(), scenePath);
        playerController.attach(scene);
        playerController.spawnFromScene(scene);

        // The scene's reverb preset (Chapter 05 §5.5); an
        // unknown name falls back to "none" with a WARN.
        audioManager.setReverbPreset(ReverbPreset.fromName(scene.audioReverbPreset()));

        PbrRenderer renderer = new PbrRenderer(backend, ASSETS_ROOT);
        wireHotReload(hotReload, renderer);
        renderer.preload(scene);

        // Phase 6 (Issue 16): the video settings apply here —
        // VSync and the display mode to the window, the rest to
        // the renderer (§7.10: every value exists in JSON and
        // applies). On a first run the benchmark (§7.9) picks
        // the preset first, and the choice is persisted; the
        // first-run dialog itself is Phase 7 UI.
        if (firstRun) {
            videoSettings = runFirstRunBenchmark(backend, currentContext, renderer, videoSettings);
        }
        videoSettings.apply(currentContext, renderer);
        FramePacer framePacer = new FramePacer(videoSettings.fpsCap());

        SystemScheduler scheduler = new SystemScheduler();
        scheduler.add(new TransformSystem(), 0);
        AudioSystem audioSystem = new AudioSystem(audioManager);
        scheduler.add(audioSystem, 1);
        audioSystem.startPlay();

        long startedAtMillis = System.currentTimeMillis();
        long frames = 0;
        long lastFrameNanos = System.nanoTime();
        // Phase 5 (Issue 15): paused state. A focus loss
        // pauses and a focus gain resumes it — but only a
        // focus-loss pause resumes that way; a deliberate
        // Pause (Esc / gamepad Start) stays paused until the
        // player presses Pause again.
        boolean[] paused = {false};
        boolean[] pausedByFocusLoss = {false};
        inputManager.addFocusLostListener(() -> {
            if (!paused[0]) {
                paused[0] = true;
                pausedByFocusLoss[0] = true;
                audioManager.pauseAll();
                LOGGER.info("Paused (window lost focus)");
            }
        });
        inputManager.addFocusGainedListener(() -> {
            if (paused[0] && pausedByFocusLoss[0]) {
                paused[0] = false;
                pausedByFocusLoss[0] = false;
                audioManager.resumeAll();
                LOGGER.info("Resumed (window gained focus)");
            }
        });
        while (!currentContext.shouldClose()) {
            long frameStartNanos = System.nanoTime();
            long nowNanos = frameStartNanos;
            float deltaTimeSeconds = (nowNanos - lastFrameNanos) / 1_000_000_000.0f;
            lastFrameNanos = nowNanos;
            inputManager.update(deltaTimeSeconds);
            for (String toast : inputManager.drainToasts()) {
                LOGGER.info("Input: {}", toast);
            }
            if (inputManager.wasPressed(InputAction.PAUSE)) {
                paused[0] = !paused[0];
                pausedByFocusLoss[0] = false;
                if (paused[0]) {
                    audioManager.pauseAll();
                    inputManager.setCursorCaptured(false);
                    LOGGER.info("Paused");
                } else {
                    audioManager.resumeAll();
                    inputManager.setCursorCaptured(true);
                    LOGGER.info("Resumed");
                }
            }
            float effectiveDt = paused[0] ? 0 : deltaTimeSeconds;
            if (!paused[0]) {
                playerController.update(inputManager, deltaTimeSeconds, scene);
            }
            scheduler.update(scene, effectiveDt);
            audioManager.update(effectiveDt);
            renderer.render(scene, currentContext);
            currentContext.swapBuffers();
            frames++;
            // Phase 6 (Issue 16): the FPS cap (§7.5) paces the
            // frame, and the one-time preset suggestion fires
            // after 30 consecutive over-target frames — the
            // toast itself is Phase 7 UI, so the suggestion is
            // a WARN in the log until then.
            framePacer.recordFrameTimeNanos(System.nanoTime() - frameStartNanos);
            if (framePacer.pollPresetSuggestion()) {
                LOGGER.warn("Performance is below target for 30 frames — try a lower preset (MEDIUM?)");
            }
            framePacer.pace(frameStartNanos);
        }

        inputManager.setCursorCaptured(false);
        audioSystem.stopPlay();
        audioManager.shutdown();
        renderer.clear();
        currentContext.close();
        context = null;
        displayCreated = false;
        hotReload.stop();

        long elapsedMillis = System.currentTimeMillis() - startedAtMillis;
        FrameProfiler.Averages averages = renderer.profiler().averages();
        LOGGER.info("Shutdown: {} frames rendered in {} ms (mean frame {:.2f} ms, mean opaque {:.2f} ms, "
                        + "mean transparent {:.2f} ms)",
                frames, elapsedMillis, averages.frameMs(),
                averages.systemsMs().getOrDefault("opaque", 0.0),
                averages.systemsMs().getOrDefault("transparent", 0.0));
        GpuResourceTracker.reportLeaks();
    }

    /**
     * The first-run benchmark (Chapter 07 §7.9): renders the
     * reference scene at each preset for a share of the
     * 3-second budget and picks the highest preset under
     * 16.6 ms, stepped down one preset as the safety margin.
     * Returns the settings with the chosen preset applied —
     * persisted here, so the next start keeps them — or the
     * input settings unchanged when the benchmark cannot run
     * (a missing reference scene is a WARN, never a failed
     * start; the benchmark's own failure path falls back to
     * LOW + windowed 1280×720).
     */
    private static VideoSettings runFirstRunBenchmark(DesktopGlBackend backend,
                                                      RenderBackend.Context context,
                                                      PbrRenderer renderer,
                                                      VideoSettings settings) {
        final Scene reference;
        try {
            reference = new SceneSerializer().load(REFERENCE_SCENE);
        } catch (SceneLoadException e) {
            LOGGER.warn("First-run benchmark skipped: cannot load the reference scene {} ({})",
                    REFERENCE_SCENE, e.getMessage());
            return settings;
        }
        renderer.preload(reference);
        VideoBenchmark.BenchmarkResult result = VideoBenchmark.run(
                renderer, reference, context, settings);
        VideoSettings chosen = new VideoSettings(settings);
        chosen.applyPreset(result.preset());
        if (result.failed()) {
            chosen.setWidth(1280);
            chosen.setHeight(720);
            chosen.setDisplayMode(VideoSettings.DisplayMode.WINDOWED);
        }
        try {
            VideoSettingsStore.save(Config.USER_PATH, chosen);
        } catch (IOException e) {
            LOGGER.warn("First-run benchmark chose {} but the settings could not be saved ({}); "
                    + "the choice applies for this run only", result.preset(), e.getMessage());
        }
        LOGGER.info("First-run video benchmark chose preset {} (GPU '{}', failed={})",
                result.preset(), result.gpuName(), result.failed());
        return chosen;
    }

    /**
     * Loads the asset database and starts hot reload (Chapter 13
     * §13.2–13.4). A database that cannot load is a WARN, not a
     * failed start — the triangle does not need assets yet, and a
     * corrupt database must never stop the game from launching.
     */
    private static HotReloadService startHotReload(Config config) {
        AssetDatabase database = new AssetDatabase(ASSETS_ROOT);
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

    /**
     * Wires hot reload into the renderer (Chapter 13 §13.4,
     * extended to materials and textures in Issue 08). The
     * listener runs on the watcher thread, so it only touches
     * the renderer's caches — the GPU calls happen on the
     * render thread, on the next frame, when the renderer
     * re-reads the invalidated entry. A changed material file
     * is re-read; a changed texture file is re-uploaded; a
     * deleted file drops its cached copy, so the next frame
     * renders the magenta fallback instead of a deleted asset.
     */
    private static void wireHotReload(HotReloadService hotReload, PbrRenderer renderer) {
        hotReload.addListener(new HotReloadService.Listener() {
            @Override
            public void onAssetReloaded(String assetId, AssetRecord record) {
                if (assetId.endsWith(".material.json")) {
                    renderer.materials().reload(assetId);
                } else if (isTextureId(assetId)) {
                    renderer.invalidateTexture(assetId);
                }
            }

            @Override
            public void onAssetRemoved(String assetId) {
                if (assetId.endsWith(".material.json")) {
                    renderer.materials().invalidate(assetId);
                } else if (isTextureId(assetId)) {
                    renderer.invalidateTexture(assetId);
                }
            }

            @Override
            public void onReloadFailed(String assetId, String error) {
                LOGGER.warn("Hot reload of '{}' failed ({}); keeping the previous version", assetId, error);
            }

            private boolean isTextureId(String assetId) {
                String lower = assetId.toLowerCase(java.util.Locale.ROOT);
                return lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg");
            }
        });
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
