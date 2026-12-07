package editor;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import scene.Scene;
import scene.SceneSerializer;
import ui.minimal.UiContext;
import ui.minimal.UiDrawList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the toolbar's geometry — no GL, no window. The
 * 2026-12-07 editor UI review found the toolbar buttons spilling
 * 8 px below the toolbar and colliding with the overlay chip
 * (finding 1), and the active gizmo mode marked with "[ ]"
 * brackets that changed the label width and shifted the buttons
 * after it (finding 5). These tests fail if either comes back.
 */
@Tag("unit")
public class EditorToolbarLayoutTest {

    private static final int WIDTH = 1024;
    private static final int HEIGHT = 576;

    private UiDrawList buildFrame(boolean playing) throws Exception {
        Scene scene = new SceneSerializer().load(
                Paths.get("assets/scenes/triangle.scene.json"));
        EditorCamera camera = new EditorCamera();
        EditorLayout layout = new EditorLayout();
        EditorSelection selection = new EditorSelection();
        selection.select(scene.getEntity(1));
        EditorApp.EditorState state = new EditorApp.EditorState(scene,
                Paths.get("assets/scenes/triangle.scene.json"));
        if (playing) {
            EditorApp.startPlay(state);
        }
        EditorLayout.Regions regions = layout.regions(WIDTH, HEIGHT);
        UiContext ui = new UiContext();
        return EditorApp.buildUi(ui, InputSnapshot.idle(), state, selection, camera, regions);
    }

    /** Every toolbar-band rect and label, and its bottom edge. */
    private static List<float[]> toolbarBandBoxes(UiDrawList drawList) {
        List<float[]> boxes = new ArrayList<>();
        for (UiDrawList.Command command : drawList.commands()) {
            if (command instanceof UiDrawList.Rect rect) {
                if (rect.y() < EditorLayout.TOOLBAR_HEIGHT) {
                    boxes.add(new float[]{rect.x(), rect.y(),
                            rect.x() + rect.width(), rect.y() + rect.height()});
                }
            } else if (command instanceof UiDrawList.Text text) {
                if (text.y() < EditorLayout.TOOLBAR_HEIGHT) {
                    boxes.add(new float[]{text.x(), text.y(),
                            text.x() + text.text().length() * text.sizePx() * 0.57f,
                            text.y() + text.sizePx()});
                }
            }
        }
        return boxes;
    }

    @Test
    void toolbarWidgetsStayInsideTheToolbar() throws Exception {
        UiDrawList drawList = buildFrame(false);
        for (float[] box : toolbarBandBoxes(drawList)) {
            assertTrue(box[3] <= EditorLayout.TOOLBAR_HEIGHT + 0.01f,
                    "A toolbar widget extends past the toolbar's bottom ("
                            + EditorLayout.TOOLBAR_HEIGHT + "): box " + java.util.Arrays.toString(box));
        }
    }

    @Test
    void toolbarWidgetsStayInsideTheToolbarWhilePlaying() throws Exception {
        UiDrawList drawList = buildFrame(true);
        for (float[] box : toolbarBandBoxes(drawList)) {
            assertTrue(box[3] <= EditorLayout.TOOLBAR_HEIGHT + 0.01f,
                    "A playing-toolbar widget extends past the toolbar's bottom: box "
                            + java.util.Arrays.toString(box));
        }
    }

    @Test
    void toolbarLabelsStayInsideTheWindow() throws Exception {
        UiDrawList drawList = buildFrame(false);
        for (float[] box : toolbarBandBoxes(drawList)) {
            assertTrue(box[0] >= -0.01f && box[2] <= WIDTH + 0.01f,
                    "A toolbar widget runs off the window's side: box "
                            + java.util.Arrays.toString(box));
        }
    }

    @Test
    void toolbarLabelsUseNoBracketsForActiveState() throws Exception {
        UiDrawList drawList = buildFrame(false);
        for (UiDrawList.Command command : drawList.commands()) {
            if (command instanceof UiDrawList.Text text
                    && text.y() < EditorLayout.TOOLBAR_HEIGHT) {
                assertTrue(!text.text().contains("[") && !text.text().contains("]"),
                        "A toolbar label still uses [ ] brackets for its active state: '"
                                + text.text() + "'");
            }
        }
    }

    @Test
    void toolbarHasAnAccentPlayButton() throws Exception {
        UiDrawList drawList = buildFrame(false);
        boolean playLabel = false;
        boolean accentRect = false;
        for (UiDrawList.Command command : drawList.commands()) {
            if (command instanceof UiDrawList.Text text
                    && text.y() < EditorLayout.TOOLBAR_HEIGHT && text.text().equals("Play")) {
                playLabel = true;
            }
            if (command instanceof UiDrawList.Rect rect
                    && rect.y() < EditorLayout.TOOLBAR_HEIGHT
                    && rect.argb() == UiContext.ACCENT_BG) {
                accentRect = true;
            }
        }
        assertTrue(playLabel, "The toolbar should have a Play button");
        assertTrue(accentRect, "The Play button should use the accent background");
    }

    @Test
    void statusBarShowsReadyWhenNothingHappened() throws Exception {
        UiDrawList drawList = buildFrame(false);
        boolean ready = false;
        for (UiDrawList.Command command : drawList.commands()) {
            if (command instanceof UiDrawList.Text text
                    && text.y() >= HEIGHT - EditorLayout.STATUS_BAR_HEIGHT
                    && text.text().contains("Ready")) {
                ready = true;
            }
        }
        assertTrue(ready, "The status bar should show 'Ready' when there is no status message");
        // The status bar's own region is a panel background, not
        // a spill from the toolbar.
        assertEquals(HEIGHT - EditorLayout.STATUS_BAR_HEIGHT,
                new EditorLayout().regions(WIDTH, HEIGHT).statusBar().y(), 0.001f);
    }
}
