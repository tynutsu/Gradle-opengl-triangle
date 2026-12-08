package editor;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the editor's five-region layout — no GL, no window.
 * Fails if the regions overlap, leave gaps, or if a splitter drag
 * collapses a region.
 */
@Tag("unit")
public class EditorLayoutTest {

    @Test
    void fiveRegionsTileTheWindow() {
        EditorLayout layout = new EditorLayout();
        EditorLayout.Regions regions = layout.regions(1280, 720);

        assertEquals(0, regions.toolbar().x(), 0.001f);
        assertEquals(1280, regions.toolbar().width(), 0.001f);
        assertEquals(EditorLayout.TOOLBAR_HEIGHT, regions.toolbar().height(), 0.001f);

        // The viewport fills the space between the toolbar, the
        // browser, and the right column (minus the splitter) —
        // and the status bar owns the bottom 22 px.
        assertEquals(EditorLayout.TOOLBAR_HEIGHT, regions.viewport().y(), 0.001f);
        assertEquals(720 - EditorLayout.TOOLBAR_HEIGHT - EditorLayout.DEFAULT_BROWSER_HEIGHT
                        - EditorLayout.STATUS_BAR_HEIGHT,
                regions.viewport().height(), 0.001f);
        assertEquals(1280 - EditorLayout.DEFAULT_RIGHT_WIDTH - EditorLayout.SPLITTER_THICKNESS,
                regions.viewport().width(), 0.001f);

        // Outliner above details, both in the right column.
        assertEquals(regions.viewport().y(), regions.outliner().y(), 0.001f);
        assertEquals(regions.outliner().bottom() + EditorLayout.SPLITTER_THICKNESS,
                regions.details().y(), 0.001f);
        assertEquals(regions.viewport().bottom(), regions.details().bottom(), 0.001f);
        assertEquals(EditorLayout.DEFAULT_RIGHT_WIDTH, regions.outliner().width(), 0.001f);
        assertEquals(EditorLayout.DEFAULT_RIGHT_WIDTH, regions.details().width(), 0.001f);

        // The browser spans the full width above the status bar.
        assertEquals(720 - EditorLayout.DEFAULT_BROWSER_HEIGHT - EditorLayout.STATUS_BAR_HEIGHT,
                regions.browser().y(), 0.001f);
        assertEquals(1280, regions.browser().width(), 0.001f);
        assertEquals(EditorLayout.DEFAULT_BROWSER_HEIGHT, regions.browser().height(), 0.001f);
        assertEquals(regions.browser().bottom(), regions.statusBar().y(), 0.001f);

        // The status bar spans the full width at the very bottom.
        assertEquals(0, regions.statusBar().x(), 0.001f);
        assertEquals(720 - EditorLayout.STATUS_BAR_HEIGHT, regions.statusBar().y(), 0.001f);
        assertEquals(1280, regions.statusBar().width(), 0.001f);
        assertEquals(EditorLayout.STATUS_BAR_HEIGHT, regions.statusBar().height(), 0.001f);
    }

    @Test
    void verticalSplitterResizesTheRightColumn() {
        EditorLayout layout = new EditorLayout();
        float before = layout.regions(1280, 720).viewport().width();
        layout.dragSplitter("vertical", 900, 300, 1280, 720);
        EditorLayout.Regions after = layout.regions(1280, 720);
        assertEquals(1280 - 900, after.outliner().width(), 0.001f);
        assertTrue(after.viewport().width() < before);
    }

    @Test
    void browserSplitterResizesTheBrowser() {
        EditorLayout layout = new EditorLayout();
        layout.dragSplitter("browser", 640, 500, 1280, 720);
        // 720 - status bar 22 - mouse 500.
        assertEquals(198, layout.browserHeight(), 0.001f);
    }

    @Test
    void splittersClampInsteadOfCollapsingRegions() {
        EditorLayout layout = new EditorLayout();
        layout.dragSplitter("vertical", 1270, 300, 1280, 720);
        assertTrue(layout.rightWidth() >= 160);
        layout.dragSplitter("vertical", 10, 300, 1280, 720);
        assertTrue(layout.rightWidth() <= 600);
        layout.dragSplitter("browser", 719, 300, 1280, 720);
        assertTrue(layout.browserHeight() >= 80);
        layout.dragSplitter("browser", 0, 300, 1280, 720);
        assertTrue(layout.browserHeight() <= 400);
    }

    @Test
    void splitterHitTestingFindsEachBar() {
        EditorLayout layout = new EditorLayout();
        EditorLayout.Regions regions = layout.regions(1280, 720);
        float verticalX = regions.verticalSplitter().x() + 2;
        assertEquals("vertical", layout.splitterAt(verticalX, 300, 1280, 720));
        float browserY = regions.browserSplitter().y() + 2;
        assertEquals("browser", layout.splitterAt(640, browserY, 1280, 720));
        float detailsY = regions.outlinerDetailsSplitter().y() + 2;
        assertEquals("outliner-details",
                layout.splitterAt(regions.outliner().x() + 10, detailsY, 1280, 720));
        assertNull(layout.splitterAt(100, 100, 1280, 720));
    }
}
