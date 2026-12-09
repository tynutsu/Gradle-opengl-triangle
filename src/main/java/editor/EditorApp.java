package editor;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.ObjectMapper;

import assets.AssetDatabase;
import assets.AssetRecord;
import assets.HotReloadService;
import audio.AudioManager;
import audio.AudioSystem;
import audio.ReverbPreset;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.LoggerContext;
import core.Config;
import core.render.DesktopGlBackend;
import core.render.RenderBackend;
import input.InputAction;
import renderEngine.PbrRenderer;
import renderEngine.UiRenderer;
import video.VideoSettings;
import video.VideoSettingsStore;
import scene.CameraSystem;
import scene.Entity;
import scene.Light;
import scene.MeshRenderer;
import scene.Parent;
import scene.Scene;
import scene.SceneLoadException;
import scene.SceneSerializer;
import scene.SystemScheduler;
import scene.Transform;
import scene.TransformSystem;
import scene.Vec3;
import ui.Theme;
import ui.UiContext;
import ui.UiDrawList;
import ui.UiInput;
import ui.UiRect;

/**
 * The editor application (Chapter 04): the same program, launched
 * with {@code --editor}, opens a window where a level can be built
 * visually - five regions, an orbit camera, picking, multi-select,
 * an outliner with search and reparent, a details panel that edits
 * every component, a content browser with drag-to-viewport, gizmos,
 * and undo for every mutation - and saved, with no hand-written
 * JSON and no restart.
 *
 * <p>The loop is Main's loop with the editor in the middle: read
 * input → update camera/selection/outliner/gizmo → render the scene
 * through the editor camera → draw the UI over it → swap. The
 * scene renders through the same {@link PbrRenderer} as the game,
 * so what you see in the editor is what you play.
 *
 * <p>Phase 3b scope, kept honestly: play mode is Issue 13 (the
 * toolbar shows it disabled, not faked). The material editor is a
 * stretch with no owner. Gizmo drags move entities in world
 * space, applied to their local transform — exact for root
 * entities and children of unrotated parents; a child of a
 * rotated parent is placed approximately, and the Details panel's
 * Position fields are the exact route for those (see ADR 0009).
 */
public final class EditorApp {

    private static final Logger LOGGER = LoggerFactory.getLogger(EditorApp.class);

    /** The scene loaded when no path is given on the command line. */
    static final Path DEFAULT_SCENE = Paths.get("assets", "scenes", "triangle.scene.json");

    /** The assets root: the directory that holds {@code materials/} and {@code textures/}. */
    static final Path ASSETS_ROOT = Paths.get("assets");

    private static final float OUTLINER_ROW_HEIGHT = 22;
    private static final int MAX_OUTLINER_ROWS = 200;
    private static final int MAX_BROWSER_ASSETS = 12;
    /** Outliner row layout: drawn type glyph width, then the eye toggle width, then the name. */
    private static final float ROW_ICON_WIDTH = 28;
    /** 24, not 18: the eye is a drawn glyph now, and its hit area must cover it with room. */
    private static final float ROW_EYE_WIDTH = 24;
    /** A browser drag shorter than this is a click, not a drag. */
    private static final float DRAG_MIN_PIXELS = 4;

    /**
     * The editor's sky: darker than the game's light-blue
     * gradient, so a white or pale mesh reads against it (the
     * 2026-12-07 editor UI review, finding 7 — the white
     * triangle was 9 RGB steps from its background). The game
     * keeps the light sky; only the editor overrides it.
     */
    static final Vec3 EDITOR_SKY_ZENITH = new Vec3(0.10f, 0.13f, 0.19f);
    static final Vec3 EDITOR_SKY_HORIZON = new Vec3(0.16f, 0.20f, 0.28f);
    /** The ground grid's extent in metres, either way from the origin. */
    private static final int GRID_EXTENT = 10;
    /** The ground grid's line colour; the X/Z axes are the gizmo colours. */
    private static final int GRID_COLOUR = 0xFF3A4252;
    /** The axis triad's arm length in pixels, in the viewport's bottom-left corner. */
    private static final float TRIAD_ARM = 24;

    /** The window title's app half ("Triangle Engine"), so opening a scene can retitle the window. */
    private static volatile String windowTitleBase = "Triangle Engine";

    /** True once the window exists and until it is closed - tests poll this, as with Main. */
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

    private EditorApp() {
    }

    /** Runs the editor. {@code args} may contain {@code --editor} and an optional scene path. */
    public static void run(String[] args) {
        // Phase 6 (Issue 16): the display-mode safety net
        // (§7.4) runs before the settings load, as in Main.
        // No first-run benchmark here — the editor is a tool,
        // not the game; it applies the stored video settings
        // and leaves detection to the game.
        VideoSettingsStore.recoverUnconfirmedDisplayMode(Config.USER_PATH);
        Config config = Config.loadDefault();
        applyLogLevel(config.logLevel());
        VideoSettings videoSettings = config.videoSettings();
        LOGGER.info("Starting editor");
        LOGGER.info("Java version: {}", System.getProperty("java.version"));

        Path scenePath = scenePathFrom(args);
        // The scene loads before the window exists, so the
        // window title can carry it: "Triangle Engine -
        // Triangle", one product title (2026-12-07 editor UI
        // review, finding 12 — the old "… - Editor" suffix
        // duplicated the toolbar's "Editor - …" panel title).
        final Scene scene;
        try {
            scene = new SceneSerializer().load(scenePath);
        } catch (SceneLoadException e) {
            throw new IllegalStateException("Cannot load scene " + scenePath + ": " + e.getMessage(), e);
        }
        LOGGER.info("Loaded scene '{}' ({} entities) from {}", scene.name(), scene.entityCount(), scenePath);

        AssetDatabase database = new AssetDatabase(ASSETS_ROOT);
        HotReloadService hotReload = startHotReload(config, database);

        // Phase 4 (Issue 14): audio starts on its own thread.
        // A machine with no audio device plays silently (WARN,
        // null-device fallback) — never a crash. The editor
        // hears nothing while editing; Play starts the scene's
        // sources (see startPlay / stopPlay below).
        AudioManager audioManager = AudioManager.create(
                config.audioSettings(), ASSETS_ROOT, Config.USER_PATH);

        DesktopGlBackend backend = new DesktopGlBackend();
        windowTitleBase = config.windowTitle();
        RenderBackend.Context currentContext = backend.createContext(
                videoSettings.width(), videoSettings.height(),
                windowTitleBase + " - " + scene.name(), true, videoSettings.vsync());
        context = currentContext;
        displayCreated = true;
        LOGGER.info("OpenGL version: {}", currentContext.versionString());

        long windowHandle = currentContext.windowHandle();
        if (windowHandle < 0) {
            throw new IllegalStateException("The editor needs a desktop window handle for input");
        }
        // Phase 5 (Issue 15): the input manager reads the same
        // window through GLFW callbacks. It is created BEFORE
        // the UI poller because both set a scroll callback and
        // the poller's must win — the editor's panels scroll,
        // and no gameplay action uses the wheel. The poller
        // reads keys and buttons with glfwGetKey /
        // glfwGetMouseButton, so the source's key and mouse
        // callbacks do not clash with it.
        EditorState state = new EditorState(null, scenePath);
        state.inputManager = input.InputSetup.create(
                new input.GlfwInputSource(windowHandle), Paths.get("config"),
                input.InputSettingsStore.load(Config.USER_PATH));
        state.playerController = new input.PlayerController();
        state.footstepPlayer = new audio.FootstepPlayer(audioManager);
        state.playerController.setStepListener(
                position -> state.footstepPlayer.playStep(position));
        state.hudPrompt = new input.HudPrompt(
                state.inputManager.actionMap(), input.KeyNameProviders.glfw());
        state.remappingSession = new input.RemappingSession(state.inputManager.actionMap());
        state.inputManager.addFocusLostListener(() -> {
            // §6.7: losing focus mid-play auto-pauses (and
            // releases the captured cursor); gaining focus
            // resumes only a focus-loss pause, never a
            // deliberate one.
            if (!state.playMode.isEditing() && state.playMode.isPlaying()) {
                pausePlay(state);
                state.pausedByFocusLoss = true;
            }
        });
        state.inputManager.addFocusGainedListener(() -> {
            if (state.pausedByFocusLoss && state.playMode.isPaused()) {
                state.pausedByFocusLoss = false;
                resumePlay(state);
            }
        });
        GlfwInputPoller inputPoller = new GlfwInputPoller(windowHandle);

        EditorCamera camera = new EditorCamera();
        camera.fromJson(scene.editorBlock());
        autoFrameIfNoSavedCamera(camera, scene);
        EditorLayout layout = new EditorLayout();
        EditorSelection selection = new EditorSelection();
        UiContext ui = new UiContext();

        PbrRenderer renderer = new PbrRenderer(backend, ASSETS_ROOT);
        wireHotReload(hotReload, renderer);
        // The editor's darker sky (finding 7): a white or pale
        // mesh reads against it, where the game's light sky
        // swallowed the white triangle. The game keeps its sky.
        renderer.setSkyColours(EDITOR_SKY_ZENITH, EDITOR_SKY_HORIZON);
        // Phase 14 (Issue 19): the editor owns a cutaway
        // (Chapter 15 §15.6) for the viewport — the X-ray
        // toggle drives it, and the renderer reads the
        // opacities from it. While playing, the game director
        // owns the cutaway instead, so this one is off.
        renderer.setCutawaySystem(state.cutawaySystem);
        renderer.preload(scene);
        // Phase 6 (Issue 16): the video settings apply to the
        // editor's renderer too (§7.10) — the editor renders
        // through the same PbrRenderer as the game. The
        // field-of-view override does not apply here: the
        // editor passes its own camera, and the setting must
        // not move the editor's view.
        videoSettings.apply(currentContext, renderer);
        UiRenderer uiRenderer = new UiRenderer(backend);
        // The UI sizes its buttons from real font metrics, not
        // the length * 8 estimate — the estimate is only the
        // fallback for headless tests (2026-12-07 editor UI
        // review, finding 3).
        ui.setTextMetrics(uiRenderer::textWidth);
        // Chapter 08 (Issue 17): the editor reads the dark
        // theme variant; the widgets take their colours and
        // sizes from it, never from literals.
        ui.setTheme(Theme.load(Paths.get("assets", "ui", "theme-dark.json")));

        SystemScheduler scheduler = new SystemScheduler();
        scheduler.add(new TransformSystem(), 0);

        state.scene = scene;
        state.database = database;
        state.audioManager = audioManager;
        state.audioSystem = new AudioSystem(audioManager);
        scheduler.add(state.audioSystem, 1);
        audioManager.setReverbPreset(ReverbPreset.fromName(scene.audioReverbPreset()));
        state.autosave = new AutosaveManager(new SceneSerializer(), Clock.systemDefaultZone(),
                config.editorAutosaveMinutes());
        try {
            if (AutosaveManager.autosaveNewerThanScene(scenePath)) {
                state.recoveryAvailable = true;
                state.status = "An autosave is newer than the saved scene"
                        + " - Restore autosave in the toolbar";
                LOGGER.info("A newer autosave exists for {}", scenePath);
            }
        } catch (IOException e) {
            LOGGER.warn("Could not check for an autosave: {}", e.getMessage());
        }
        long startedAtMillis = System.currentTimeMillis();
        long frames = 0;
        long lastFrameNanos = System.nanoTime();
        while (!currentContext.shouldClose()) {
            long nowNanos = System.nanoTime();
            float dtSeconds = Math.min(0.1f, (nowNanos - lastFrameNanos) / 1_000_000_000.0f);
            lastFrameNanos = nowNanos;
            InputSnapshot input = inputPoller.poll();
            // Phase 5 (Issue 15): the game input drains once
            // per frame, before anything reads it — the same
            // order Main uses. Hot-plug toasts land on the
            // status bar (unplug mid-game falls back to the
            // keyboard, never a crash).
            state.inputManager.update(dtSeconds);
            for (String toast : state.inputManager.drainToasts()) {
                state.status = toast;
                LOGGER.info("Input: {}", toast);
            }
            int framebufferWidth = Math.max(1, currentContext.framebufferWidth());
            int framebufferHeight = Math.max(1, currentContext.framebufferHeight());
            EditorLayout.Regions regions = layout.regions(framebufferWidth, framebufferHeight);

            // Closing with unsaved changes asks first: the close
            // is cancelled and the prompt is shown instead. Once
            // the user has answered (Save / Don't Save), the loop
            // is allowed to exit.
            if (currentContext.shouldClose() && !state.closing) {
                if (state.savePrompt != SavePrompt.NONE) {
                    currentContext.setShouldClose(false);
                } else if (state.dirty) {
                    currentContext.setShouldClose(false);
                    state.savePrompt = SavePrompt.CLOSE;
                    state.status = "Unsaved changes - save before closing?";
                }
            }

            // Transforms first: picking, the gizmo and focus read
            // the cached world matrices, which the scheduler
            // recomputes - input handled before this would pick
            // against last frame's (or, on the first frame,
            // identity) matrices. Paused play freezes dt at zero:
            // the frame still renders, so a frozen frame can be
            // inspected, but nothing in the scene advances.
            // Phase 5 (Issue 15): while playing, the player
            // controller drives the game camera from input —
            // Play is no longer a fixed-camera preview. It
            // writes the drive entity's local transform, and
            // the transform system below recomputes the world
            // matrices before the render.
            if (state.playMode.isPlaying()) {
                state.playerController.update(state.inputManager, dtSeconds, state.scene);
            }
            scheduler.update(state.scene, state.playMode.effectiveDt(dtSeconds));
            audioManager.update(state.playMode.effectiveDt(dtSeconds));
            handleInput(input, dtSeconds, state, camera, layout, selection, regions,
                    framebufferWidth, framebufferHeight, ui.focusedTextField());
            tickAutosave(state);

            UiDrawList drawList = buildUi(ui, input, state, selection, camera, regions, dtSeconds);
            if (state.pendingRecovery) {
                state.pendingRecovery = false;
                restoreAutosave(state, selection, camera, renderer);
            }
            if (state.pendingSceneOpen != null && state.savePrompt == SavePrompt.NONE) {
                Path target = state.pendingSceneOpen;
                state.pendingSceneOpen = null;
                openScene(state, selection, camera, renderer, target);
            }
            if (state.closing) {
                currentContext.requestClose();
            }
            float aspect = regions.viewport().width() / Math.max(1, regions.viewport().height());
            // Editing renders through the editor camera; playing
            // renders through the game camera (Chapter 04 §4.7) —
            // the same scene, the same renderer, the other camera.
            // Phase 5 (Issue 15): the controller's pose is the
            // game camera while playing; a scene the controller
            // could not attach to (no camera, no PlayerStart)
            // falls back to PlayMode's fixed game camera.
            CameraSystem.ResolvedCamera frameCamera = state.playMode.isEditing()
                    ? camera.resolvedCamera(aspect)
                    : state.playerController.driveEntity() != null
                            ? state.playerController.camera(aspect)
                            : PlayMode.gameCamera(state.scene, aspect);
            // Cutaway (Chapter 15 §15.6): the X-ray toggle
            // fades roofs and camera-side walls in the
            // viewport, so the designer sees the interior. While playing, the game director owns
            // the cutaway, so the editor's is off and every
            // opacity fades back to fully visible.
            state.cutawaySystem.setXray(state.xrayCutaway);
            state.cutawaySystem.update(state.scene, camera.position(), camera.target(), camera.target(),
                    state.playMode.isEditing() && state.xrayCutaway, dtSeconds);
            renderer.render(state.scene, currentContext, frameCamera, aspect);
            uiRenderer.render(drawList, framebufferWidth, framebufferHeight);
            currentContext.swapBuffers();
            frames++;
        }

        // The scene on disk is either saved or deliberately
        // discarded, so the autosave has served its purpose.
        try {
            AutosaveManager.discard(scenePath);
        } catch (IOException e) {
            LOGGER.warn("Could not discard the autosave for {}: {}", scenePath, e.getMessage());
        }
        audioManager.shutdown();
        renderer.clear();
        uiRenderer.clear();
        currentContext.close();
        context = null;
        displayCreated = false;
        hotReload.stop();
        LOGGER.info("Editor shutdown: {} frames rendered in {} ms",
                frames, System.currentTimeMillis() - startedAtMillis);
    }

