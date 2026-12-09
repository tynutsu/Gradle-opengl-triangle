package applicationMain;

import assets.AssetDatabase;
import assets.AssetRecord;
import assets.HotReloadService;
import audio.AudioManager;
import audio.AudioSettings;
import audio.AudioSettingsStore;
import audio.AudioSystem;
import audio.FootstepPlayer;
import audio.ReverbPreset;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.LoggerContext;
import core.Config;
import core.render.DesktopGlBackend;
import core.render.RenderBackend;
import input.CameraDirector;
import input.GlfwInputSource;
import input.HudPrompt;
import input.InputAction;
import input.InputManager;
import input.InputProfile;
import input.InputSettingsStore;
import input.InputSetup;
import input.KeyNameProviders;
import input.PlayerController;
import input.ProfileStore;
import input.RemappingSession;
import loader.GpuResourceTracker;
import org.lwjgl.Version;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import renderEngine.FrameProfiler;
import renderEngine.PbrRenderer;
import renderEngine.UiRenderer;
import scene.CameraMode;
import scene.CameraSystem;
import scene.Scene;
import scene.SceneLoadException;
import scene.SceneSerializer;
import scene.SystemScheduler;
import scene.TransformSystem;
import ui.GameSession;
import ui.Hud;
import ui.I18n;
import ui.LoadingScreen;
import ui.LoseScreen;
import ui.MainMenuScreen;
import ui.MenuAction;
import ui.PauseScreen;
import ui.ScreenManager;
import ui.SettingsScreen;
import ui.Theme;
import ui.UiContext;
import ui.UiDrawList;
import ui.UiInput;
import ui.UiInputBridge;
import ui.UiNav;
import ui.UiRect;
import ui.UiSettingsStore;
import ui.WinScreen;
import video.DisplayModeChangeSession;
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
 *
 * <p>Phase 7 (Issue 17): the game opens on a main menu and
 * runs through a {@link ScreenManager} — menu → playing →
 * pause → settings → resume → win/lose — with the Chapter 08
 * widget set, the HUD and the settings screen driving the
 * real video, audio and input settings. The demo level has
 * no real objective yet, so the win/lose triggers are the
 * F9/F10 debug keys and the pause menu's demo button (ADR
 * 0016); the HUD's lantern row and caught vignette degrade
 * honestly until gameplay exists.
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
        // Phase 7 (Issue 17): the UI — theme, i18n, screen
        // manager, game session, HUD. The language and best
        // time come from the user file's "ui" block; the
        // loading screen below is the first frame the player
        // sees, while the scene loads.
        UiSettingsStore.UiSettings uiSettings = UiSettingsStore.load(Config.USER_PATH);
        I18n i18n = new I18n(uiSettings.language());
        UiContext ui = new UiContext();
        ui.setTheme(Theme.load(Paths.get("assets", "ui", "theme.json")));
        UiRenderer uiRenderer = new UiRenderer(backend);
        ui.setTextMetrics(uiRenderer::textWidth);
        ScreenManager screens = new ScreenManager(ScreenManager.Screen.MAIN_MENU);
        GameSession session = new GameSession();
        session.setBestTimeSeconds(uiSettings.bestTimeSeconds());
        showLoadingScreen(backend, currentContext, ui, uiRenderer, i18n,
                videoSettings.width(), videoSettings.height(), 0.1f);

        // Phase 5 (Issue 15): the input manager, the player
        // controller and the footstep player. The controller
        // attaches to the scene's main camera (or first camera,
        // or PlayerStart) and spawns there; a scene it cannot
        // attach to renders from the fixed game camera. The
        // cursor is captured for mouse look only while playing
        // — the menu is mouse-driven, so it starts released.
        InputManager inputManager = InputSetup.create(
                new GlfwInputSource(windowHandle), Paths.get("config"),
                InputSettingsStore.load(Config.USER_PATH));
        UiInputBridge uiInputBridge = new UiInputBridge(windowHandle);
        RemappingSession remappingSession = new RemappingSession(inputManager.actionMap());
        HudPrompt hudPrompt = new HudPrompt(inputManager.actionMap(), KeyNameProviders.glfw());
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
        // Phase 14 (Issue 18): the camera director owns the
        // active camera mode and the transitions between modes.
        // It attaches the player controller the same way the
        // game always has (main camera, else first camera, else
        // PlayerStart); a scene it cannot attach to renders
        // through the scene's own camera resolution instead.
        CameraDirector cameraDirector = new CameraDirector(playerController);
        cameraDirector.attach(scene);

        // The scene's reverb preset (Chapter 05 §5.5); an
        // unknown name falls back to "none" with a WARN.
        audioManager.setReverbPreset(ReverbPreset.fromName(scene.audioReverbPreset()));

        PbrRenderer renderer = new PbrRenderer(backend, ASSETS_ROOT);
        wireHotReload(hotReload, renderer);
        // Phase 14 (Issue 19): the director owns the cutaway
        // (Chapter 15 §15.6) — roofs hide and walls fade in
        // isometric and top-down — and the renderer reads the
        // opacities from it. The instance is the director's
        // own, so it is set once, here.
        renderer.setCutawaySystem(cameraDirector.cutaway());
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
        // Phase 7 (Issue 17): the screen flow owns pause now —
        // the old paused[] boolean is gone. A focus loss pauses
        // (and a focus gain resumes it) only when the pause came
        // from the focus loss; a deliberate Pause stays paused
        // until the player resumes from the pause screen.
        boolean[] pausedByFocusLoss = {false};
        inputManager.addFocusLostListener(() -> {
            if (screens.isCurrent(ScreenManager.Screen.PLAYING)) {
                screens.push(ScreenManager.Screen.PAUSED);
                pausedByFocusLoss[0] = true;
                inputManager.setCursorCaptured(false);
                audioManager.pauseAll();
                LOGGER.info("Paused (window lost focus)");
            }
        });
        inputManager.addFocusGainedListener(() -> {
            if (pausedByFocusLoss[0] && screens.isCurrent(ScreenManager.Screen.PAUSED)) {
                pausedByFocusLoss[0] = false;
                screens.pop();
                inputManager.setCursorCaptured(true);
                audioManager.resumeAll();
                LOGGER.info("Resumed (window gained focus)");
            }
        });
        // Phase 7 (Issue 17): the settings screen's callbacks.
        // Video applies + persists, starting the 15-second
        // display-mode session when the mode or resolution
        // changed; audio and input persist debounced; language
        // persists immediately with the best time. The live
        // video settings sit behind a holder because the
        // first-run benchmark above reassigns the local.
        final VideoSettings[] liveVideo = {videoSettings};
        final DisplayModeChangeSession[] displayModeSession = {null};
        final long[] lastAudioSaveMillis = {0};
        final boolean[] audioDirty = {false};
        final long[] lastInputSaveMillis = {0};
        final boolean[] inputDirty = {false};
        SettingsScreen settingsScreen = new SettingsScreen();
        SettingsScreen.Callbacks settingsCallbacks = new SettingsScreen.Callbacks() {
            @Override
            public void applyVideo(VideoSettings settings) {
                VideoSettings old = new VideoSettings(liveVideo[0]);
                boolean modeChanged = old.displayMode() != settings.displayMode()
                        || old.width() != settings.width() || old.height() != settings.height();
                liveVideo[0].copyFrom(settings);
                liveVideo[0].apply(currentContext, renderer);
                framePacer.setFpsCap(liveVideo[0].fpsCap());
                try {
                    if (modeChanged && (displayModeSession[0] == null
                            || displayModeSession[0].isDone())) {
                        displayModeSession[0] = new DisplayModeChangeSession(
                                old, liveVideo[0], Config.USER_PATH);
                        displayModeSession[0].begin();
                    } else {
                        VideoSettingsStore.save(Config.USER_PATH, liveVideo[0]);
                    }
                } catch (IOException e) {
                    LOGGER.warn("Could not save video settings: {}", e.getMessage());
                }
            }

            @Override
            public void audioChanged() {
                audioDirty[0] = true;
            }

            @Override
            public void inputChanged() {
                inputDirty[0] = true;
            }

            @Override
            public void languageChanged(String languageTag) {
                persistUiSettings(session, i18n);
            }
        };
        while (!currentContext.shouldClose()) {
            long frameStartNanos = System.nanoTime();
            float deltaTimeSeconds = (frameStartNanos - lastFrameNanos) / 1_000_000_000.0f;
            lastFrameNanos = frameStartNanos;
            inputManager.update(deltaTimeSeconds);
            for (String toast : inputManager.drainToasts()) {
                LOGGER.info("Input: {}", toast);
            }
            // Debounced persistence for audio/input settings
            // changed in the settings screen.
            long nowMillis = System.currentTimeMillis();
            if (audioDirty[0] && nowMillis - lastAudioSaveMillis[0] >= AudioSettingsStore.DEBOUNCE_MILLIS) {
                try {
                    AudioSettingsStore.save(Config.USER_PATH, audioManager.settings());
                    lastAudioSaveMillis[0] = nowMillis;
                } catch (IOException e) {
                    LOGGER.warn("Could not save audio settings: {}", e.getMessage());
                }
                audioDirty[0] = false;
            }
            if (inputDirty[0] && nowMillis - lastInputSaveMillis[0] >= AudioSettingsStore.DEBOUNCE_MILLIS) {
                try {
                    InputSettingsStore.save(Config.USER_PATH, inputManager.settings());
                    new ProfileStore(Paths.get("config", "input-profiles")).save(
                            new InputProfile(inputManager.settings().activeProfile(),
                                    inputManager.actionMap(), inputManager.settings()));
                    lastInputSaveMillis[0] = nowMillis;
                } catch (IOException e) {
                    LOGGER.warn("Could not save input settings: {}", e.getMessage());
                }
                inputDirty[0] = false;
            }
            screens.update(deltaTimeSeconds);
            // The UI reads input through the bridge (mouse
            // position, clicks, typed text) and the action map
            // (keyboard/gamepad navigation).
            ui.setContentScale(contentScale(currentContext, liveVideo[0]));
            var uiInput = uiInputBridge.poll(inputManager);
            var nav = UiNav.fromInput(inputManager);
            float logicalWidth = liveVideo[0].width();
            float logicalHeight = liveVideo[0].height();
            // Game updates for the current screen. The win/lose
            // demo triggers live here: F9 completes the level,
            // F10 loses it (ADR 0016 — no real objective yet).
            switch (screens.current()) {
                case MAIN_MENU, SETTINGS, WIN, LOSE, LOADING -> {
                    scheduler.update(scene, 0);
                    audioManager.update(0);
                }
                case PAUSED -> {
                    scheduler.update(scene, 0);
                    audioManager.update(0);
                    if (nav.back()) {
                        pausedByFocusLoss[0] = false;
                        screens.pop();
                        inputManager.setCursorCaptured(true);
                        audioManager.resumeAll();
                        LOGGER.info("Resumed");
                    }
                }
                case PLAYING -> {
                    // Phase 14 (Issue 18/19): debug mode switch
                    // (Chapter 15 §15.7, keys 1–5) — 1
                    // first-person, 2 third-person, 3 free, 4
                    // isometric, 5 top-down.
                    if (inputManager.rawKeysPressed().contains(GLFW.GLFW_KEY_1)) {
                        cameraDirector.transitionTo(CameraMode.FIRST_PERSON);
                        LOGGER.info("Camera mode: first-person (debug key 1)");
                    } else if (inputManager.rawKeysPressed().contains(GLFW.GLFW_KEY_2)) {
                        cameraDirector.transitionTo(CameraMode.THIRD_PERSON);
                        LOGGER.info("Camera mode: third-person (debug key 2)");
                    } else if (inputManager.rawKeysPressed().contains(GLFW.GLFW_KEY_3)) {
                        cameraDirector.transitionTo(CameraMode.FREE);
                        LOGGER.info("Camera mode: free (debug key 3)");
                    } else if (inputManager.rawKeysPressed().contains(GLFW.GLFW_KEY_4)) {
                        cameraDirector.transitionTo(CameraMode.ISOMETRIC);
                        LOGGER.info("Camera mode: isometric (debug key 4)");
                    } else if (inputManager.rawKeysPressed().contains(GLFW.GLFW_KEY_5)) {
                        cameraDirector.transitionTo(CameraMode.TOP_DOWN);
                        LOGGER.info("Camera mode: top-down (debug key 5)");
                    }
                    if (inputManager.rawKeysPressed().contains(GLFW.GLFW_KEY_F12)) {
                        session.toggleHud();
                    }
                    if (inputManager.rawKeysPressed().contains(GLFW.GLFW_KEY_F9)) {
                        session.completeLevel();
                        persistUiSettings(session, i18n);
                        screens.show(ScreenManager.Screen.WIN);
                        inputManager.setCursorCaptured(false);
                        audioManager.pauseAll();
                        LOGGER.info("Level complete (demo trigger F9)");
                    } else if (inputManager.rawKeysPressed().contains(GLFW.GLFW_KEY_F10)) {
                        session.failLevel();
                        screens.show(ScreenManager.Screen.LOSE);
                        inputManager.setCursorCaptured(false);
                        audioManager.pauseAll();
                        LOGGER.info("Level lost (demo trigger F10)");
                    } else if (nav.back()) {
                        pausedByFocusLoss[0] = false;
                        screens.push(ScreenManager.Screen.PAUSED);
                        inputManager.setCursorCaptured(false);
                        audioManager.pauseAll();
                        LOGGER.info("Paused");
                    } else {
                        // Text input suspends game actions
                        // (Chapter 08 §8.2) — no text field is
                        // open while playing today, but the rule
                        // is wired, not assumed.
                        if (!ui.isTextInputActive()) {
                            // The orthographic controllers zoom
                            // about the cursor's ground point, so
                            // they need the framebuffer size to
                            // turn the cursor position into NDC.
                            cameraDirector.setViewportSize(currentContext.framebufferWidth(),
                                    currentContext.framebufferHeight());
                            cameraDirector.update(inputManager, deltaTimeSeconds);
                        }
                        session.update(deltaTimeSeconds);
                        scheduler.update(scene, deltaTimeSeconds);
                        audioManager.update(deltaTimeSeconds);
                    }
                }
            }
            // UI for the (possibly just changed) screen, over the scene.
            ui.beginFrame(uiInput, nav);
            MenuAction action = MenuAction.NONE;
            switch (screens.current()) {
                case MAIN_MENU -> {
                    renderScene(renderer, scene, currentContext, cameraDirector);
                    action = MainMenuScreen.build(ui, i18n, logicalWidth, logicalHeight);
                    switch (action) {
                        case PLAY -> {
                            session.startLevel(0);
                            cameraDirector.resetToInitialMode();
                            session.setPromptAction(InputAction.INTERACT);
                            screens.show(ScreenManager.Screen.PLAYING);
                            inputManager.setCursorCaptured(true);
                            audioManager.resumeAll();
                        }
                        case OPEN_SETTINGS -> screens.push(ScreenManager.Screen.SETTINGS);
                        case QUIT_GAME -> currentContext.requestClose();
                        default -> {
                        }
                    }
                }
                case PLAYING -> {
                    renderScene(renderer, scene, currentContext, cameraDirector);
                    Hud.build(ui, session, hudPrompt, i18n, inputManager.actionMap(),
                            inputManager.keyNames(), cameraDirector.mode(), logicalWidth, logicalHeight);
                }
                case PAUSED -> {
                    renderScene(renderer, scene, currentContext, cameraDirector);
                    action = PauseScreen.build(ui, i18n, logicalWidth, logicalHeight);
                    switch (action) {
                        case RESUME -> {
                            pausedByFocusLoss[0] = false;
                            screens.pop();
                            inputManager.setCursorCaptured(true);
                            audioManager.resumeAll();
                            LOGGER.info("Resumed");
                        }
                        case OPEN_SETTINGS -> screens.push(ScreenManager.Screen.SETTINGS);
                        case QUIT_TO_MENU -> {
                            screens.show(ScreenManager.Screen.MAIN_MENU);
                            inputManager.setCursorCaptured(false);
                        }
                        case COMPLETE_LEVEL_DEMO -> {
                            session.completeLevel();
                            persistUiSettings(session, i18n);
                            screens.show(ScreenManager.Screen.WIN);
                            inputManager.setCursorCaptured(false);
                            audioManager.pauseAll();
                            LOGGER.info("Level complete (demo button)");
                        }
                        default -> {
                        }
                    }
                }
                case SETTINGS -> {
                    renderScene(renderer, scene, currentContext, cameraDirector);
                    SettingsScreen.Dependencies deps = new SettingsScreen.Dependencies(
                            liveVideo[0], audioManager.settings(), inputManager, remappingSession,
                            i18n, displayModeSession[0], settingsCallbacks);
                    action = settingsScreen.build(ui, deps, logicalWidth, logicalHeight, deltaTimeSeconds);
                    if (action == MenuAction.BACK) {
                        screens.pop();
                    }
                    if (displayModeSession[0] != null && displayModeSession[0].isDone()) {
                        displayModeSession[0] = null;
                    }
                }
                case WIN -> {
                    renderScene(renderer, scene, currentContext, cameraDirector);
                    action = WinScreen.build(ui, i18n, session, logicalWidth, logicalHeight);
                    switch (action) {
                        case RESTART_LEVEL -> {
                            session.startLevel(0);
                            cameraDirector.resetToInitialMode();
                            session.setPromptAction(InputAction.INTERACT);
                            screens.show(ScreenManager.Screen.PLAYING);
                            inputManager.setCursorCaptured(true);
                            audioManager.resumeAll();
                        }
                        case QUIT_TO_MENU -> {
                            screens.show(ScreenManager.Screen.MAIN_MENU);
                            inputManager.setCursorCaptured(false);
                        }
                        default -> {
                        }
                    }
                }
                case LOSE -> {
                    renderScene(renderer, scene, currentContext, cameraDirector);
                    action = LoseScreen.build(ui, i18n, logicalWidth, logicalHeight);
                    switch (action) {
                        case RESTART_LEVEL -> {
                            session.startLevel(0);
                            cameraDirector.resetToInitialMode();
                            session.setPromptAction(InputAction.INTERACT);
                            screens.show(ScreenManager.Screen.PLAYING);
                            inputManager.setCursorCaptured(true);
                            audioManager.resumeAll();
                        }
                        case QUIT_TO_MENU -> {
                            screens.show(ScreenManager.Screen.MAIN_MENU);
                            inputManager.setCursorCaptured(false);
                        }
                        default -> {
                        }
                    }
                }
                case LOADING -> {
                    renderScene(renderer, scene, currentContext, cameraDirector);
                    LoadingScreen.build(ui, i18n, logicalWidth, logicalHeight, 1, null);
                }
            }
            if (screens.isFading()) {
                int alpha = (int) ((1 - screens.fadeAlpha()) * 255);
                ui.fill(new UiRect(0, 0, logicalWidth, logicalHeight), alpha << 24);
            }
            UiDrawList drawList = ui.endFrame();
            uiRenderer.render(drawList, currentContext.framebufferWidth(),
                    currentContext.framebufferHeight());
            currentContext.swapBuffers();
            frames++;
            // Phase 6 (Issue 16): the FPS cap (§7.5) paces the
            // frame, and the one-time preset suggestion fires
            // after 30 consecutive over-target frames — as a
            // transient HUD message now (Phase 7 UI exists), as
            // well as the WARN in the log.
            framePacer.recordFrameTimeNanos(System.nanoTime() - frameStartNanos);
            if (framePacer.pollPresetSuggestion()) {
                session.showMessage("Performance is below target — try a lower preset", 5);
                LOGGER.warn("Performance is below target for 30 frames — try a lower preset (MEDIUM?)");
            }
            framePacer.pace(frameStartNanos);
        }

        inputManager.setCursorCaptured(false);
        audioSystem.stopPlay();
        audioManager.shutdown();
        renderer.clear();
        uiRenderer.clear();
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
     * The loading screen (Chapter 08 §8.1): one frame over a
     * dark clear, presented before the scene loads, so the
     * player sees "Loading…" instead of a black window while
     * the level file is read.
     */
    private static void showLoadingScreen(DesktopGlBackend backend, RenderBackend.Context context,
                                          UiContext ui, UiRenderer uiRenderer, I18n i18n,
                                          float width, float height, float progress) {
        backend.clear(0.10f, 0.13f, 0.19f, 1.0f);
        float scale = Math.max(1, context.framebufferWidth() / Math.max(1f, width));
        ui.setContentScale(scale);
        ui.beginFrame(UiInput.idle());
        LoadingScreen.build(ui, i18n, width, height, progress, null);
        uiRenderer.render(ui.endFrame(), context.framebufferWidth(), context.framebufferHeight());
        context.swapBuffers();
    }

    /**
     * Renders one frame of the scene. When the camera director
     * is attached, the frame renders through the director's
     * resolved camera (Chapter 15 §15.2 — first/third-person
     * and free are poses the director owns, not entities the
     * scene resolves), with the video field-of-view override
     * applied exactly as the scene-resolved path applies it.
     * Unattached (a scene the director cannot drive), the
     * scene renders through its own camera resolution, as
     * before.
     */
    private static void renderScene(PbrRenderer renderer, Scene scene, RenderBackend.Context context,
                                    CameraDirector director) {
        if (director != null && director.isAttached()) {
            float aspect = (float) Math.max(1, context.framebufferWidth())
                    / Math.max(1, context.framebufferHeight());
            CameraSystem.ResolvedCamera camera = renderer.applyFieldOfViewOverride(
                    director.resolvedCamera(aspect), aspect);
            renderer.render(scene, context, camera, aspect);
        } else {
            renderer.render(scene, context);
        }
    }

    /**
     * The content scale (Chapter 08 §8.2): the framebuffer is
     * wider than the window on a scaled display, so logical
     * pixels are the window size and the scale is the ratio.
     */
    private static float contentScale(RenderBackend.Context context, VideoSettings video) {
        return Math.max(1, context.framebufferWidth() / Math.max(1f, (float) video.width()));
    }

    /** Persists the UI settings (language + best time) — a WARN, never a crash, on failure. */
    private static void persistUiSettings(GameSession session, I18n i18n) {
        try {
            UiSettingsStore.save(Config.USER_PATH,
                    new UiSettingsStore.UiSettings(i18n.language(), session.bestTimeSeconds()));
        } catch (IOException e) {
            LOGGER.warn("Could not save UI settings: {}", e.getMessage());
        }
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
