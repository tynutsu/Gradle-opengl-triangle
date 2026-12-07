package editor;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import assets.AssetDatabase;
import assets.AssetRecord;
import assets.AssetType;
import scene.Entity;
import scene.MeshRenderer;
import scene.SpriteRenderer;
import scene.Transform;
import scene.Vec3;
import ui.minimal.UiContext;
import ui.minimal.UiRect;

/**
 * The content browser (Chapter 04 §4.4): a grid of asset cards
 * (thumbnail tile, name, type), a folder column on the left and a
 * breadcrumb at the top, search over file names and types, drag
 * to the viewport to place, double-click a scene to open it,
 * Reimport for the selected asset (Chapter 13 — enabled now
 * that Phase 11 shipped the asset database).
 *
 * <p>Thumbnails are 128×128 PNGs in {@code assets/.thumbnails/},
 * generated on first sight and regenerated when the source
 * changes. The asset watcher ignores that directory, so writing
 * a thumbnail never triggers a re-import — the loop the plan
 * warns about cannot happen. The card draws the real PNG
 * (UiRenderer blits it); the type colour is only the fallback
 * for an asset whose thumbnail could not be made.
 *
 * <p>Pick mode: when the details panel is waiting for an asset
 * (its Pick button was pressed), clicking a card applies that
 * asset to the waiting field instead of selecting it — and only
 * an asset of the right kind is accepted (a texture cannot
 * become a mesh).
 */
public final class ContentBrowserView {

    /** The folder column's width. */
    static final float FOLDER_WIDTH = 120;
    /** A card's size: 180 wide, so a name like "three-triangles.scene.json" fits. */
    static final float CARD_WIDTH = 180;
    static final float CARD_HEIGHT = 56;
    /** The gap between cards. */
    static final float CARD_GAP = 8;
    /** How many cards fit on one row, at least. */
    static final int MAX_CARDS = 12;
    /** A double-click is a second click within this long. */
    static final long DOUBLE_CLICK_MILLIS = 400;

    private ContentBrowserView() {
    }

    /** Draws the browser panel and handles its clicks, drags and pick-mode. */
    public static void build(UiContext ui, InputSnapshot input, EditorApp.EditorState state,
                             UiRect browser) {
        UiRect content = ui.panel("browser", "Content Browser"
                + (state.pickField != null ? " - picking an asset (Esc to cancel)" : ""), browser);
        float y = content.y();
        y = buildTopRow(ui, state, content, y);
        float foldersX = content.x();
        float gridX = content.x() + FOLDER_WIDTH + 8;
        float gridWidth = content.x() + content.width() - gridX;
        float gridY = y + 6;
        float gridHeight = Math.max(0, content.y() + content.height() - gridY);
        buildFolders(ui, state, new UiRect(foldersX, gridY, FOLDER_WIDTH, gridHeight));
        buildGrid(ui, input, state, new UiRect(gridX, gridY, gridWidth, gridHeight));
        drawDragGhost(ui, input, state);
        ui.endPanel();
    }