    /** The scene path from the arguments: the first argument that is not a flag. */
    static Path scenePathFrom(String[] args) {
        for (String arg : args) {
            if (!arg.startsWith("-")) {
                return Paths.get(arg);
            }
        }
        return DEFAULT_SCENE;
    }

    /** The save prompt's reason: closing the editor, or opening another scene. */
    enum SavePrompt {
        NONE, CLOSE, OPEN
    }

    /**
     * Asks to open a scene: when the current scene is dirty the
     * save prompt is shown first (the open waits for the answer);
     * otherwise the open is queued for the end of this frame.
     * Package-visible so the content browser can call it.
     */
    static void requestOpenScene(EditorState state, Path scenePath) {
        if (state.savePrompt != SavePrompt.NONE) {
            return;
        }
        state.pendingSceneOpen = scenePath;
        if (state.dirty) {
            state.savePrompt = SavePrompt.OPEN;
            state.status = "Unsaved changes - save before opening "
                    + scenePath.getFileName() + "?";
        }
    }

    /** One autosave tick: a dirty scene is written at most once per interval. */
    private static void tickAutosave(EditorState state) {
        try {
            state.autosave.maybeAutosave(state.scene, state.scenePath, state.dirty)
                    .ifPresent(path -> LOGGER.info("Autosaved scene to {}", path));
        } catch (IOException e) {
            LOGGER.warn("Autosave failed: {}", e.getMessage());
        }
    }

    /** Opens a scene, replacing the editor's scene, selection and undo history. */
    private static void openScene(EditorState state, EditorSelection selection, EditorCamera camera,
                                  PbrRenderer renderer, Path target) {
        try {
            Scene next = new SceneSerializer().load(target);
            swapScene(state, selection, camera, renderer, next, target);
            updateWindowTitle(next);
            state.status = "Opened " + target.getFileName();
            LOGGER.info("Opened scene '{}' from {}", next.name(), target);
        } catch (SceneLoadException e) {
            state.status = "Could not open " + target.getFileName() + ": " + e.getMessage();
            LOGGER.warn("Could not open {}: {}", target, e.getMessage());
        }
    }

    /** Restores the autosave as the working scene (the file on disk is untouched). */
    private static void restoreAutosave(EditorState state, EditorSelection selection,
                                        EditorCamera camera, PbrRenderer renderer) {
        try {
            Scene next = state.autosave.loadAutosave(state.scenePath);
            swapScene(state, selection, camera, renderer, next, state.scenePath);
            state.recoveryAvailable = false;
            state.dirty = true;
            state.status = "Restored autosave - Save to keep it";
            LOGGER.info("Restored autosave for {}", state.scenePath);
        } catch (SceneLoadException e) {
            state.recoveryAvailable = false;
            state.status = "Autosave could not be loaded: " + e.getMessage();
            LOGGER.warn("Autosave for {} could not be loaded: {}", state.scenePath, e.getMessage());
        }
    }

    /**
     * Swaps the working scene: selection, undo history, pick and
     * drag state are all for the old scene, so they are cleared;
     * the camera takes the new scene's sidecar (or the default
     * view when it has none). The renderer preloads the new scene.
     */
    private static void swapScene(EditorState state, EditorSelection selection, EditorCamera camera,
                                  PbrRenderer renderer, Scene next, Path nextPath) {
        state.scene = next;
        state.scenePath = nextPath;
        selection.clear();
        state.undoStack.clear();
        state.dirty = false;
        state.pickField = null;
        state.browserSelected = null;
        state.browserDragAsset = null;
        state.browserFolder = "";
        state.collapsedSections.clear();
        state.scrubBefore.clear();
        state.textEditBefore.clear();
        state.textEditText.clear();
        state.multiBase.clear();
        state.removeArmed = null;
        state.addComponentChoice = null;
        state.gizmoDrag = null;
        state.hoveredAxis = Gizmo.Axis.NONE;
        camera.reset();
        camera.fromJson(next.editorBlock());
        autoFrameIfNoSavedCamera(camera, next);
        renderer.preload(next);
        // Phase 4 (Issue 14): a new scene brings its own
        // reverb preset; the previous scene's must not linger.
        if (state.audioManager != null) {
            state.audioManager.setReverbPreset(
                    ReverbPreset.fromName(next.audioReverbPreset()));
        }
        try {
            state.recoveryAvailable = AutosaveManager.autosaveNewerThanScene(nextPath);
        } catch (IOException e) {
            state.recoveryAvailable = false;
        }
    }

    /**
     * One frame of editor input: splitters, camera keys, picking,
     * outliner, gizmo, shortcuts. Package-visible for tests, which
     * drive the editor without a window.
     *
     * @param focusedTextField the text field focused last frame, or null — while one is
     *                         focused the single-key shortcuts are typing, not commands.
     */
    static void handleInput(InputSnapshot input, float dtSeconds, EditorState state,
                            EditorCamera camera, EditorLayout layout, EditorSelection selection,
                            EditorLayout.Regions regions, int windowWidth, int windowHeight,
                            String focusedTextField) {
        // The save prompt owns the frame: nothing behind it acts.
        if (state.savePrompt != SavePrompt.NONE) {
            return;
        }
        // Playing owns the frame too: no editing input reaches
        // the scene while the game runs — only Play/Pause/Stop.
        // The editor camera is not updated either: the viewport
        // shows the game camera, which is fixed in Phase 3.
        if (!state.playMode.isEditing()) {
            handlePlayInput(input, state, camera);
            return;
        }
        Scene scene = state.scene;
        boolean typing = focusedTextField != null;

        // Phase 5 (Issue 15): a click inside the Controls
        // panel belongs to the panel, not to the viewport
        // behind it — no picking, gizmo, outliner or camera
        // move from it. (The panel's own buttons read the
        // same snapshot in buildUi.)
        if (state.showControls && state.controlsRect != null
                && state.controlsRect.contains(input.mouseX(), input.mouseY())) {
            if (input.keysPressed().contains("S") && input.ctrlDown()) {
                save(state, camera);
            }
            return;
        }

        if (input.keysPressed().contains("ESCAPE")) {
            if (state.pickField != null) {
                state.pickField = null;
                state.status = "Pick cancelled";
                return;
            }
            if (state.gizmoDrag != null) {
                cancelGizmoDrag(state);
                return;
            }
        }

        if (state.activeSplitter != null) {
            if (input.leftDown()) {
                layout.dragSplitter(state.activeSplitter, input.mouseX(), input.mouseY(),
                        windowWidth, windowHeight);
            } else {
                state.activeSplitter = null;
            }
        } else if (input.leftClicked()) {
            state.activeSplitter = layout.splitterAt(input.mouseX(), input.mouseY(),
                    windowWidth, windowHeight);
        }

        camera.update(input, dtSeconds, regions.viewport());

        if (!typing) {
            handleShortcuts(input, state, camera, selection);
        }
        if (input.keysPressed().contains("S") && input.ctrlDown()) {
            save(state, camera);
        }

        handleGizmoInput(input, state, camera, selection, regions);
        handleOutlinerInput(input, state, selection, regions);
        handleBrowserDrop(input, state, selection, camera, regions);
        handleViewportClick(input, state, camera, selection, regions);
    }

    /** Play/Pause/Stop while playing or paused: the only keys that act. */
    private static void handlePlayInput(InputSnapshot input, EditorState state, EditorCamera camera) {
        // Phase 5 (Issue 15): the Pause action (Esc, or the
        // gamepad Start button) pauses and resumes, alongside
        // F5 / Shift-F5. The gamepad has no F5.
        if (state.inputManager != null && state.inputManager.wasPressed(InputAction.PAUSE)) {
            if (state.playMode.isPaused()) {
                resumePlay(state);
            } else {
                pausePlay(state);
            }
            return;
        }
        if (!input.keysPressed().contains("F5")) {
            return;
        }
        if (input.shiftDown()) {
            stopPlay(state, camera);
        } else if (state.playMode.isPaused()) {
            resumePlay(state);
        } else {
            state.status = "Already playing - Shift-F5 stops";
        }
    }

