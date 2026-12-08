package ui;

import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: scrollable panels — the wheel scrolls content
 * taller than the panel, the offset clamps to the content
 * height, and the panel clips (ADR 0015's known limitation:
 * the details panel used to cut off instead of scrolling).
 */
@Tag("unit")
class UiScrollTest {

    private static final UiRect PANEL = new UiRect(0, 0, 200, 100);

    private static UiInput idle() {
        return new UiInput(100, 50, false, false, false, false, false, 0,
                Set.of(), Set.of(), "", false, false);
    }

    private static UiInput scroll(float scrollY) {
        return new UiInput(100, 50, false, false, false, false, false, scrollY,
                Set.of(), Set.of(), "", false, false);
    }

    /** Builds the panel with ten rows; returns the draw list. */
    private static UiDrawList buildPanel(UiContext ui, UiInput input) {
        ui.beginFrame(input);
        UiRect content = ui.beginScrollPanel("details", "Details", PANEL);
        float y = content.y();
        for (int row = 0; row < 10; row++) {
            ui.label("row" + row, content.x(), y);
            y += UiContext.ROW_HEIGHT;
        }
        ui.endScrollPanel(y);
        return ui.endFrame();
    }

    @Test
    void wheelScrollsContentDown() {
        UiContext ui = new UiContext();
        buildPanel(ui, idle());
        assertEquals(0, ui.scrollOffset("details"));

        // Wheel down is a negative yOffset in GLFW.
        buildPanel(ui, scroll(-1));
        assertEquals(UiContext.ROW_HEIGHT, ui.scrollOffset("details"));
        buildPanel(ui, scroll(-1));
        assertEquals(2 * UiContext.ROW_HEIGHT, ui.scrollOffset("details"));
    }

    @Test
    void wheelUpScrollsBackAndClampsAtZero() {
        UiContext ui = new UiContext();
        buildPanel(ui, idle());
        buildPanel(ui, scroll(-2));
        assertEquals(2 * UiContext.ROW_HEIGHT, ui.scrollOffset("details"));
        buildPanel(ui, scroll(1));
        assertEquals(UiContext.ROW_HEIGHT, ui.scrollOffset("details"));
        buildPanel(ui, scroll(5));
        assertEquals(0, ui.scrollOffset("details"));
    }

    @Test
    void offsetClampsAtTheContentHeight() {
        UiContext ui = new UiContext();
        buildPanel(ui, idle());
        // Content is 10 rows (240 px) in a 60 px content rect:
        // the most it can scroll is 180 px.
        for (int frame = 0; frame < 20; frame++) {
            buildPanel(ui, scroll(-1));
        }
        assertEquals(180, ui.scrollOffset("details"));
    }

    @Test
    void scrolledContentIsRecordedShiftedAndClipped() {
        UiContext ui = new UiContext();
        buildPanel(ui, idle());
        UiDrawList scrolled = buildPanel(ui, scroll(-1));
        // The panel clips its content.
        assertTrue(scrolled.commands().stream().anyMatch(c -> c instanceof UiDrawList.Clip));
        // row8 sits at content.y() + 8 rows; scrolled by one row it records one row higher.
        float contentY = UiContext.TITLE_BAR_HEIGHT + UiContext.PADDING;
        float expectedY = contentY + 8 * UiContext.ROW_HEIGHT - UiContext.ROW_HEIGHT;
        boolean found = false;
        for (UiDrawList.Command command : scrolled.commands()) {
            if (command instanceof UiDrawList.Text text && text.text().equals("row8")) {
                assertEquals(expectedY, text.y(), 0.001f);
                found = true;
            }
        }
        assertTrue(found, "row8 should be in the draw list");
    }

    @Test
    void scrollOutsideThePanelDoesNothing() {
        UiContext ui = new UiContext();
        buildPanel(ui, idle());
        // Mouse at (500, 500): outside the 200x100 panel.
        UiInput outside = new UiInput(500, 500, false, false, false, false, false, -1,
                Set.of(), Set.of(), "", false, false);
        buildPanel(ui, outside);
        assertEquals(0, ui.scrollOffset("details"));
    }
}
