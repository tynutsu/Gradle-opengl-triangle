package editor;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.ObjectMapper;

import assets.AssetDatabase;
import assets.AssetRecord;
import assets.HotReloadService;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.LoggerContext;
import core.Config;
import core.render.DesktopGlBackend;
import core.render.RenderBackend;
import renderEngine.PbrRenderer;
import renderEngine.UiRenderer;
import scene.Camera;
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
import ui.minimal.UiContext;
import ui.minimal.UiDrawList;
import ui.minimal.UiInput;
import ui.minimal.UiRect;

/**
 * The editor application (Chapter 04): the same program, launched
 * with {@code --editor}, opens a window where a level can be built
 * visually - five regions, an orbit camera, picking, multi-select,
 * an outliner with search and reparent - and saved, with no
 * hand-written JSON and no restart.
 *
 * <p>The loop is Main's loop with the editor in the middle: read
 * input → update camera/selection/outliner → render the scene
 * through the editor camera → draw the UI over it → swap. The
 * scene renders through the same {@link PbrRenderer} as the game,
 * so what you see in the editor is what you play.
 *
 * <p>Phase 3a scope, kept honestly: the details panel and the
 * content browser are regions with read-only content here —
 * editing them is Issue 12. Play mode is Issue 13 (the toolbar
 * shows it disabled, not faked). Undo is Issue 12, so Delete
 * deletes immediately.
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
    /** Outliner row layout: "[M]" icon width, then the eye toggle width, then the name. */
    private static final float ROW_ICON_WIDTH = 28;
    private static final float ROW_EYE_WIDTH = 18;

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
        Config config = Config.loadDefault();
        applyLogLevel(config.logLevel());
        LOGGER.info("Starting editor");
        LOGGER.info("Java version: {}", System.getProperty("java.version"));

        Path scenePath = scenePathFrom(args);
        AssetDatabase database = new AssetDatabase(ASSETS_ROOT);
        HotReloadService hotReload = startHotReload(config, database);

        DesktopGlBackend backend = new DesktopGlBackend();
        RenderBackend.Context currentContext = backend.createContext(
                config.windowWidth(), config.windowHeight(), config.windowTitle() + " - Editor", true);
        context = currentContext;
        displayCreated = true;
        LOGGER.info("OpenGL version: {}", currentContext.versionString());

        long windowHandle = currentContext.windowHandle();
        if (windowHandle < 0) {
            throw new IllegalStateException("The editor needs a desktop window handle for input");
        }
        GlfwInputPoller inputPoller = new GlfwInputPoller(windowHandle);

        final Scene scene;
        try {
            scene = new SceneSerializer().load(scenePath);
        } catch (SceneLoadException e) {
            throw new IllegalStateException("Cannot load scene " + scenePath + ": " + e.getMessage(), e);
        }
        LOGGER.info("Loaded scene '{}' ({} entities) from {}", scene.name(), scene.entityCount(), scenePath);

        EditorCamera camera = new EditorCamera();
        camera.fromJson(scene.editorBlock());
        EditorLayout layout = new EditorLayout();
        EditorSelection selection = new EditorSelection();
        UiContext ui = new UiContext();

        PbrRenderer renderer = new PbrRenderer(backend, ASSETS_ROOT);
        wireHotReload(hotReload, renderer);
        renderer.preload(scene);
        UiRenderer uiRenderer = new UiRenderer(backend);

        SystemScheduler scheduler = new SystemScheduler();
        scheduler.add(new TransformSystem(), 0);

        EditorState state = new EditorState(scene, scenePath);
        state.database = database;
        long startedAtMillis = System.currentTimeMillis();
        long frames = 0;
        long lastFrameNanos = System.nanoTime();
        while (!currentContext.shouldClose()) {
            long nowNanos = System.nanoTime();
            float dtSeconds = Math.min(0.1f, (nowNanos - lastFrameNanos) / 1_000_000_000.0f);
            lastFrameNanos = nowNanos;
            InputSnapshot input = inputPoller.poll();
            int framebufferWidth = Math.max(1, currentContext.framebufferWidth());
            int framebufferHeight = Math.max(1, currentContext.framebufferHeight());
            EditorLayout.Regions regions = layout.regions(framebufferWidth, framebufferHeight);

            // Transforms first: picking and focus read the cached
            // world matrices, which the scheduler recomputes - input
            // handled before this would pick against last frame's
            // (or, on the first frame, identity) matrices.
            scheduler.update(scene, dtSeconds);
            handleInput(input, dtSeconds, state, camera, layout, selection, regions,
                    framebufferWidth, framebufferHeight);

            UiDrawList drawList = buildUi(ui, input, state, selection, camera, regions);
            float aspect = regions.viewport().width() / Math.max(1, regions.viewport().height());
            renderer.render(scene, currentContext, camera.resolvedCamera(aspect), aspect);
            uiRenderer.render(drawList, framebufferWidth, framebufferHeight);
            currentContext.swapBuffers();
            frames++;
        }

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

    /** One frame of editor input: splitters, camera keys, picking, outliner, shortcuts. */
    private static void handleInput(InputSnapshot input, float dtSeconds, EditorState state,
                                    EditorCamera camera, EditorLayout layout, EditorSelection selection,
                                    EditorLayout.Regions regions, int windowWidth, int windowHeight) {
        Scene scene = state.scene;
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
        if (input.keysPressed().contains("DELETE") && !selection.isEmpty()) {
            deleteSelection(selection, scene);
            state.dirty = true;
            state.status = "Deleted selection (undo arrives in Issue 12)";
        }
        if (input.keysPressed().contains("S") && input.ctrlDown()) {
            save(state, camera);
        }

        handleOutlinerInput(input, state, selection, regions);
        handleViewportClick(input, state, camera, selection, regions);
    }

    /** Outliner clicks: eye toggles, row select, drag-to-reparent. */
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
                    toggleVisibility(scene, row.entity());
                    state.dirty = true;
                    state.status = "Toggled visibility of '" + row.name() + "'";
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
                    OutlinerModel.ReparentResult result =
                            OutlinerModel.reparent(state.scene, state.dragEntity, target.entity());
                    if (result.ok()) {
                        state.dirty = true;
                    }
                    state.status = result.message();
                }
            } else if (!regions.outliner().contains(input.mouseX(), input.mouseY())
                    && !regions.viewport().contains(input.mouseX(), input.mouseY())) {
                // Released outside any row: reparent to the root.
                OutlinerModel.ReparentResult result =
                        OutlinerModel.reparent(state.scene, state.dragEntity, null);
                if (result.ok()) {
                    state.dirty = true;
                }
                state.status = result.message();
            }
            state.dragEntity = null;
        }
    }

    /** Viewport clicks: pick an entity, or deselect on empty space. */
    private static void handleViewportClick(InputSnapshot input, EditorState state,
                                            EditorCamera camera, EditorSelection selection,
                                            EditorLayout.Regions regions) {
        if (!input.leftClicked() || state.activeSplitter != null || state.dragEntity != null) {
            return;
        }
        if (!regions.viewport().contains(input.mouseX(), input.mouseY())) {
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

    /**
     * Builds one UI frame: toolbar, outliner, details, browser, viewport overlay.
     * Package-visible for the visual test, which renders one editor frame directly.
     */
    static UiDrawList buildUi(UiContext ui, InputSnapshot input, EditorState state,
                                      EditorSelection selection, EditorCamera camera,
                                      EditorLayout.Regions regions) {
        ui.beginFrame(new UiInput(input.mouseX(), input.mouseY(), input.leftDown(),
                input.leftClicked(), input.leftReleased(), input.middleDown(), input.rightDown(),
                input.scrollY(), input.keysDown(), input.keysPressed(), input.typedText(),
                input.shiftDown(), input.ctrlDown()));
        buildToolbar(ui, input, state, selection, camera, regions.toolbar());
        buildOutliner(ui, state, selection, regions.outliner());
        buildDetails(ui, state, selection, regions.details());
        buildBrowser(ui, state, regions.browser());
        buildViewportOverlay(ui, state, camera, regions.viewport());
        ui.fill(regions.verticalSplitter(), UiContext.SPLITTER_BG);
        ui.fill(regions.outlinerDetailsSplitter(), UiContext.SPLITTER_BG);
        ui.fill(regions.browserSplitter(), UiContext.SPLITTER_BG);
        return ui.endFrame();
    }

    private static void buildToolbar(UiContext ui, InputSnapshot input, EditorState state,
                                     EditorSelection selection, EditorCamera camera, UiRect toolbar) {
        UiRect content = ui.panel("toolbar", "Editor - " + state.scene.name()
                + (state.dirty ? " *" : ""), toolbar);
        float x = content.x();
        float buttonWidth = 64;
        if (ui.button("save", "Save", new UiRect(x, content.y(), buttonWidth, UiContext.ROW_HEIGHT))) {
            save(state, camera);
        }
        x += buttonWidth + 6;
        if (ui.button("add-cube", "+ Cube", new UiRect(x, content.y(), buttonWidth, UiContext.ROW_HEIGHT))) {
            addPrimitive(state, selection, camera, "primitive:cube", "Cube");
        }
        x += buttonWidth + 6;
        if (ui.button("add-sphere", "+ Sphere", new UiRect(x, content.y(), 76, UiContext.ROW_HEIGHT))) {
            addPrimitive(state, selection, camera, "primitive:sphere", "Sphere");
        }
        x += 76 + 6;
        if (ui.button("add-light", "+ Light", new UiRect(x, content.y(), buttonWidth, UiContext.ROW_HEIGHT))) {
            addLight(state, selection, camera);
        }
        x += buttonWidth + 6;
        if (ui.button("add-empty", "+ Empty", new UiRect(x, content.y(), 68, UiContext.ROW_HEIGHT))) {
            addEmpty(state, selection, camera);
        }
        x += 68 + 6;
        if (ui.button("ortho", camera.orthographic() ? "Ortho" : "Persp",
                new UiRect(x, content.y(), 64, UiContext.ROW_HEIGHT))) {
            camera.setOrthographic(!camera.orthographic());
            state.status = camera.orthographic() ? "Orthographic view" : "Perspective view";
        }
        x += 64 + 6;
        float speed = ui.slider("camera-speed", "Speed", camera.speed(),
                EditorCamera.MIN_SPEED, EditorCamera.MAX_SPEED,
                new UiRect(x, content.y(), 180, UiContext.ROW_HEIGHT));
        camera.setSpeed(speed);
        x += 180 + 6;
        ui.label("Play - Issue 13", x, content.y() + 4, UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
        // Status right-aligned at the toolbar's right edge — the
        // old fixed x (right - 320) overlapped the Play label.
        // 8px per character is the 14px font's rough advance.
        float statusX = toolbar.right() - 8 - state.status.length() * 8;
        ui.label(state.status, Math.max(statusX, x + 130), content.y() + 4,
                UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
        ui.endPanel();
    }

    private static void buildOutliner(UiContext ui, EditorState state,
                                      EditorSelection selection, UiRect outliner) {
        UiRect content = ui.panel("outliner", "Outliner", outliner);
        state.query = ui.textField("outliner-search", state.query,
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
        String icon = switch (row.type()) {
            case MESH -> "[M]";
            case LIGHT -> "[L]";
            case CAMERA -> "[C]";
            case EMPTY -> "[ ]";
        };
        // Icon, eye and name at fixed offsets, so the eye toggle's
        // hit area in handleOutlinerInput lands on the drawn eye.
        ui.label(icon, x, rowRect.y() + 3);
        if (row.type() == OutlinerModel.EntityType.MESH) {
            ui.label(row.visible() ? "o" : "x", x + ROW_ICON_WIDTH, rowRect.y() + 3,
                    UiContext.TEXT_SIZE, row.visible() ? UiContext.TEXT : UiContext.TEXT_DIM);
        }
        String warning = row.warning() ? " !" : "";
        String dragMark = row.entity().equals(dragEntity) ? " ~" : "";
        ui.label(row.name() + warning + dragMark, x + ROW_ICON_WIDTH + ROW_EYE_WIDTH,
                rowRect.y() + 3);
    }

    private static void buildDetails(UiContext ui, EditorState state,
                                     EditorSelection selection, UiRect details) {
        UiRect content = ui.panel("details", "Details", details);
        if (selection.isEmpty()) {
            ui.label("Nothing selected", content.x(), content.y());
        } else if (selection.size() > 1) {
            ui.label(selection.size() + " entities selected", content.x(), content.y());
            ui.label("Common-field editing arrives in Issue 12",
                    content.x(), content.y() + 24, UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
        } else {
            Entity entity = selection.single();
            Scene scene = state.scene;
            ui.label(scene.nameOf(entity), content.x(), content.y());
            float y = content.y() + 24;
            for (String component : componentNames(scene, entity)) {
                ui.label(component, content.x() + 8, y);
                y += 20;
            }
            ui.label("Details editing arrives in Issue 12",
                    content.x(), y + 8, UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
        }
        ui.endPanel();
    }

    private static void buildBrowser(UiContext ui, EditorState state, UiRect browser) {
        UiRect content = ui.panel("browser", "Content Browser", browser);
        ui.label("Asset grid and drag-to-viewport arrive in Issue 12",
                content.x(), content.y(), UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
        float y = content.y() + 24;
        List<AssetRecord> assets = state.database == null
                ? List.of() : state.database.all();
        for (int index = 0; index < Math.min(assets.size(), MAX_BROWSER_ASSETS); index++) {
            AssetRecord asset = assets.get(index);
            ui.label(asset.type() + "  " + asset.id(), content.x(), y);
            y += 20;
        }
        ui.endPanel();
    }

    private static void buildViewportOverlay(UiContext ui, EditorState state,
                                             EditorCamera camera, UiRect viewport) {
        // A dark chip behind the two lines: grey text on the
        // light sky was barely readable in the first golden.
        ui.fill(new UiRect(viewport.x() + 4, viewport.y() + 4, 230, 46),
                UiContext.PANEL_TITLE_BG);
        ui.label(state.scene.name() + " - " + state.scene.entityCount() + " entities",
                viewport.x() + 8, viewport.y() + 6, UiContext.TEXT_SIZE, UiContext.TEXT);
        String mode = camera.orthographic() ? "Orthographic" : "Perspective";
        ui.label(mode + "  speed " + String.format("%.1f", camera.speed()) + "x",
                viewport.x() + 8, viewport.y() + 26, UiContext.TEXT_SIZE, UiContext.TEXT);
    }

    private static List<String> componentNames(Scene scene, Entity entity) {
        List<String> names = new ArrayList<>();
        if (scene.hasComponent(entity, Transform.class)) {
            names.add("Transform");
        }
        if (scene.hasComponent(entity, MeshRenderer.class)) {
            names.add("MeshRenderer");
        }
        if (scene.hasComponent(entity, Camera.class)) {
            names.add("Camera");
        }
        if (scene.hasComponent(entity, Light.class)) {
            names.add("Light");
        }
        if (scene.hasComponent(entity, Parent.class)) {
            names.add("Parent");
        }
        return names;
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

    private static void deleteSelection(EditorSelection selection, Scene scene) {
        List<Entity> toDelete = new ArrayList<>();
        for (Entity entity : selection.entities()) {
            if (scene.getEntity(entity.id) != null) {
                toDelete.add(entity);
            }
        }
        selection.clear();
        for (Entity entity : toDelete) {
            scene.destroyEntity(entity);
        }
    }

    private static void toggleVisibility(Scene scene, Entity entity) {
        MeshRenderer mesh = scene.getComponent(entity, MeshRenderer.class);
        if (mesh == null) {
            return;
        }
        scene.addComponent(entity, new MeshRenderer(mesh.meshAssetId(),
                mesh.materialAssetId(), !mesh.visible(), mesh.layer()));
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

    private static void addPrimitive(EditorState state, EditorSelection selection,
                                     EditorCamera camera, String meshId, String baseName) {
        Scene scene = state.scene;
        Entity entity = scene.createEntity(uniqueName(scene, baseName));
        Vec3 at = camera.target();
        scene.addComponent(entity, new Transform(new Vec3(at.x(), 0, at.z()),
                Vec3.ZERO, Vec3.ONE));
        scene.addComponent(entity, new MeshRenderer(meshId));
        selection.select(entity);
        state.dirty = true;
        state.status = "Added '" + scene.nameOf(entity) + "'";
    }

    private static void addLight(EditorState state, EditorSelection selection, EditorCamera camera) {
        Scene scene = state.scene;
        Entity entity = scene.createEntity(uniqueName(scene, "Light"));
        Vec3 at = camera.target();
        scene.addComponent(entity, new Transform(new Vec3(at.x(), at.y() + 2, at.z()),
                Vec3.ZERO, Vec3.ONE));
        scene.addComponent(entity, new Light(Light.Type.POINT, new Vec3(1, 0.9f, 0.7f),
                2.0f, 8.0f, Light.DEFAULT_INNER_CONE_DEGREES, Light.DEFAULT_OUTER_CONE_DEGREES,
                false, Light.DEFAULT_SHADOW_MAP_SIZE));
        selection.select(entity);
        state.dirty = true;
        state.status = "Added '" + scene.nameOf(entity) + "'";
    }

    private static void addEmpty(EditorState state, EditorSelection selection, EditorCamera camera) {
        Scene scene = state.scene;
        Entity entity = scene.createEntity(uniqueName(scene, "Empty"));
        Vec3 at = camera.target();
        scene.addComponent(entity, new Transform(new Vec3(at.x(), 0, at.z()),
                Vec3.ZERO, Vec3.ONE));
        selection.select(entity);
        state.dirty = true;
        state.status = "Added '" + scene.nameOf(entity) + "'";
    }

    private static void save(EditorState state, EditorCamera camera) {
        ObjectMapper mapper = new ObjectMapper();
        state.scene.setEditorBlock(camera.toJson(mapper));
        try {
            new SceneSerializer().save(state.scene, state.scenePath);
            state.dirty = false;
            state.status = "Saved " + state.scenePath.getFileName();
            LOGGER.info("Saved scene '{}' to {}", state.scene.name(), state.scenePath);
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
        final Scene scene;
        final Path scenePath;
        AssetDatabase database;
        String query = "";
        String status = "Ready";
        boolean dirty;
        String activeSplitter;
        Entity dragEntity;

        EditorState(Scene scene, Path scenePath) {
            this.scene = scene;
            this.scenePath = scenePath;
        }
    }
}