    /** Starts Play: snapshots the scene in memory and switches the viewport to the game camera. */
    static void startPlay(EditorState state) {
        if (state.playMode.start(state.scene)) {
            // Phase 5 (Issue 15): Play now walks. The
            // controller attaches to the scene's main camera
            // (or first camera, or PlayerStart) and spawns
            // there; a scene it cannot attach to keeps the
            // fixed game camera. The cursor is captured for
            // mouse look and released again on Stop / Pause.
            if (state.playerController != null) {
                state.playerController.attach(state.scene);
                state.playerController.spawnFromScene(state.scene);
            }
            if (state.inputManager != null) {
                state.inputManager.setCursorCaptured(true);
            }
            // Phase 4 (Issue 14): Play starts the scene's
            // playOnAwake audio sources, and the scene's reverb
            // preset applies — the editor is silent while
            // editing, the game camera hears the scene. A state
            // built without audio (the editor tests drive Play
            // through a bare EditorState) plays silently.
            if (state.audioSystem != null) {
                state.audioSystem.startPlay();
            }
            if (state.audioManager != null) {
                state.audioManager.setReverbPreset(
                        ReverbPreset.fromName(state.scene.audioReverbPreset()));
            }
            state.status = "Playing - Shift-F5 stops, F5 resumes when paused";
            LOGGER.info("Play started for scene '{}'", state.scene.name());
        } else {
            state.status = "Already playing - Shift-F5 stops";
        }
    }

    /**
     * Stops Play: restores the pre-Play scene into the live scene
     * object (so the selection and undo stack keep working against
     * the restored contents), clears the per-drag edit state (it
     * holds pre-Play component objects), and resets the editor
     * camera from the sidecar. The scene file is byte-identical
     * to before Play and the undo history survives, because the
     * restored scene is the same object the commands hold. The
     * renderer needs no preload: the restored scene is the
     * pre-Play scene, whose assets are already cached from the
     * play frames.
     */
    static void stopPlay(EditorState state, EditorCamera camera) {
        Scene restored = state.playMode.stop();
        if (restored == null) {
            return;
        }
        // Phase 4 (Issue 14): Stop silences every voice Play
        // started — the scene file is restored and the room
        // goes quiet with it. (Null when the state was built
        // without audio; see startPlay.)
        if (state.audioSystem != null) {
            state.audioSystem.stopPlay();
        }
        if (state.inputManager != null) {
            state.inputManager.setCursorCaptured(false);
        }
        state.scene.copyFrom(restored);
        clearTransientEditState(state);
        camera.reset();
        camera.fromJson(state.scene.editorBlock());
        state.status = "Stopped - scene restored exactly as before Play";
        LOGGER.info("Play stopped for scene '{}'; scene restored from snapshot", state.scene.name());
    }

    /** Pauses Play: the frame keeps rendering, the scene stops advancing. */
    static void pausePlay(EditorState state) {
        if (state.playMode.pause()) {
            // Phase 5 (Issue 15): pausing releases the
            // captured cursor, so the Pause button and the
            // toolbar are clickable again.
            if (state.inputManager != null) {
                state.inputManager.setCursorCaptured(false);
            }
            // Phase 4 (Issue 14): pausing freezes the audio
            // too — music and sources hold, they do not keep
            // playing over a frozen frame. (Null when the state
            // was built without audio; see startPlay.)
            if (state.audioManager != null) {
                state.audioManager.pauseAll();
            }
            state.status = "Paused - F5 resumes, Shift-F5 stops";
        }
    }

    /** Resumes a paused Play. */
    static void resumePlay(EditorState state) {
        if (state.playMode.resume()) {
            // Phase 5 (Issue 15): resuming re-captures the
            // cursor for mouse look.
            if (state.inputManager != null) {
                state.inputManager.setCursorCaptured(true);
            }
            if (state.audioManager != null) {
                state.audioManager.resumeAll();
            }
            state.status = "Playing - Shift-F5 stops";
        }
    }

    /**
     * Clears the per-drag edit state: scrub starts, text edits,
     * multi-select bases, the armed remove, the gizmo drag and
     * any browser pick/drag in flight. They hold component
     * objects from before a restore, so after a Stop they would
     * act on objects the scene no longer has. The same set the
     * scene swap clears, minus the scene-level state (selection,
     * undo history, dirty flag) that a Stop deliberately keeps.
     */
    private static void clearTransientEditState(EditorState state) {
        state.scrubBefore.clear();
        state.textEditBefore.clear();
        state.textEditText.clear();
        state.multiBase.clear();
        state.removeArmed = null;
        state.addComponentChoice = null;
        state.gizmoDrag = null;
        state.dragEntity = null;
        state.pickField = null;
        state.browserDragAsset = null;
        state.hoveredAxis = Gizmo.Axis.NONE;
    }

    /** Single-key shortcuts — never while a text field is focused (then they are typing). */
    private static void handleShortcuts(InputSnapshot input, EditorState state,
                                        EditorCamera camera, EditorSelection selection) {
        Scene scene = state.scene;
        if (input.keysPressed().contains("HOME")) {
            state.status = "Default view";
        }
        if (input.keysPressed().contains("F") && !selection.isEmpty()) {
            focusSelection(camera, selection, scene);
            state.status = "Focused selection";
        }
        if (input.keysPressed().contains("A") && input.ctrlDown()) {
            selection.selectAll(scene);
            state.status = selection.size() + " entities selected";
        }
        if (input.keysPressed().contains("W") && !input.rightDown()) {
            state.gizmoMode = Gizmo.Mode.TRANSLATE;
            state.status = "Move gizmo (W)";
        }
        if (input.keysPressed().contains("E") && !input.rightDown()) {
            state.gizmoMode = Gizmo.Mode.ROTATE;
            state.status = "Rotate gizmo (E)";
        }
        if (input.keysPressed().contains("R") && !input.rightDown()) {
            state.gizmoMode = Gizmo.Mode.SCALE;
            state.status = "Scale gizmo (R)";
        }
        if (input.keysPressed().contains("F5") && !input.shiftDown()) {
            startPlay(state);
        }
        if (input.keysPressed().contains("Z") && input.ctrlDown() && !input.shiftDown()) {
            undo(state, selection);
        }
        if ((input.keysPressed().contains("Y") && input.ctrlDown())
                || (input.keysPressed().contains("Z") && input.ctrlDown() && input.shiftDown())) {
            redo(state, selection);
        }
        if (input.keysPressed().contains("DELETE") && !selection.isEmpty()) {
            deleteSelection(state, selection);
        }
    }

    /** Undoes one command; a failure is a status message, never a crash. */
    private static void undo(EditorState state, EditorSelection selection) {
        if (!state.undoStack.canUndo()) {
            state.status = "Nothing to undo";
            return;
        }
        String label = state.undoStack.undoLabel();
        try {
            state.undoStack.undo();
            state.dirty = true;
            state.status = "Undid " + label;
        } catch (IllegalStateException | IllegalArgumentException e) {
            state.status = "Undo failed: " + e.getMessage();
        }
        pruneSelection(selection, state.scene);
    }

    /** Redoes one undone command; a failure is a status message, never a crash. */
    private static void redo(EditorState state, EditorSelection selection) {
        if (!state.undoStack.canRedo()) {
            state.status = "Nothing to redo";
            return;
        }
        String label = state.undoStack.redoLabel();
        try {
            state.undoStack.redo();
            state.dirty = true;
            state.status = "Redid " + label;
        } catch (IllegalStateException | IllegalArgumentException e) {
            state.status = "Redo failed: " + e.getMessage();
        }
        pruneSelection(selection, state.scene);
    }

    /** Drops entities the scene no longer has from the selection (after undo/redo). */
    private static void pruneSelection(EditorSelection selection, Scene scene) {
        List<Entity> gone = new ArrayList<>();
        for (Entity entity : selection.entities()) {
            if (scene.getEntity(entity.id) == null) {
                gone.add(entity);
            }
        }
        for (Entity entity : gone) {
            selection.remove(entity);
        }
    }

    /** Deletes the selection as one undo step (a parent's snapshot covers its subtree). */
    private static void deleteSelection(EditorState state, EditorSelection selection) {
        List<Entity> topmost = topmostEntities(state.scene, selection.entities());
        if (topmost.isEmpty()) {
            return;
        }
        List<EditorCommand> deletes = new ArrayList<>();
        for (Entity entity : topmost) {
            deletes.add(new DeleteEntityCommand(state.scene, entity));
        }
        String label = topmost.size() == 1
                ? "Delete " + state.scene.nameOf(topmost.get(0))
                : "Delete " + topmost.size() + " entities";
        try {
            state.undoStack.execute(new CompositeCommand(deletes, label));
            selection.clear();
            state.dirty = true;
            state.status = label;
        } catch (IllegalStateException | IllegalArgumentException e) {
            state.status = "Delete failed: " + e.getMessage();
        }
    }

    /** The selected entities with no selected ancestor — deleting a parent deletes its subtree. */
    private static List<Entity> topmostEntities(Scene scene, List<Entity> entities) {
        Set<Long> ids = new HashSet<>();
        for (Entity entity : entities) {
            ids.add(entity.id);
        }
        List<Entity> topmost = new ArrayList<>();
        for (Entity entity : entities) {
            boolean hasSelectedAncestor = false;
            Parent parent = scene.getComponent(entity, Parent.class);
            while (parent != null) {
                if (ids.contains(parent.parentEntityId())) {
                    hasSelectedAncestor = true;
                    break;
                }
                Entity parentEntity = scene.getEntity(parent.parentEntityId());
                parent = parentEntity == null
                        ? null : scene.getComponent(parentEntity, Parent.class);
            }
            if (!hasSelectedAncestor) {
                topmost.add(entity);
            }
        }
        return topmost;
    }

    /** Gizmo hover and drags: an axis click starts a drag, release commits one command. */
    private static void handleGizmoInput(InputSnapshot input, EditorState state, EditorCamera camera,
                                         EditorSelection selection, EditorLayout.Regions regions) {
        Vec3 pivot = gizmoPivot(state, selection);
        if (state.gizmoDrag != null) {
            EditorPicker.Ray ray = EditorPicker.rayFromMouse(
                    input.mouseX(), input.mouseY(), regions.viewport(), camera);
            if (input.leftDown()) {
                Map<Entity, Transform> updated = state.gizmoDrag.update(
                        ray, input.ctrlDown(), state.snapStep);
                applyTransforms(state.scene, updated);
            } else {
                Map<Entity, Transform> updated = state.gizmoDrag.update(
                        ray, input.ctrlDown(), state.snapStep);
                applyTransforms(state.scene, updated);
                commitGizmoDrag(state, updated);
                state.gizmoDrag = null;
            }
            return;
        }
        if (pivot == null || !regions.viewport().contains(input.mouseX(), input.mouseY())) {
            state.hoveredAxis = Gizmo.Axis.NONE;
            return;
        }
        EditorPicker.Ray ray = EditorPicker.rayFromMouse(
                input.mouseX(), input.mouseY(), regions.viewport(), camera);
        Gizmo.Axis hovered = Gizmo.hoveredAxis(ray, pivot, camera);
        state.hoveredAxis = hovered;
        if (!input.leftClicked() || hovered == Gizmo.Axis.NONE) {
            return;
        }
        // The centre square is the translate gizmo's free move;
        // in rotate mode it has no meaning, so it does not start a drag.
        if (state.gizmoMode == Gizmo.Mode.ROTATE && hovered == Gizmo.Axis.CENTRE) {
            return;
        }
        Map<Entity, Transform> start = startTransforms(state, selection);
        if (start.isEmpty()) {
            return;
        }
        state.gizmoDrag = Gizmo.begin(state.gizmoMode, hovered, ray, pivot, camera, start);
    }