    /** Breadcrumb on the left, Reimport, then search on the right, on one row. */
    private static float buildTopRow(UiContext ui, EditorApp.EditorState state,
                                     UiRect content, float y) {
        float x = content.x();
        List<String> crumbs = ContentBrowserModel.breadcrumb(state.browserFolder);
        for (int index = 0; index < crumbs.size(); index++) {
            String crumb = crumbs.get(index);
            String label = crumb.isEmpty() ? "assets" : ContentBrowserModel.fileNameOf(crumb);
            String id = "browser-crumb:" + index;
            float width = ui.textWidth(label, UiContext.TEXT_SIZE) + 2 * UiContext.PADDING;
            if (ui.button(id, label, new UiRect(x, y, width, UiContext.ROW_HEIGHT))) {
                state.browserFolder = crumb;
                state.browserSelected = null;
            }
            x += width + 4;
            if (index < crumbs.size() - 1) {
                ui.label("/", x, y + 4, UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
                x += 12;
            }
        }
        // Reimport lives here, not under the folders: at the
        // default browser height the folder column has no room
        // below its entries for it. Disabled with nothing
        // selected (2026-12-07 editor UI review, finding 13):
        // it used to look enabled and do nothing.
        float reimportWidth = ui.textWidth("Reimport", UiContext.TEXT_SIZE)
                + 2 * UiContext.PADDING;
        if (ui.button("browser-reimport", "Reimport",
                new UiRect(x, y, reimportWidth, UiContext.ROW_HEIGHT),
                state.browserSelected != null)) {
            reimport(state);
        }
        x += reimportWidth + 8;
        float searchWidth = 200;
        float searchX = content.x() + content.width() - searchWidth;
        if (searchX > x + 8) {
            state.browserQuery = ui.textField("browser-search", state.browserQuery,
                    "Search assets...",
                    new UiRect(searchX, y, searchWidth, UiContext.ROW_HEIGHT));
        }
        return y + UiContext.ROW_HEIGHT;
    }

    /** The folder column: a caption, ".." to go up, then the subfolders of the current folder. */
    private static void buildFolders(UiContext ui, EditorApp.EditorState state, UiRect rect) {
        float y = rect.y();
        ui.label("Folders", rect.x(), y, UiContext.CAPTION_TEXT_SIZE, UiContext.TEXT_DIM);
        y += UiContext.CAPTION_TEXT_SIZE + 6;
        AssetDatabase database = state.database;
        if (database == null) {
            ui.label("No asset database", rect.x(), y, UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
            return;
        }
        if (!state.browserFolder.isEmpty()) {
            if (ui.button("browser-up", "..",
                    new UiRect(rect.x(), y, rect.width(), UiContext.ROW_HEIGHT))) {
                state.browserFolder = ContentBrowserModel.folderOf(state.browserFolder);
                state.browserSelected = null;
            }
            y += UiContext.ROW_HEIGHT;
        }
        for (String subfolder : ContentBrowserModel.subfolders(database, state.browserFolder)) {
            String path = state.browserFolder.isEmpty()
                    ? subfolder : state.browserFolder + "/" + subfolder;
            if (ui.button("browser-folder:" + path, subfolder,
                    new UiRect(rect.x(), y, rect.width(), UiContext.ROW_HEIGHT))) {
                state.browserFolder = path;
                state.browserSelected = null;
            }
            y += UiContext.ROW_HEIGHT;
        }
    }

    /** The asset grid: cards in rows, with a "…and N more" line when they do not all fit. */
    private static void buildGrid(UiContext ui, InputSnapshot input, EditorApp.EditorState state,
                                  UiRect grid) {
        AssetDatabase database = state.database;
        if (database == null) {
            return;
        }
        List<AssetRecord> visible = ContentBrowserModel.visible(database,
                state.browserFolder, state.browserQuery);
        if (visible.isEmpty()) {
            // An empty grid says why (2026-12-07 editor UI
            // review, finding 9): an empty folder, or a search
            // that matched nothing.
            String hint = state.browserQuery == null || state.browserQuery.isEmpty()
                    ? "No assets in this folder"
                    : "No assets match '" + state.browserQuery + "'";
            ui.label(hint, grid.x(), grid.y(), UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
            return;
        }
        int columns = Math.max(1, (int) ((grid.width() + CARD_GAP) / (CARD_WIDTH + CARD_GAP)));
        int rows = Math.max(1, (int) ((grid.height() + CARD_GAP) / (CARD_HEIGHT + CARD_GAP)));
        int shown = Math.min(visible.size(), Math.min(columns * rows, MAX_CARDS));
        for (int index = 0; index < shown; index++) {
            AssetRecord record = visible.get(index);
            int column = index % columns;
            int row = index / columns;
            UiRect card = new UiRect(grid.x() + column * (CARD_WIDTH + CARD_GAP),
                    grid.y() + row * (CARD_HEIGHT + CARD_GAP), CARD_WIDTH, CARD_HEIGHT);
            drawCard(ui, input, state, record, card);
        }
        if (visible.size() > shown) {
            // Only when the line fits entirely in the grid: at
            // the default browser height the grid is one row tall
            // and the line would be half-clipped by the panel
            // (2026-12-07 editor UI review — the golden showed
            // its top half only). A cut line is worse than none.
            float moreY = grid.y() + rows * (CARD_HEIGHT + CARD_GAP);
            if (moreY + UiContext.TEXT_SIZE <= grid.y() + grid.height()) {
                ui.label("...and " + (visible.size() - shown) + " more", grid.x(), moreY,
                        UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
            }
        }
    }

    private static void drawCard(UiContext ui, InputSnapshot input, EditorApp.EditorState state,
                                 AssetRecord record, UiRect card) {
        ensureThumbnail(state, record);
        boolean selected = record.id().equals(state.browserSelected);
        boolean dragging = record.id().equals(state.browserDragAsset);
        // The card itself: a background and a border, so it
        // reads as a card instead of a flat coloured square
        // (2026-12-07 editor UI review, finding 8). Selected
        // and dragging states draw on top of it.
        ui.fill(card, UiContext.PANEL_TITLE_BG);
        ui.fill(new UiRect(card.x(), card.y(), card.width(), 1), UiContext.TEXT_FIELD_BORDER);
        ui.fill(new UiRect(card.x(), card.y() + card.height() - 1, card.width(), 1),
                UiContext.TEXT_FIELD_BORDER);
        ui.fill(new UiRect(card.x(), card.y(), 1, card.height()), UiContext.TEXT_FIELD_BORDER);
        ui.fill(new UiRect(card.x() + card.width() - 1, card.y(), 1, card.height()),
                UiContext.TEXT_FIELD_BORDER);
        if (selected) {
            ui.fill(new UiRect(card.x() - 2, card.y() - 2, card.width() + 4, card.height() + 4),
                    UiContext.BUTTON_ACTIVE_BG);
            ui.fill(card, UiContext.PANEL_TITLE_BG);
        } else if (dragging) {
            ui.fill(new UiRect(card.x() - 2, card.y() - 2, card.width() + 4, card.height() + 4),
                    UiContext.BUTTON_HOVER_BG);
            ui.fill(card, UiContext.PANEL_TITLE_BG);
        }
        // The real 128x128 thumbnail, blitted into the tile;
        // the type colour is only the fallback for an asset
        // whose thumbnail could not be made.
        Path thumbnail = state.thumbnails == null
                ? null : state.thumbnails.thumbnailPathFor(record.id());
        if (thumbnail != null && java.nio.file.Files.isRegularFile(thumbnail)) {
            ui.image(thumbnail.toString(), card.x() + 2, card.y() + 2, 36, 36);
        } else {
            ui.fill(new UiRect(card.x() + 2, card.y() + 2, 36, 36),
                    ThumbnailCache.placeholderColour(record.assetType()));
        }
        String fullName = ContentBrowserModel.fileNameOf(record.id());
        // Ellipsized with the extension kept ("triangle.sc...
        // .json"), never the old "triangle.scene.js…" with its
        // missing-glyph ellipsis — and the full name on hover.
        String name = ui.ellipsize(fullName, 12, card.width() - 42 - 4);
        ui.label(name, card.x() + 42, card.y() + 2, 12, UiContext.TEXT);
        ui.tooltip(fullName, card);
        if (!record.valid()) {
            ui.label("Invalid", card.x() + 42, card.y() + 22, 11, 0xFFFF6B6B);
        } else {
            String type = record.type().toLowerCase(Locale.ROOT);
            int uses = ContentBrowserModel.usageCount(state.scene, record.id());
            ui.label(type + (uses > 0 ? " · " + uses + " use" + (uses == 1 ? "" : "s") : ""),
                    card.x() + 42, card.y() + 22, 11, UiContext.TEXT_DIM);
        }
        if (input.leftClicked() && card.contains(input.mouseX(), input.mouseY())) {
            onCardClicked(ui, input, state, record);
        }
    }

    private static void onCardClicked(UiContext ui, InputSnapshot input,
                                      EditorApp.EditorState state, AssetRecord record) {
        if (state.pickField != null) {
            applyPick(state, record);
            return;
        }
        long now = System.currentTimeMillis();
        boolean doubleClick = record.id().equals(state.browserLastClickedAsset)
                && now - state.browserLastClickedMillis <= DOUBLE_CLICK_MILLIS;
        state.browserLastClickedAsset = record.id();
        state.browserLastClickedMillis = now;
        state.browserSelected = record.id();
        state.browserDragAsset = record.id();
        state.status = record.id();
        if (doubleClick && record.assetType() == AssetType.SCENE) {
            state.browserDragAsset = null;
            EditorApp.requestOpenScene(state, assetsRoot(state).resolve(record.id()));
        }
    }

    /** The dragged card's name follows the cursor. */
    private static void drawDragGhost(UiContext ui, InputSnapshot input, EditorApp.EditorState state) {
        if (state.browserDragAsset == null || !input.leftDown()) {
            return;
        }
        ui.label(state.browserDragAsset, input.mouseX() + 12, input.mouseY() + 12,
                UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
    }

    /** Re-reads the selected asset through its importer and refreshes its thumbnail. */
    private static void reimport(EditorApp.EditorState state) {
        AssetDatabase database = state.database;
        String selected = state.browserSelected;
        if (database == null || selected == null) {
            return;
        }
        try {
            Path file = assetsRoot(state).resolve(selected);
            if (database.updateFile(file).isEmpty()) {
                state.status = "Nothing to reimport for '" + selected + "'";
                return;
            }
            database.save();
            if (state.thumbnails != null) {
                state.thumbnails.regenerate(selected);
            }
            state.status = "Reimported '" + selected + "'";
        } catch (IOException e) {
            state.status = "Reimport failed: " + e.getMessage();
        }
    }

    /** Generates the thumbnail for a visible card, once per sighting — failures are quiet. */
    private static void ensureThumbnail(EditorApp.EditorState state, AssetRecord record) {
        if (state.thumbnails == null) {
            state.thumbnails = new ThumbnailCache(EditorApp.ASSETS_ROOT);
        }
        try {
            state.thumbnails.ensure(record.id());
        } catch (IOException e) {
            String message = "Thumbnail failed for '" + record.id() + "': " + e.getMessage();
            if (!message.equals(state.lastThumbnailError)) {
                state.lastThumbnailError = message;
                state.status = message;
            }
        }
    }

    /**
     * Applies a picked asset to the details field that is waiting
     * for it. Only an asset of the right kind is accepted — a
     * texture cannot become a mesh, a mesh cannot become a
     * material — and a refusal says so in the status bar.
     * Package-visible for tests.
     */
    static void applyPick(EditorApp.EditorState state, AssetRecord record) {
        String pickField = state.pickField;
        state.pickField = null;
        if (pickField == null) {
            return;
        }
        String[] parts = pickField.split(":");
        if (parts.length != 3) {
            state.status = "Pick target is not a field: '" + pickField + "'";
            return;
        }
        long entityId;
        try {
            entityId = Long.parseLong(parts[1]);
        } catch (NumberFormatException e) {
            state.status = "Pick target is not a field: '" + pickField + "'";
            return;
        }
        Entity entity = state.scene.getEntity(entityId);
        if (entity == null) {
            state.status = "The picked-for entity is gone";
            return;
        }
        String[] sectionField = parts[2].split("\\.");
        if (sectionField.length != 2) {
            state.status = "Pick target is not a field: '" + pickField + "'";
            return;
        }
        String section = sectionField[0];
        String which = sectionField[1];
        AssetType wanted = switch (section + "." + which) {
            case "mesh.mesh" -> AssetType.MESH;
            case "mesh.material" -> AssetType.MATERIAL;
            case "sprite.texture" -> AssetType.TEXTURE;
            default -> null;
        };
        if (wanted == null) {
            state.status = "Nothing to pick into '" + pickField + "'";
            return;
        }
        if (record.assetType() != wanted) {
            state.status = "That asset is a " + record.type().toLowerCase(Locale.ROOT)
                    + ", not a " + wanted.name().toLowerCase(Locale.ROOT);
            return;
        }
        switch (section + "." + which) {
            case "mesh.mesh" -> {
                MeshRenderer mesh = state.scene.getComponent(entity, MeshRenderer.class);
                if (mesh == null) {
                    state.status = "The entity has no mesh renderer any more";
                    return;
                }
                execute(state, new SetPropertyCommand(state.scene, entity, MeshRenderer.class, mesh,
                        new MeshRenderer(record.id(), mesh.materialAssetId(), mesh.visible(),
                                mesh.layer()),
                        "Set mesh of " + state.scene.nameOf(entity)));
            }
            case "mesh.material" -> {
                MeshRenderer mesh = state.scene.getComponent(entity, MeshRenderer.class);
                if (mesh == null) {
                    state.status = "The entity has no mesh renderer any more";
                    return;
                }
                execute(state, new SetPropertyCommand(state.scene, entity, MeshRenderer.class, mesh,
                        new MeshRenderer(mesh.meshAssetId(), record.id(), mesh.visible(),
                                mesh.layer()),
                        "Set material of " + state.scene.nameOf(entity)));
            }
            case "sprite.texture" -> {
                SpriteRenderer sprite = state.scene.getComponent(entity, SpriteRenderer.class);
                if (sprite == null) {
                    state.status = "The entity has no sprite renderer any more";
                    return;
                }
                execute(state, new SetPropertyCommand(state.scene, entity, SpriteRenderer.class,
                        sprite, new SpriteRenderer(record.id(), sprite.pixelsPerUnit(),
                                sprite.billboard(), sprite.visible(), sprite.layer()),
                        "Set sprite texture of " + state.scene.nameOf(entity)));
            }
            default -> state.status = "Nothing to pick into '" + pickField + "'";
        }
    }

    /**
     * The drop point for a dragged asset: the cursor's ray on the
     * ground plane (y = 0), or the camera target when the ray
     * never meets the plane. Package-visible for tests.
     */
    static Vec3 dropPoint(EditorPicker.Ray ray, EditorCamera camera) {
        Float t = Gizmo.rayPlane(ray, Vec3.ZERO, new Vec3(0, 1, 0));
        if (t == null) {
            return camera.target();
        }
        return Gizmo.rayPoint(ray, t);
    }

    /**
     * Places a dragged asset in the scene at the drop point: a
     * mesh or a texture creates an entity there (one undo step);
     * a material applies to the selected mesh renderer; anything
     * else is refused with a message, never a crash.
     * Package-visible for tests.
     */
    static void placeAsset(EditorApp.EditorState state, EditorSelection selection,
                           EditorCamera camera, AssetRecord record, Vec3 at) {
        switch (record.assetType()) {
            case MESH -> {
                String base = ContentBrowserModel.fileNameOf(record.id());
                int dot = base.lastIndexOf('.');
                String name = dot > 0 ? base.substring(0, dot) : base;
                CreateEntityCommand create = new CreateEntityCommand(state.scene, name, -1,
                        List.of(new Transform(at, Vec3.ZERO, Vec3.ONE),
                                new MeshRenderer(record.id())));
                execute(state, create);
                if (create.createdEntity() != null) {
                    selection.select(create.createdEntity());
                }
            }
            case TEXTURE -> {
                String base = ContentBrowserModel.fileNameOf(record.id());
                int dot = base.lastIndexOf('.');
                String name = dot > 0 ? base.substring(0, dot) : base;
                CreateEntityCommand create = new CreateEntityCommand(state.scene, name, -1,
                        List.of(new Transform(at, Vec3.ZERO, Vec3.ONE),
                                new SpriteRenderer(record.id(), 100.0f, false, true, 0)));
                execute(state, create);
                if (create.createdEntity() != null) {
                    selection.select(create.createdEntity());
                }
            }
            case MATERIAL -> {
                if (selection.size() != 1) {
                    state.status = "Select one entity with a mesh to apply a material";
                    return;
                }
                Entity entity = selection.single();
                MeshRenderer mesh = state.scene.getComponent(entity, MeshRenderer.class);
                if (mesh == null) {
                    state.status = "'" + state.scene.nameOf(entity) + "' has no mesh renderer";
                    return;
                }
                execute(state, new SetPropertyCommand(state.scene, entity, MeshRenderer.class, mesh,
                        new MeshRenderer(mesh.meshAssetId(), record.id(), mesh.visible(),
                                mesh.layer()),
                        "Set material of " + state.scene.nameOf(entity)));
            }
            case SCENE -> EditorApp.requestOpenScene(state,
                    assetsRoot(state).resolve(record.id()));
            default -> state.status = "Cannot place a " + record.type().toLowerCase(Locale.ROOT)
                    + " in the viewport";
        }
    }

    /** The assets root for file operations: the database's, or the editor's when there is none. */
    private static Path assetsRoot(EditorApp.EditorState state) {
        return state.database == null ? EditorApp.ASSETS_ROOT : state.database.assetsRoot();
    }

    /** Runs a command, marks the scene dirty, and reports a failure in the status bar. */
    private static void execute(EditorApp.EditorState state, EditorCommand command) {
        try {
            state.undoStack.execute(command);
            state.dirty = true;
            state.status = command.label();
        } catch (IllegalStateException | IllegalArgumentException e) {
            state.status = e.getMessage();
        }
    }
}