    /** Cancels a gizmo drag (Escape): the starting transforms go back, with no undo entry. */
    private static void cancelGizmoDrag(EditorState state) {
        if (state.gizmoDrag == null) {
            return;
        }
        applyTransforms(state.scene, state.gizmoDrag.startTransforms());
        state.gizmoDrag = null;
        state.status = "Gizmo drag cancelled";
    }

    /** Commits a finished gizmo drag as one command — unless nothing moved. */
    private static void commitGizmoDrag(EditorState state, Map<Entity, Transform> updated) {
        Gizmo.Drag drag = state.gizmoDrag;
        Map<Entity, Transform> start = drag.startTransforms();
        boolean moved = false;
        for (Map.Entry<Entity, Transform> entry : updated.entrySet()) {
            Transform before = start.get(entry.getKey());
            if (before == null || !before.equals(entry.getValue())) {
                moved = true;
                break;
            }
        }
        if (!moved) {
            return;
        }
        String what = start.size() == 1
                ? state.scene.nameOf(start.keySet().iterator().next())
                : start.size() + " entities";
        String label = switch (drag.mode()) {
            case TRANSLATE -> "Move " + what;
            case ROTATE -> "Rotate " + what;
            case SCALE -> "Scale " + what;
        };
        state.undoStack.pushApplied(new MoveEntitiesCommand(state.scene, start, updated, label));
        state.dirty = true;
        state.status = label;
    }

    /** The gizmo's pivot: the centre of the selected entities' world positions. */
    static Vec3 gizmoPivot(EditorState state, EditorSelection selection) {
        Vec3 sum = Vec3.ZERO;
        int count = 0;
        for (Entity entity : selection.entities()) {
            Transform transform = state.scene.getComponent(entity, Transform.class);
            if (transform == null) {
                continue;
            }
            sum = sum.add(transform.worldMatrix().transformPoint(Vec3.ZERO));
            count++;
        }
        if (count == 0) {
            return null;
        }
        return new Vec3(sum.x() / count, sum.y() / count, sum.z() / count);
    }

    /** The drag's starting transforms (copies) for the selected entities that have one. */
    private static Map<Entity, Transform> startTransforms(EditorState state, EditorSelection selection) {
        Map<Entity, Transform> start = new LinkedHashMap<>();
        for (Entity entity : selection.entities()) {
            Transform transform = state.scene.getComponent(entity, Transform.class);
            if (transform != null) {
                start.put(entity, ComponentCopy.copyTransform(transform));
            }
        }
        return start;
    }

    private static void applyTransforms(Scene scene, Map<Entity, Transform> transforms) {
        for (Map.Entry<Entity, Transform> entry : transforms.entrySet()) {
            scene.addComponent(entry.getKey(), ComponentCopy.copyTransform(entry.getValue()));
        }
    }

    /** Outliner clicks: eye toggles, row select, drag-to-reparent — all through commands now. */
    private static void handleOutlinerInput(InputSnapshot input, EditorState state,
                                            EditorSelection selection, EditorLayout.Regions regions) {
        Scene scene = state.scene;
        List<OutlinerModel.Row> rows = OutlinerModel.rows(scene, state.query);
        UiRect content = outlinerRowsRect(regions.outliner());
        if (input.leftClicked() && regions.outliner().contains(input.mouseX(), input.mouseY())) {
            int index = rowIndexAt(input.mouseY(), content);
            if (index >= 0 && index < Math.min(rows.size(), MAX_OUTLINER_ROWS)) {
                OutlinerModel.Row row = rows.get(index);
                UiRect rowRect = rowRect(content, index);
                // The eye toggle sits after the "[M]" icon; the
                // offsets must match drawOutlinerRow, which draws
                // icon, eye, then name at fixed offsets.
                float eyeX = rowRect.x() + row.depth() * 16 + ROW_ICON_WIDTH;
                if (scene.hasComponent(row.entity(), MeshRenderer.class)
                        && input.mouseX() >= eyeX && input.mouseX() < eyeX + ROW_EYE_WIDTH) {
                    toggleVisibility(state, row.entity());
                    return;
                }
                state.dragEntity = row.entity();
            }
        }
        if (input.leftReleased() && state.dragEntity != null) {
            int index = rowIndexAt(input.mouseY(), content);
            if (index >= 0 && index < Math.min(rows.size(), MAX_OUTLINER_ROWS)
                    && regions.outliner().contains(input.mouseX(), input.mouseY())) {
                OutlinerModel.Row target = rows.get(index);
                if (target.entity().equals(state.dragEntity)) {
                    if (input.shiftDown()) {
                        selection.toggle(target.entity());
                    } else {
                        selection.select(target.entity());
                    }
                } else {
                    reparent(state, state.dragEntity, target.entity());
                }
            } else if (!regions.outliner().contains(input.mouseX(), input.mouseY())
                    && !regions.viewport().contains(input.mouseX(), input.mouseY())) {
                // Released outside any row: reparent to the root.
                reparent(state, state.dragEntity, null);
            }
            state.dragEntity = null;
        }
    }

    /** Reparents through a command: a refused reparent is a status message, not a crash. */
    private static void reparent(EditorState state, Entity entity, Entity newParent) {
        try {
            state.undoStack.execute(new ReparentCommand(state.scene, entity, newParent));
            state.dirty = true;
            state.status = newParent == null
                    ? "Moved '" + state.scene.nameOf(entity) + "' to the root"
                    : "Reparented '" + state.scene.nameOf(entity) + "' under '"
                            + state.scene.nameOf(newParent) + "'";
        } catch (IllegalStateException | IllegalArgumentException e) {
            state.status = e.getMessage();
        }
    }

    /** Viewport clicks: pick an entity, or deselect on empty space. */
    private static void handleViewportClick(InputSnapshot input, EditorState state,
                                            EditorCamera camera, EditorSelection selection,
                                            EditorLayout.Regions regions) {
        if (!input.leftClicked() || state.activeSplitter != null || state.dragEntity != null
                || state.gizmoDrag != null || state.browserDragAsset != null) {
            return;
        }
        if (!regions.viewport().contains(input.mouseX(), input.mouseY())) {
            return;
        }
        // A click on a gizmo axis starts a drag (handled above),
        // never a pick.
        if (state.hoveredAxis != Gizmo.Axis.NONE) {
            return;
        }
        EditorPicker.Ray ray = EditorPicker.rayFromMouse(
                input.mouseX(), input.mouseY(), regions.viewport(), camera);
        Entity hit = EditorPicker.pick(state.scene, ray);
        if (hit == null) {
            selection.clear();
            state.status = "Nothing selected";
        } else if (input.shiftDown()) {
            selection.toggle(hit);
            state.status = selection.size() + " entities selected";
        } else {
            selection.select(hit);
            state.status = "Selected '" + state.scene.nameOf(hit) + "'";
        }
    }

    /** A browser drag released over the viewport places the asset; elsewhere it places nothing. */
    private static void handleBrowserDrop(InputSnapshot input, EditorState state,
                                          EditorSelection selection, EditorCamera camera,
                                          EditorLayout.Regions regions) {
        if (state.browserDragAsset == null || !input.leftReleased()) {
            return;
        }
        String assetId = state.browserDragAsset;
        state.browserDragAsset = null;
        float moved = Math.max(Math.abs(input.mouseX() - state.browserDragStartX),
                Math.abs(input.mouseY() - state.browserDragStartY));
        if (moved < DRAG_MIN_PIXELS) {
            return;
        }
        if (state.database == null) {
            state.status = "No asset database";
            return;
        }
        AssetRecord record = state.database.get(assetId).orElse(null);
        if (record == null) {
            state.status = "Asset '" + assetId + "' is no longer in the database";
            return;
        }
        if (!regions.viewport().contains(input.mouseX(), input.mouseY())) {
            // §4.9: dragging an asset onto empty space places
            // nothing, and never crashes.
            state.status = "Dragged '" + assetId + "' onto empty space - nothing placed";
            return;
        }
        EditorPicker.Ray ray = EditorPicker.rayFromMouse(
                input.mouseX(), input.mouseY(), regions.viewport(), camera);
        Vec3 at = ContentBrowserView.dropPoint(ray, camera);
        ContentBrowserView.placeAsset(state, selection, camera, record, at);
    }

    /**
     * Builds one UI frame: toolbar, outliner, details, browser, viewport overlay, gizmo.
     * Package-visible for the visual test, which renders one editor frame directly.
     */
    static UiDrawList buildUi(UiContext ui, InputSnapshot input, EditorState state,
                                      EditorSelection selection, EditorCamera camera,
                                      EditorLayout.Regions regions) {
        return buildUi(ui, input, state, selection, camera, regions, 1 / 60f);
    }

    /**
     * Builds one frame of the editor UI. {@code dtSeconds} feeds
     * the Controls panel's calibration run (the 6-argument
     * overload uses 1/60 s, for the editor tests that drive the
     * UI without a frame clock).
     */
    static UiDrawList buildUi(UiContext ui, InputSnapshot input, EditorState state,
                                      EditorSelection selection, EditorCamera camera,
                                      EditorLayout.Regions regions, float dtSeconds) {
        ui.beginFrame(new UiInput(input.mouseX(), input.mouseY(), input.leftDown(),
                input.leftClicked(), input.leftReleased(), input.middleDown(), input.rightDown(),
                input.scrollY(), input.keysDown(), input.keysPressed(), input.typedText(),
                input.shiftDown(), input.ctrlDown()));
        buildToolbar(ui, input, state, selection, camera, regions.toolbar());
        if (state.playMode.isEditing()) {
            buildOutliner(ui, state, selection, regions.outliner());
            DetailsPanel.build(ui, input, state, selection, regions.details());
        } else {
            // Playing: the Outliner and Details are disabled, with
            // the "Playing — Stop to edit" banner the plan asks
            // for, so the user cannot edit a running game into an
            // inconsistent state. The browser stays visible (its
            // drops are gated in handleInput), the viewport shows
            // the game.
            buildPlayingBanner(ui, regions.outliner(), "Outliner");
            buildPlayingBanner(ui, regions.details(), "Details");
        }
        ContentBrowserView.build(ui, input, state, regions.browser());
        buildViewportOverlay(ui, state, camera, regions.viewport());
        // Phase 5 (Issue 15): the Controls panel — remapping,
        // profiles, sensitivity, dead zones, calibration —
        // over the viewport, when the toolbar toggles it on.
        if (state.showControls && state.playMode.isEditing()) {
            ControlsPanel.build(ui, state, regions.viewport(), dtSeconds);
        }
        // The grid, the axis triad and the gizmo are editing
        // tools: they are not drawn while playing, or they
        // would float over the game view (the first play golden
        // caught the gizmo spanning the viewport).
        if (state.playMode.isEditing()) {
            buildGrid(ui, camera, regions.viewport());
            buildAxisTriad(ui, camera, regions.viewport());
            buildGizmo(ui, state, selection, camera, regions.viewport());
        }
        if (state.savePrompt != SavePrompt.NONE) {
            buildSavePrompt(ui, input, state, camera, regions.viewport());
        }
        String tooltip = ui.hoveredTooltip();
        if (tooltip != null) {
            // The tooltip for the widget under the mouse, in a dark
            // chip at the bottom of the viewport.
            UiRect viewport = regions.viewport();
            float chipWidth = Math.min(viewport.width() - 8,
                    ui.textWidth(tooltip, UiContext.TEXT_SIZE) + 16);
            ui.fill(new UiRect(viewport.x() + 4, viewport.bottom() - 26, chipWidth, 22),
                    UiContext.PANEL_TITLE_BG);
            ui.label(tooltip, viewport.x() + 12, viewport.bottom() - 22,
                    UiContext.TEXT_SIZE, UiContext.TEXT);
        }
        buildStatusBar(ui, state, camera, regions.statusBar());
        drawSplitterGrip(ui, regions.verticalSplitter(), true);
        drawSplitterGrip(ui, regions.outlinerDetailsSplitter(), false);
        drawSplitterGrip(ui, regions.browserSplitter(), false);
        return ui.endFrame();
    }

    /**
     * The status bar along the bottom (2026-12-07 editor UI
     * review, finding 10): the status message on the left —
     * "Ready" used to sit stranded and dim at the toolbar's
     * top-right — and the entity count on the right. It is
     * always visible, even when the toolbar has no room for
     * the status.
     */
    private static void buildStatusBar(UiContext ui, EditorState state, EditorCamera camera,
                                       UiRect statusBar) {
        // No panel: at 22 px tall, a panel's 8 px padding would
        // leave a 6 px content rect and clip the text away.
        ui.fill(statusBar, UiContext.PANEL_BG);
        String status = state.status == null || state.status.isEmpty() ? "Ready" : state.status;
        ui.label(status, statusBar.x() + 8, statusBar.y() + 4,
                UiContext.BODY_TEXT_SIZE, UiContext.TEXT_DIM);
        String count = state.scene.entityCount()
                + (state.scene.entityCount() == 1 ? " entity" : " entities");
        float countWidth = ui.textWidth(count, UiContext.BODY_TEXT_SIZE);
        ui.label(count, statusBar.right() - 8 - countWidth, statusBar.y() + 4,
                UiContext.BODY_TEXT_SIZE, UiContext.TEXT_DIM);
    }

    /**
     * A splitter bar with a visible grip (2026-12-07 editor UI
     * review, finding 10 — the splitters were undiscoverable):
     * the bar plus three short lines across it, and a tooltip
     * naming it, so the mouse-over hint says what it does.
     */
    private static void drawSplitterGrip(UiContext ui, UiRect splitter, boolean vertical) {
        ui.fill(splitter, UiContext.SPLITTER_BG);
        int gripColour = 0xFF6A7280;
        if (vertical) {
            float centreX = splitter.x() + splitter.width() / 2;
            float centreY = splitter.y() + splitter.height() / 2;
            for (float offset : new float[]{-14, 0, 14}) {
                ui.fill(new UiRect(centreX - 1, centreY + offset - 4, 2, 8), gripColour);
            }
        } else {
            float centreX = splitter.x() + splitter.width() / 2;
            float centreY = splitter.y() + splitter.height() / 2;
            for (float offset : new float[]{-14, 0, 14}) {
                ui.fill(new UiRect(centreX + offset - 4, centreY - 1, 8, 2), gripColour);
            }
        }
        ui.tooltip("Drag to resize", splitter);
    }

    /**
     * The ground grid (2026-12-07 editor UI review, finding
     * 7): metre lines on the y = 0 plane, ±10 m, with the X
     * axis in the gizmo's red and the Z axis in its blue — the
     * empty viewport had no scale at all. Each line is drawn
     * in 1 m segments and clipped to the viewport, so a line
     * running off-screen never draws over the side panels.
     */
    private static void buildGrid(UiContext ui, EditorCamera camera, UiRect viewport) {
        for (int line = -GRID_EXTENT; line <= GRID_EXTENT; line++) {
            boolean isAxis = line == 0;
            drawGridLine(ui, camera, viewport,
                    new Vec3(line, 0, -GRID_EXTENT), new Vec3(line, 0, GRID_EXTENT),
                    isAxis ? Gizmo.axisColour(Gizmo.Axis.Z) : GRID_COLOUR);
            drawGridLine(ui, camera, viewport,
                    new Vec3(-GRID_EXTENT, 0, line), new Vec3(GRID_EXTENT, 0, line),
                    isAxis ? Gizmo.axisColour(Gizmo.Axis.X) : GRID_COLOUR);
        }
    }

    /** One grid line, in 1 m segments so a line that leaves the frame clips cleanly. */
    private static void drawGridLine(UiContext ui, EditorCamera camera, UiRect viewport,
                                     Vec3 from, Vec3 to, int colour) {
        Vec3 step = to.add(from.multiply(-1)).multiply(1.0f / (2 * GRID_EXTENT));
        Vec3 previous = from;
        float[] previousScreen = Gizmo.project(previous, camera, viewport);
        for (int index = 1; index <= 2 * GRID_EXTENT; index++) {
            Vec3 point = from.add(step.multiply(index));
            float[] screen = Gizmo.project(point, camera, viewport);
            if (previousScreen != null && screen != null) {
                float[] clipped = clipLineToViewport(previousScreen[0], previousScreen[1],
                        screen[0], screen[1], viewport);
                if (clipped != null) {
                    ui.line(clipped[0], clipped[1], clipped[2], clipped[3], 1, colour);
                }
            }
            previousScreen = screen;
        }
    }

    /**
     * The axis triad in the viewport's bottom-left corner: the
     * camera's X (red), Y (green) and Z (blue) directions as
     * screen-space arms, so the view orientation is always
     * readable even when the scene itself is empty.
     */
    private static void buildAxisTriad(UiContext ui, EditorCamera camera, UiRect viewport) {
        float originX = viewport.x() + 28;
        float originY = viewport.bottom() - 28;
        Vec3 right = camera.right();
        Vec3 up = camera.up();
        for (Gizmo.Axis axis : new Gizmo.Axis[]{Gizmo.Axis.X, Gizmo.Axis.Y, Gizmo.Axis.Z}) {
            Vec3 direction = Gizmo.axisDirection(axis);
            float screenX = direction.x() * right.x() + direction.y() * right.y()
                    + direction.z() * right.z();
            float screenY = -(direction.x() * up.x() + direction.y() * up.y()
                    + direction.z() * up.z());
            float length = (float) Math.sqrt(screenX * screenX + screenY * screenY);
            if (length < 0.01f) {
                continue;
            }
            float endX = originX + screenX / length * TRIAD_ARM;
            float endY = originY + screenY / length * TRIAD_ARM;
            int colour = Gizmo.axisColour(axis);
            ui.line(originX, originY, endX, endY, 2, colour);
            ui.label(axis.name(), endX + (screenX >= 0 ? 4 : -10), endY - 7,
                    UiContext.CAPTION_TEXT_SIZE, colour);
        }
    }

    /** A region disabled while playing: its title and the "Playing - Stop to edit" banner. */
    private static void buildPlayingBanner(UiContext ui, UiRect region, String title) {
        UiRect content = ui.panel("playing-" + title.toLowerCase(), title, region);
        ui.label("Playing - Stop to edit", content.x(), content.y());
        ui.endPanel();
    }

    /**
     * A toolbar button with its tooltip: the width is measured
     * from the label, never guessed — the old hard-coded widths
     * were how "Speed" lost its "d" and how the buttons drifted.
     * Draws the button at (x, y), shows the tooltip on hover,
     * runs the action when clicked. Returns the x after the
     * button (2 px gap).
     *
     * <p>Padding is 5 px a side, not the panel's 8: at 1024 px
     * wide the toolbar controls only just fit, and 8 px pushed
     * the last one (Controls) off the window. It was 6 px for
     * fifteen controls; the sixteenth (the X-ray toggle,
     * Chapter 15 §15.6c) needs 5 px, or Controls runs 22 px
     * past the window — the padding is the largest value that
     * fits every control, and it drops when a control is added.
     */
    private static final float TOOLBAR_BUTTON_PADDING = 5;

    private static float toolbarButton(UiContext ui, String id, String label, String tooltip,
                                       float x, float y, Runnable action) {
        float width = ui.textWidth(label, UiContext.TEXT_SIZE) + 2 * TOOLBAR_BUTTON_PADDING;
        UiRect rect = new UiRect(x, y, width, UiContext.ROW_HEIGHT);
        if (ui.button(id, label, rect)) {
            action.run();
        }
        ui.tooltip(tooltip, rect);
        return x + width + 2;
    }

    /**
     * A toolbar toggle button (the gizmo modes, the Controls
     * panel): same measured width, but the active state is a
     * highlighted background — never "[ ]" brackets in the
     * label, which changed the label width and shifted every
     * button after it when toggled (2026-12-07 editor UI
     * review, finding 5).
     */
    private static float toolbarToggleButton(UiContext ui, String id, String label, String tooltip,
                                            float x, float y, boolean active, Runnable action) {
        float width = ui.textWidth(label, UiContext.TEXT_SIZE) + 2 * TOOLBAR_BUTTON_PADDING;
        UiRect rect = new UiRect(x, y, width, UiContext.ROW_HEIGHT);
        if (ui.toggleButton(id, label, rect, active)) {
            action.run();
        }
        ui.tooltip(tooltip, rect);
        return x + width + 2;
    }

    /** A toolbar accent button (Play): the primary action, in the accent colour. */
    private static float toolbarAccentButton(UiContext ui, String id, String label, String tooltip,
                                            float x, float y, Runnable action) {
        float width = ui.textWidth(label, UiContext.TEXT_SIZE) + 2 * TOOLBAR_BUTTON_PADDING;
        UiRect rect = new UiRect(x, y, width, UiContext.ROW_HEIGHT);
        if (ui.accentButton(id, label, rect)) {
            action.run();
        }
        ui.tooltip(tooltip, rect);
        return x + width + 2;
    }

    /** A 1 px vertical divider between toolbar groups. Returns the x after it. */
    private static float toolbarSeparator(UiContext ui, float x, float y) {
        ui.fill(new UiRect(x, y + 2, 1, UiContext.ROW_HEIGHT - 4), UiContext.TEXT_FIELD_BORDER);
        return x + 6;
    }

    /** Play / Pause / Stop while playing or paused; returns the x after the buttons. */
    private static float buildPlayButtons(UiContext ui, EditorState state, EditorCamera camera,
                                          UiRect content, float x) {
        if (state.playMode.isPaused()) {
            x = toolbarAccentButton(ui, "play-resume", "Play",
                    "Play (F5) - resume the preview", x, content.y(),
                    () -> resumePlay(state));
        } else {
            x = toolbarButton(ui, "play-pause", "Pause",
                    "Pause - freeze the preview, keep rendering", x, content.y(),
                    () -> pausePlay(state));
        }
        return toolbarButton(ui, "play-stop", "Stop",
                "Stop (Shift-F5) - restore the scene exactly as before Play",
                x, content.y(), () -> stopPlay(state, camera));
    }

    /**
     * The toolbar, grouped with separators (2026-12-07 editor
     * UI review, finding 5 — fifteen identical buttons in one
     * flat run): File | Add | View | Edit | Gizmo | Snap | Play.
     * It is a plain panel, no title bar: the old panel's title
     * bar (24 px) plus padding put the 24 px buttons 8 px out
     * of the 48 px toolbar (finding 1), and "Editor - …"
     * duplicated the window title (finding 12). Buttons are
     * measured, the Speed slider is 170 px, and the status only
     * draws when it fits — it always shows in the status bar.
     */
    private static void buildToolbar(UiContext ui, InputSnapshot input, EditorState state,
                                     EditorSelection selection, EditorCamera camera, UiRect toolbar) {
        UiRect content = ui.panelPlain("toolbar", toolbar);
        float x = content.x();
        float y = content.y();
        if (!state.playMode.isEditing()) {
            // Playing: the edit controls are gone — only Play,
            // Pause and Stop act, and the status stays readable.
            x = buildPlayButtons(ui, state, camera, content, x);
            drawToolbarStatus(ui, state, toolbar, x);
            ui.endPanel();
            return;
        }
        x = toolbarButton(ui, "save", "Save",
                "Save (Ctrl-S) - write the scene and editor camera to disk",
                x, y, () -> save(state, camera));
        x = toolbarSeparator(ui, x, y);
        x = toolbarButton(ui, "add-cube", "Cube",
                "Add a cube at the camera target", x, y,
                () -> addPrimitive(state, selection, camera, "primitive:cube", "Cube"));
        x = toolbarButton(ui, "add-sphere", "Sphere",
                "Add a sphere at the camera target", x, y,
                () -> addPrimitive(state, selection, camera, "primitive:sphere", "Sphere"));
        x = toolbarButton(ui, "add-light", "Light",
                "Add a point light above the camera target", x, y,
                () -> addLight(state, selection, camera));
        x = toolbarButton(ui, "add-empty", "Empty",
                "Add an empty entity - name it PlayerStart for the spawn point",
                x, y, () -> addEmpty(state, selection, camera));
        x = toolbarSeparator(ui, x, y);
        x = toolbarButton(ui, "ortho", camera.orthographic() ? "Ortho" : "Persp",
                "Perspective view - click for Orthographic (or the other way round)",
                x, y, () -> {
                    camera.setOrthographic(!camera.orthographic());
                    state.status = camera.orthographic() ? "Orthographic view" : "Perspective view";
                });
        // 170 px, the review's lower bound: the old 100 px slot
        // gave "Speed" 40 px for a 42 px label and sliced the
        // "d" in half. The label is measured now, the track has
        // a border, and the value reads as "1x" beside it.
        float speed = ui.slider("camera-speed", "Speed", camera.speed(),
                EditorCamera.MIN_SPEED, EditorCamera.MAX_SPEED,
                new UiRect(x, y, 170, UiContext.ROW_HEIGHT));
        camera.setSpeed(speed);
        x += 170 + 2;
        // X-ray (Chapter 15 §15.6c): hides roofs and
        // camera-side walls in the viewport, so the designer
        // sees inside a roofed room. The label is short on
        // purpose — at 1024 px wide the toolbar only just
        // fits, and "Show interior" pushed the last button
        // off the window.
        x = toolbarToggleButton(ui, "xray", "X-ray",
                "X-ray - hide roofs and camera-side walls so the room reads in the viewport",
                x, y, state.xrayCutaway, () -> {
                    state.xrayCutaway = !state.xrayCutaway;
                    state.status = state.xrayCutaway ? "X-ray on" : "X-ray off";
                });
        x = toolbarSeparator(ui, x, y);
        x = toolbarButton(ui, "undo", "Undo", "Undo (Ctrl-Z)",
                x, y, () -> undo(state, selection));
        x = toolbarButton(ui, "redo", "Redo", "Redo (Ctrl-Y)",
                x, y, () -> redo(state, selection));
        x = toolbarSeparator(ui, x, y);
        // Segmented gizmo modes: one group, the active mode
        // highlighted, no brackets (see toolbarToggleButton).
        for (Gizmo.Mode mode : Gizmo.Mode.values()) {
            String label = switch (mode) {
                case TRANSLATE -> "Move";
                case ROTATE -> "Rotate";
                case SCALE -> "Scale";
            };
            String tooltip = switch (mode) {
                case TRANSLATE -> "Move gizmo (W) - drag an axis to move along it";
                case ROTATE -> "Rotate gizmo (E) - drag a ring to rotate around it";
                case SCALE -> "Scale gizmo (R) - drag an axis to scale along it";
            };
            x = toolbarToggleButton(ui, "gizmo-" + mode.name().toLowerCase(), label, tooltip,
                    x, y, state.gizmoMode == mode, () -> {
                        state.gizmoMode = mode;
                        state.status = switch (mode) {
                            case TRANSLATE -> "Move gizmo (W)";
                            case ROTATE -> "Rotate gizmo (E)";
                            case SCALE -> "Scale gizmo (R)";
                        };
                    });
        }
        x = toolbarSeparator(ui, x, y);
        x = toolbarButton(ui, "snap", "Snap " + formatSnap(state.snapStep),
                "Grid snap step - hold Ctrl while dragging to snap", x, y, () -> {
                    state.snapStep = nextSnapStep(state.snapStep);
                    state.status = "Grid snap " + formatSnap(state.snapStep)
                            + " (hold Ctrl while dragging)";
                });
        if (state.recoveryAvailable) {
            x = toolbarButton(ui, "restore-autosave", "Restore autosave",
                    "Restore the autosave - the scene file is untouched until you save",
                    x, y, () -> state.pendingRecovery = true);
        }
        x = toolbarSeparator(ui, x, y);
        // Play (Issue 13): the preview, not the disabled label
        // Issue 11 left here. F5 does the same from the keyboard.
        // Phase 5 (Issue 15): Play walks from the player start
        // (WASD + mouse, or the left stick); Esc pauses.
        x = toolbarAccentButton(ui, "play", "Play",
                "Play (F5) - play the game from the player start. WASD to walk, mouse to look, Esc pauses.",
                x, y, () -> startPlay(state));
        // Phase 5 (Issue 15): the Controls panel — remapping,
        // profiles, sensitivity, dead zones, calibration.
        x = toolbarToggleButton(ui, "controls", "Controls",
                "Controls - rebind actions, switch profiles, calibrate the controller",
                x, y, state.showControls, () -> state.showControls = !state.showControls);
        drawToolbarStatus(ui, state, toolbar, x);
        ui.endPanel();
    }

    /**
     * The right-aligned status in the toolbar, drawn only when
     * it fits after the buttons — at 1024 px wide the buttons
     * fill the toolbar, and the old code drew the status over
     * them. The status bar always shows it, so nothing is lost.
     */
    private static void drawToolbarStatus(UiContext ui, EditorState state, UiRect toolbar, float x) {
        if (state.status == null || state.status.isEmpty()) {
            return;
        }
        float statusWidth = ui.textWidth(state.status, UiContext.TEXT_SIZE);
        float statusX = toolbar.right() - 8 - statusWidth;
        if (statusX < x + 8) {
            return;
        }
        ui.label(state.status, statusX, toolbar.y() + (toolbar.height() - UiContext.TEXT_SIZE) / 2,
                UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
    }

    private static String formatSnap(float step) {
        return step == (int) step ? ((int) step) + "m" : step + "m";
    }

    private static float nextSnapStep(float current) {
        float[] steps = Gizmo.SNAP_STEPS_METRES;
        for (int index = 0; index < steps.length; index++) {
            if (Float.compare(steps[index], current) == 0) {
                return steps[(index + 1) % steps.length];
            }
        }
        return Gizmo.DEFAULT_SNAP_METRES;
    }

    private static void buildOutliner(UiContext ui, EditorState state,
                                      EditorSelection selection, UiRect outliner) {
        UiRect content = ui.panel("outliner", "Outliner", outliner);
        state.query = ui.textField("outliner-search", state.query, "Search outliner...",
                new UiRect(content.x(), content.y(), content.width(), UiContext.ROW_HEIGHT));
        UiRect rowsRect = outlinerRowsRect(outliner);
        List<OutlinerModel.Row> rows = OutlinerModel.rows(state.scene, state.query);
        // Only the rows that fit inside the panel are drawn — the
        // first golden drew all 11 rows and they spilled over the
        // details panel below, because nothing clips the draw list.
        int fits = Math.max(0, (int) (rowsRect.height() / OUTLINER_ROW_HEIGHT));
        int shown = Math.min(rows.size(), Math.min(fits, MAX_OUTLINER_ROWS));
        for (int index = 0; index < shown; index++) {
            OutlinerModel.Row row = rows.get(index);
            UiRect rowRect = rowRect(rowsRect, index);
            drawOutlinerRow(ui, row, rowRect, selection.contains(row.entity()), state.dragEntity);
        }
        if (rows.size() > shown) {
            ui.label("...and " + (rows.size() - shown) + " more",
                    rowsRect.x(), rowsRect.y() + shown * OUTLINER_ROW_HEIGHT,
                    UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
        }
        if (rows.isEmpty()) {
            // An empty panel says why it is empty (2026-12-07
            // editor UI review, finding 9): a scene with no
            // entities, or a search that matched nothing.
            String hint = state.scene.entityCount() == 0
                    ? "No entities yet - add one from the toolbar"
                    : "No entities match '" + state.query + "'";
            ui.label(hint, rowsRect.x(), rowsRect.y(),
                    UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
        }
        ui.endPanel();
    }

    private static void drawOutlinerRow(UiContext ui, OutlinerModel.Row row, UiRect rowRect,
                                        boolean selected, Entity dragEntity) {
        // The highlight is drawn first so the text lands on top of it.
        if (selected) {
            ui.fill(rowRect, UiContext.BUTTON_ACTIVE_BG);
        }
        float indent = row.depth() * 16;
        float x = rowRect.x() + indent;
        float centreY = rowRect.y() + OUTLINER_ROW_HEIGHT / 2;
        // Drawn type glyphs, not "[M] o" text (2026-12-07
        // editor UI review, finding 6): a triangle for a mesh,
        // a diamond for a light, a square for a camera or an
        // empty — with a tooltip naming the type. The eye is a
        // filled dot when visible, a slashed square when hidden.
        // Glyph, eye and name sit at fixed offsets, so the eye
        // toggle's hit area in handleOutlinerInput lands on the
        // drawn eye (ROW_EYE_WIDTH is the 24 px hit area).
        float glyphCentreX = x + ROW_ICON_WIDTH / 2;
        switch (row.type()) {
            case MESH -> ui.drawTriangleGlyph(glyphCentreX, centreY, 5, UiContext.TEXT);
            case LIGHT -> ui.drawDiamondGlyph(glyphCentreX, centreY, 5, UiContext.TEXT);
            case CAMERA, EMPTY -> ui.drawSquareGlyph(glyphCentreX, centreY, 5, UiContext.TEXT);
        }
        ui.tooltip(switch (row.type()) {
            case MESH -> "Mesh";
            case LIGHT -> "Light";
            case CAMERA -> "Camera";
            case EMPTY -> "Empty";
        }, new UiRect(x, rowRect.y(), ROW_ICON_WIDTH, OUTLINER_ROW_HEIGHT));
        if (row.type() == OutlinerModel.EntityType.MESH) {
            ui.drawVisibilityGlyph(x + ROW_ICON_WIDTH + ROW_EYE_WIDTH / 2, centreY, 6,
                    row.visible(), row.visible() ? UiContext.TEXT : UiContext.TEXT_DIM);
        }
        String warning = row.warning() ? " !" : "";
        String dragMark = row.entity().equals(dragEntity) ? " ~" : "";
        ui.label(row.name() + warning + dragMark, x + ROW_ICON_WIDTH + ROW_EYE_WIDTH,
                rowRect.y() + 3);
    }

    private static void buildViewportOverlay(UiContext ui, EditorState state,
                                             EditorCamera camera, UiRect viewport) {
        // A dark chip behind the lines, sized to the longest
        // line — the old fixed 430 px chip was wider than its
        // text and sat on top of the toolbar's spill (2026-12-07
        // editor UI review, finding 1). Playing adds a third
        // line, and the interact prompt a fourth, so the chip
        // grows. The chip starts 8 px below the toolbar, never
        // touching it.
        String firstLine = state.scene.name() + " - " + state.scene.entityCount()
                + (state.scene.entityCount() == 1 ? " entity" : " entities");
        String mode = camera.orthographic() ? "Orthographic" : "Perspective";
        String gizmo = switch (state.gizmoMode) {
            case TRANSLATE -> "Move";
            case ROTATE -> "Rotate";
            case SCALE -> "Scale";
        };
        // Empty undo/redo stacks show nothing (finding 16):
        // "Undo: - Redo: -" is noise, not information.
        String undoLabel = state.undoStack.undoLabel();
        String redoLabel = state.undoStack.redoLabel();
        String secondLine = mode + "  |  " + gizmo;
        if (!undoLabel.isEmpty()) {
            secondLine += "  |  Undo: " + truncate(undoLabel, 16);
        }
        if (!redoLabel.isEmpty()) {
            secondLine += "  |  Redo: " + truncate(redoLabel, 16);
        }
        String playLine = null;
        String promptLine = null;
        if (!state.playMode.isEditing()) {
            playLine = state.playMode.isPaused()
                    ? "Paused - F5 resumes, Shift-F5 stops"
                    : "Playing - WASD walks, mouse looks, Esc pauses - Shift-F5 stops";
            if (state.hudPrompt != null && state.playMode.isPlaying()) {
                promptLine = state.hudPrompt.promptFor(InputAction.INTERACT);
            }
        }
        float chipWidth = Math.max(ui.textWidth(firstLine, UiContext.TEXT_SIZE),
                ui.textWidth(secondLine, UiContext.TEXT_SIZE));
        if (playLine != null) {
            chipWidth = Math.max(chipWidth, ui.textWidth(playLine, UiContext.TEXT_SIZE));
        }
        if (promptLine != null) {
            chipWidth = Math.max(chipWidth, ui.textWidth(promptLine, UiContext.TEXT_SIZE));
        }
        int lines = promptLine != null ? 4 : playLine != null ? 3 : 2;
        ui.fill(new UiRect(viewport.x() + 4, viewport.y() + 8, chipWidth + 16, lines * 20 + 6),
                UiContext.PANEL_TITLE_BG);
        ui.label(firstLine, viewport.x() + 12, viewport.y() + 10,
                UiContext.TEXT_SIZE, UiContext.TEXT);
        ui.label(secondLine, viewport.x() + 12, viewport.y() + 30,
                UiContext.TEXT_SIZE, UiContext.TEXT);
        if (playLine != null) {
            // The Play scope, where the player can see it.
            // Phase 5 (Issue 15): Play walks now — the camera
            // follows the player controller — and the interact
            // prompt follows the current binding, so a remap
            // shows up here immediately.
            ui.label(playLine, viewport.x() + 12, viewport.y() + 50,
                    UiContext.TEXT_SIZE, UiContext.TEXT);
            if (promptLine != null) {
                ui.label(promptLine, viewport.x() + 12, viewport.y() + 70,
                        UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
            }
        }
    }

    private static String truncate(String text, int maxLength) {
        // ASCII "...": the SDF atlas has no U+2026 ellipsis —
        // it rendered as a missing-glyph box (2026-12-07 editor
        // UI review, finding 15).
        return text.length() <= maxLength ? text : text.substring(0, maxLength - 3) + "...";
    }

    /** The gizmo: axes in world space, drawn as screen-space lines over the viewport. */
    private static void buildGizmo(UiContext ui, EditorState state, EditorSelection selection,
                                   EditorCamera camera, UiRect viewport) {
        Vec3 pivot = gizmoPivot(state, selection);
        if (pivot == null) {
            return;
        }
        float[] pivotScreen = Gizmo.project(pivot, camera, viewport);
        if (pivotScreen == null) {
            return;
        }
        float length = Gizmo.axisLength(camera);
        Gizmo.Axis hovered = state.gizmoDrag != null ? state.gizmoDrag.axis() : state.hoveredAxis;
        if (state.gizmoMode == Gizmo.Mode.ROTATE) {
            drawRotateGizmo(ui, pivot, pivotScreen, length, hovered, camera, viewport);
            return;
        }
        for (Gizmo.Axis axis : new Gizmo.Axis[]{Gizmo.Axis.X, Gizmo.Axis.Y, Gizmo.Axis.Z}) {
            Vec3 end = pivot.add(Gizmo.axisDirection(axis).multiply(length));
            float[] endScreen = Gizmo.project(end, camera, viewport);
            if (endScreen == null) {
                continue;
            }
            int colour = axis == hovered ? Gizmo.AXIS_HOVER_COLOUR : Gizmo.axisColour(axis);
            // Clipped to the viewport like the grid: an axis
            // running off-screen must not draw over the panels.
            float[] clipped = clipLineToViewport(pivotScreen[0], pivotScreen[1],
                    endScreen[0], endScreen[1], viewport);
            if (clipped != null) {
                ui.line(clipped[0], clipped[1], clipped[2], clipped[3], 3, colour);
            }
            ui.label(axis.name(), endScreen[0] + 4, endScreen[1] - 7,
                    UiContext.TEXT_SIZE, colour);
            if (state.gizmoMode == Gizmo.Mode.SCALE) {
                ui.fill(new UiRect(endScreen[0] - 5, endScreen[1] - 5, 10, 10), colour);
            }
        }
        if (state.gizmoMode == Gizmo.Mode.TRANSLATE || state.gizmoMode == Gizmo.Mode.SCALE) {
            int centreColour = hovered == Gizmo.Axis.CENTRE
                    ? Gizmo.AXIS_HOVER_COLOUR : 0xFFFFFFFF;
            ui.fill(new UiRect(pivotScreen[0] - 4, pivotScreen[1] - 4, 8, 8), centreColour);
        }
        if (hovered != Gizmo.Axis.NONE) {
            String mode = state.gizmoMode == Gizmo.Mode.TRANSLATE ? "Move"
                    : state.gizmoMode == Gizmo.Mode.ROTATE ? "Rotate" : "Scale";
            String axisName = hovered == Gizmo.Axis.CENTRE ? "centre (camera plane)" : hovered + " axis";
            ui.label(mode + ": " + axisName, pivotScreen[0] + 12, pivotScreen[1] + 12,
                    UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
        }
    }

    /** Rotate gizmo: one ring per axis, in the plane perpendicular to that axis. */
    private static void drawRotateGizmo(UiContext ui, Vec3 pivot, float[] pivotScreen,
                                        float length, Gizmo.Axis hovered,
                                        EditorCamera camera, UiRect viewport) {
        int segments = 24;
        for (Gizmo.Axis axis : new Gizmo.Axis[]{Gizmo.Axis.X, Gizmo.Axis.Y, Gizmo.Axis.Z}) {
            Vec3 direction = Gizmo.axisDirection(axis);
            Vec3 ref = Math.abs(direction.y()) < 0.9f ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
            Vec3 u = direction.cross(ref).normalised();
            Vec3 v = direction.cross(u);
            int colour = axis == hovered ? Gizmo.AXIS_HOVER_COLOUR : Gizmo.axisColour(axis);
            float[] previous = null;
            for (int step = 0; step <= segments; step++) {
                double angle = 2 * Math.PI * step / segments;
                Vec3 point = pivot.add(u.multiply((float) Math.cos(angle) * length))
                        .add(v.multiply((float) Math.sin(angle) * length));
                float[] screen = Gizmo.project(point, camera, viewport);
                if (screen == null) {
                    previous = null;
                    continue;
                }
                if (previous != null) {
                    float[] clipped = clipLineToViewport(previous[0], previous[1],
                            screen[0], screen[1], viewport);
                    if (clipped != null) {
                        ui.line(clipped[0], clipped[1], clipped[2], clipped[3], 2, colour);
                    }
                }
                previous = screen;
            }
            Vec3 end = pivot.add(u.multiply(length));
            float[] endScreen = Gizmo.project(end, camera, viewport);
            if (endScreen != null) {
                ui.label(axis.name(), endScreen[0] + 4, endScreen[1] - 7,
                        UiContext.TEXT_SIZE, colour);
            }
        }
        if (hovered != Gizmo.Axis.NONE) {
            ui.label("Rotate: " + hovered + " axis", pivotScreen[0] + 12, pivotScreen[1] + 12,
                    UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
        }
    }

    /** The save prompt: Save / Don't Save / Cancel, over the viewport. */
    private static void buildSavePrompt(UiContext ui, InputSnapshot input, EditorState state,
                                        EditorCamera camera, UiRect viewport) {
        SavePrompt prompt = state.savePrompt;
        float width = 440;
        float height = 130;
        float x = viewport.x() + Math.max(0, (viewport.width() - width) / 2);
        float y = viewport.y() + Math.max(0, (viewport.height() - height) / 2);
        UiRect content = ui.panel("save-prompt",
                prompt == SavePrompt.OPEN ? "Open scene?" : "Unsaved changes",
                new UiRect(x, y, width, height));
        String message = prompt == SavePrompt.OPEN
                ? "Save changes to " + state.scene.name() + " before opening "
                        + state.pendingSceneOpen.getFileName() + "?"
                : "Save changes to " + state.scene.name() + "?";
        ui.label(message, content.x(), content.y());
        float buttonY = content.y() + 44;
        if (ui.button("save-prompt-save", "Save",
                new UiRect(content.x(), buttonY, 80, UiContext.ROW_HEIGHT))) {
            save(state, camera);
            state.savePrompt = SavePrompt.NONE;
            if (prompt == SavePrompt.CLOSE) {
                state.closing = true;
            }
        }
        if (ui.button("save-prompt-dont-save", "Don't Save",
                new UiRect(content.x() + 88, buttonY, 100, UiContext.ROW_HEIGHT))) {
            state.savePrompt = SavePrompt.NONE;
            if (prompt == SavePrompt.CLOSE) {
                state.closing = true;
            }
        }
        if (ui.button("save-prompt-cancel", "Cancel",
                new UiRect(content.x() + 196, buttonY, 80, UiContext.ROW_HEIGHT))) {
            state.savePrompt = SavePrompt.NONE;
            state.pendingSceneOpen = null;
        }
        ui.endPanel();
    }

    /**
     * The rows area of the outliner: the panel content below the
     * search field. The input handler and the UI builder must use
     * the same rect, or clicks land on the wrong row - so both go
     * through here.
     */
    private static UiRect outlinerRowsRect(UiRect outliner) {
        UiRect content = new UiRect(outliner.x() + UiContext.PADDING,
                outliner.y() + UiContext.TITLE_BAR_HEIGHT + UiContext.PADDING,
                Math.max(0, outliner.width() - 2 * UiContext.PADDING),
                Math.max(0, outliner.height() - UiContext.TITLE_BAR_HEIGHT - 2 * UiContext.PADDING));
        return new UiRect(content.x(), content.y() + UiContext.ROW_HEIGHT + 6,
                content.width(), Math.max(0, content.height() - UiContext.ROW_HEIGHT - 6));
    }

    private static UiRect rowRect(UiRect rowsRect, int index) {
        return new UiRect(rowsRect.x(), rowsRect.y() + index * OUTLINER_ROW_HEIGHT,
                rowsRect.width(), OUTLINER_ROW_HEIGHT);
    }

    private static int rowIndexAt(float mouseY, UiRect rowsRect) {
        // Outside the rows area (above, or below it — over the
        // details panel) there is no row: without the lower
        // bound a click on the details panel selected an
        // outliner row that was never drawn there.
        if (mouseY < rowsRect.y() || mouseY >= rowsRect.y() + rowsRect.height()) {
            return -1;
        }
        return (int) ((mouseY - rowsRect.y()) / OUTLINER_ROW_HEIGHT);
    }

    /** Retitles the window for the open scene ("Triangle Engine - Triangle"). */
    private static void updateWindowTitle(Scene scene) {
        RenderBackend.Context current = context;
        if (current != null) {
            current.setTitle(windowTitleBase + " - " + scene.name());
        }
    }

    /**
     * Frames the whole scene when it carries no saved editor
     * camera — a scene opened for the first time (the default
     * triangle scene has no sidecar) starts with its content
     * visible instead of a default view that may miss it
     * (2026-12-07 editor UI review, finding 7: the viewport
     * looked empty because the triangle filled a few pixels).
     * The scene fills ~30% of the viewport height: focus() at
     * the bounds radius would fill ~42%, so the radius is
     * scaled by 1.4. A scene with a saved camera is left
     * exactly as its author left it, and a scene with no mesh
     * bounds keeps the default view.
     */
    private static void autoFrameIfNoSavedCamera(EditorCamera camera, Scene scene) {
        if (scene.editorBlock() != null && scene.editorBlock().has("camera")) {
            return;
        }
        renderEngine.Mesh.Bounds union = null;
        for (Entity entity : scene.entities()) {
            renderEngine.Mesh.Bounds bounds = EditorPicker.worldBounds(entity, scene);
            if (bounds == null) {
                continue;
            }
            union = union == null ? bounds : unionOf(union, bounds);
        }
        if (union == null) {
            return;
        }
        Vec3 centre = union.center();
        Vec3 size = union.size();
        float radius = (float) Math.sqrt(size.x() * size.x() + size.y() * size.y()
                + size.z() * size.z()) / 2;
        camera.focus(centre, Math.max(0.5f, radius) * 1.4f);
    }

    /**
     * Clips a line segment to a rect (Liang-Barsky): the ground
     * grid and the gizmo are projected from world space, so
     * their ends can fall outside the viewport — unclipped they
     * would draw over the side panels. Returns the clipped
     * endpoints, or null when the segment misses the rect.
     */
    static float[] clipLineToViewport(float x1, float y1, float x2, float y2, UiRect rect) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float t0 = 0;
        float t1 = 1;
        float[] p = {-dx, dx, -dy, dy};
        float[] q = {x1 - rect.x(), rect.right() - x1, y1 - rect.y(), rect.bottom() - y1};
        for (int index = 0; index < 4; index++) {
            if (p[index] == 0) {
                if (q[index] < 0) {
                    return null;
                }
            } else {
                float t = q[index] / p[index];
                if (p[index] < 0) {
                    t0 = Math.max(t0, t);
                } else {
                    t1 = Math.min(t1, t);
                }
            }
        }
        if (t0 > t1) {
            return null;
        }
        return new float[]{x1 + t0 * dx, y1 + t0 * dy, x1 + t1 * dx, y1 + t1 * dy};
    }

    private static void focusSelection(EditorCamera camera, EditorSelection selection, Scene scene) {
        renderEngine.Mesh.Bounds union = null;
        for (Entity entity : selection.entities()) {
            renderEngine.Mesh.Bounds bounds = EditorPicker.worldBounds(entity, scene);
            if (bounds == null) {
                continue;
            }
            union = union == null ? bounds : unionOf(union, bounds);
        }
        if (union == null) {
            return;
        }
        Vec3 centre = union.center();
        Vec3 size = union.size();
        float radius = (float) Math.sqrt(size.x() * size.x() + size.y() * size.y()
                + size.z() * size.z()) / 2;
        camera.focus(centre, Math.max(0.5f, radius));
    }

    private static renderEngine.Mesh.Bounds unionOf(renderEngine.Mesh.Bounds a,
                                                    renderEngine.Mesh.Bounds b) {
        return new renderEngine.Mesh.Bounds(
                new Vec3(Math.min(a.min().x(), b.min().x()), Math.min(a.min().y(), b.min().y()),
                        Math.min(a.min().z(), b.min().z())),
                new Vec3(Math.max(a.max().x(), b.max().x()), Math.max(a.max().y(), b.max().y()),
                        Math.max(a.max().z(), b.max().z())));
    }

    /** The visibility eye: a command now, so hiding is undoable like every other edit. */
    private static void toggleVisibility(EditorState state, Entity entity) {
        MeshRenderer mesh = state.scene.getComponent(entity, MeshRenderer.class);
        if (mesh == null) {
            return;
        }
        try {
            state.undoStack.execute(new SetPropertyCommand(state.scene, entity, MeshRenderer.class,
                    mesh, new MeshRenderer(mesh.meshAssetId(), mesh.materialAssetId(),
                            !mesh.visible(), mesh.layer()),
                    (mesh.visible() ? "Hide " : "Show ") + state.scene.nameOf(entity)));
            state.dirty = true;
            state.status = "Toggled visibility of '" + state.scene.nameOf(entity) + "'";
        } catch (IllegalStateException | IllegalArgumentException e) {
            state.status = e.getMessage();
        }
    }

    private static String uniqueName(Scene scene, String base) {
        String name = base;
        int suffix = 2;
        while (true) {
            boolean taken = false;
            for (Entity entity : scene.entities()) {
                if (scene.nameOf(entity).equals(name)) {
                    taken = true;
                    break;
                }
            }
            if (!taken) {
                return name;
            }
            name = base + " (" + suffix++ + ")";
        }
    }

    /** Runs a command, marks the scene dirty, and reports a failure in the status bar. */
    private static void execute(EditorState state, EditorCommand command) {
        try {
            state.undoStack.execute(command);
            state.dirty = true;
            state.status = command.label();
        } catch (IllegalStateException | IllegalArgumentException e) {
            state.status = e.getMessage();
        }
    }

    private static void addPrimitive(EditorState state, EditorSelection selection,
                                     EditorCamera camera, String meshId, String baseName) {
        Scene scene = state.scene;
        Vec3 at = camera.target();
        CreateEntityCommand create = new CreateEntityCommand(scene, baseName, -1, List.of(
                new Transform(new Vec3(at.x(), 0, at.z()), Vec3.ZERO, Vec3.ONE),
                new MeshRenderer(meshId)));
        execute(state, create);
        if (create.createdEntity() != null) {
            selection.select(create.createdEntity());
        }
    }

    private static void addLight(EditorState state, EditorSelection selection, EditorCamera camera) {
        Scene scene = state.scene;
        Vec3 at = camera.target();
        CreateEntityCommand create = new CreateEntityCommand(scene, "Light", -1, List.of(
                new Transform(new Vec3(at.x(), at.y() + 2, at.z()), Vec3.ZERO, Vec3.ONE),
                new Light(Light.Type.POINT, new Vec3(1, 0.9f, 0.7f), 2.0f, 8.0f,
                        Light.DEFAULT_INNER_CONE_DEGREES, Light.DEFAULT_OUTER_CONE_DEGREES,
                        false, Light.DEFAULT_SHADOW_MAP_SIZE)));
        execute(state, create);
        if (create.createdEntity() != null) {
            selection.select(create.createdEntity());
        }
    }

    private static void addEmpty(EditorState state, EditorSelection selection, EditorCamera camera) {
        Scene scene = state.scene;
        Vec3 at = camera.target();
        CreateEntityCommand create = new CreateEntityCommand(scene, "Empty", -1, List.of(
                new Transform(new Vec3(at.x(), 0, at.z()), Vec3.ZERO, Vec3.ONE)));
        execute(state, create);
        if (create.createdEntity() != null) {
            selection.select(create.createdEntity());
        }
    }

    private static void save(EditorState state, EditorCamera camera) {
        ObjectMapper mapper = new ObjectMapper();
        state.scene.setEditorBlock(camera.toJson(mapper));
        try {
            new SceneSerializer().save(state.scene, state.scenePath);
            state.dirty = false;
            state.recoveryAvailable = false;
            state.status = "Saved " + state.scenePath.getFileName();
            LOGGER.info("Saved scene '{}' to {}", state.scene.name(), state.scenePath);
            try {
                AutosaveManager.discard(state.scenePath);
            } catch (IOException e) {
                LOGGER.warn("Could not discard the autosave for {}: {}", state.scenePath, e.getMessage());
            }
        } catch (IOException e) {
            state.status = "Save failed: " + e.getMessage();
            LOGGER.warn("Save failed: {}", e.getMessage());
        }
    }

    private static HotReloadService startHotReload(Config config, AssetDatabase database) {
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

    private static void wireHotReload(HotReloadService hotReload, PbrRenderer renderer) {
        hotReload.addListener(new HotReloadService.Listener() {
            @Override
            public void onAssetReloaded(String assetId, assets.AssetRecord record) {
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
                LOGGER.warn("Hot reload of '{}' failed ({}); keeping the previous version",
                        assetId, error);
            }

            private boolean isTextureId(String assetId) {
                String lower = assetId.toLowerCase(java.util.Locale.ROOT);
                return lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg");
            }
        });
    }

    private static void applyLogLevel(String levelName) {
        LoggerContext context = waitForLoggerContext();
        if (context == null) {
            LOGGER.warn("Logging backend was not ready; keeping the level from logback.xml");
            return;
        }
        context.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME).setLevel(Level.toLevel(levelName, Level.INFO));
    }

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

    /** The editor's mutable per-run state. Package-visible for the visual test. */
    static final class EditorState {
        Scene scene;
        Path scenePath;
        AssetDatabase database;
        String query = "";
        String status = "Ready";
        boolean dirty;
        String activeSplitter;
        Entity dragEntity;

        /** Every mutation goes through this stack (Chapter 04 §4.5): 100 deep. */
        final UndoStack undoStack = new UndoStack();
        /** Play mode (Chapter 04 §4.7): snapshot, playing, paused. */
        final PlayMode playMode = new PlayMode();
        /** The audio manager (Chapter 05): one dedicated thread, null-device fallback. */
        AudioManager audioManager;
        /** The audio system: drives AudioSource components and the listener during Play. */
        AudioSystem audioSystem;
        /** The input manager (Chapter 06): one per window, shared by the game and the editor. */
        input.InputManager inputManager;
        /** The player controller (Chapter 06): drives the game camera while playing. */
        input.PlayerController playerController;
        /** Footsteps (Chapter 05/06): the controller's step events play a footstep clip. */
        audio.FootstepPlayer footstepPlayer;
        /** The HUD prompt (Chapter 06): "Press E — Interact", remap-aware. */
        input.HudPrompt hudPrompt;
        /** The X-ray toggle (Chapter 15 §15.6c): hides roofs and camera-side walls. */
        boolean xrayCutaway;
        /** The cutaway system for the viewport (Chapter 15 §15.6): the renderer reads the opacities from it. */
        final scene.CutawaySystem cutawaySystem = new scene.CutawaySystem();
        /** True while the Controls panel is open over the viewport. */
        boolean showControls;
        /** The remapping session (Chapter 06 §6.6): the action being rebound, or null. */
        input.RemappingSession remappingSession;
        /** The calibration run in progress (Chapter 06 §6.5), or null. */
        input.CalibrationSession calibrationSession;
        /** The Controls panel's rect, so clicks inside it do not pick entities behind it. */
        UiRect controlsRect;
        /** True when an input setting changed and the user file still needs writing. */
        boolean inputSettingsDirty;
        /** When the input settings were last written (debounced, so a slider drag saves once). */
        long lastInputSettingsSaveMillis;
        /** True when Play was auto-paused by a focus loss (focus gain resumes it). */
        boolean pausedByFocusLoss;
        /** The config directory (config/default-bindings.json, input-profiles/, input-calibration.json). */
        Path configDir = Paths.get("config");
        /** The autosave manager (5 minutes by default, from the config). */
        AutosaveManager autosave = new AutosaveManager(new SceneSerializer(),
                Clock.systemDefaultZone(), AutosaveManager.DEFAULT_INTERVAL_MINUTES);
        /** Lazily created by the content browser. */
        ThumbnailCache thumbnails;
        /** The details field waiting for a browser pick, or null. */
        String pickField;
        /** Scrub starting values, by number-field id (one undo entry per drag). */
        final Map<String, Float> scrubBefore = new HashMap<>();
        /** Text-field values at focus start, by field id. */
        final Map<String, String> textEditBefore = new HashMap<>();
        /** Text-field in-progress text, by field id. */
        final Map<String, String> textEditText = new HashMap<>();
        /** Multi-select drag starting transforms, by field id. */
        final Map<String, Map<Entity, Transform>> multiBase = new HashMap<>();
        /** Component sections collapsed in the details panel, by type name. */
        final Set<String> collapsedSections = new HashSet<>(List.of("Camera", "IrradianceProbe",
                "Light", "MeshRenderer", "Parent", "SpriteRenderer", "TextRenderer"));
        /** The armed "Confirm remove?" component, "entityId:Type", or null. */
        String removeArmed;
        /** The Add Component dropdown's selection, or null. */
        String addComponentChoice;
        /** The gizmo mode (W / E / R). */
        Gizmo.Mode gizmoMode = Gizmo.Mode.TRANSLATE;
        /** The grid snap step in metres (Ctrl while dragging). */
        float snapStep = Gizmo.DEFAULT_SNAP_METRES;
        /** The gizmo drag in progress, or null. */
        Gizmo.Drag gizmoDrag;
        /** The gizmo part under the cursor, or NONE. */
        Gizmo.Axis hoveredAxis = Gizmo.Axis.NONE;
        /** The content browser's folder ("" is the whole library). */
        String browserFolder = "";
        /** The content browser's search text. */
        String browserQuery = "";
        /** The selected browser asset id, or null. */
        String browserSelected;
        /** The browser asset being dragged, or null. */
        String browserDragAsset;
        /** Where the browser drag started (a short press is a click, not a drag). */
        float browserDragStartX;
        float browserDragStartY;
        /** The last browser card clicked, for double-click-to-open. */
        String browserLastClickedAsset;
        /** When it was clicked. */
        long browserLastClickedMillis;
        /** The last thumbnail failure reported, so it is not spammed every frame. */
        String lastThumbnailError;
        /** The save prompt showing, if any. */
        SavePrompt savePrompt = SavePrompt.NONE;
        /** The scene to open once the save prompt is answered, or null. */
        Path pendingSceneOpen;
        /** True when the toolbar's "Restore autosave" was pressed. */
        boolean pendingRecovery;
        /** True when an autosave newer than the scene file exists. */
        boolean recoveryAvailable;
        /** True once the user has confirmed the close (Save / Don't Save). */
        boolean closing;

        EditorState(Scene scene, Path scenePath) {
            this.scene = scene;
            this.scenePath = scenePath;
        }
    }
}
