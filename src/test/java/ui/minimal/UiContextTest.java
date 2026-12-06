package ui.minimal;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the ui-minimal widgets with scripted input — no GL,
 * no window. Fails if a click, drag or keystroke returns the wrong
 * value, or if the draw list records the wrong commands.
 */
@Tag("unit")
public class UiContextTest {

    private static UiInput mouseAt(float x, float y) {
        return new UiInput(x, y, false, false, false, false, false, 0,
                Set.of(), Set.of(), "", false, false);
    }

    private static UiInput clickAt(float x, float y) {
        return new UiInput(x, y, true, true, false, false, false, 0,
                Set.of(), Set.of(), "", false, false);
    }

    private static UiInput releaseAt(float x, float y) {
        return new UiInput(x, y, false, false, true, false, false, 0,
                Set.of(), Set.of(), "", false, false);
    }

    private static UiInput heldAt(float x, float y) {
        return new UiInput(x, y, true, false, false, false, false, 0,
                Set.of(), Set.of(), "", false, false);
    }

    @Test
    void buttonClicksOnlyOnPressAndReleaseInside() {
        UiContext ui = new UiContext();
        UiRect rect = new UiRect(10, 10, 100, 24);

        ui.beginFrame(clickAt(50, 20));
        assertFalse(ui.button("ok", "OK", rect));
        ui.endFrame();

        ui.beginFrame(releaseAt(50, 20));
        assertTrue(ui.button("ok", "OK", rect));
        ui.endFrame();
    }

    @Test
    void buttonPressDraggedOutsideIsNotAClick() {
        UiContext ui = new UiContext();
        UiRect rect = new UiRect(10, 10, 100, 24);

        ui.beginFrame(clickAt(50, 20));
        assertFalse(ui.button("ok", "OK", rect));
        ui.endFrame();

        ui.beginFrame(releaseAt(500, 500));
        assertFalse(ui.button("ok", "OK", rect));
        ui.endFrame();
    }

    @Test
    void buttonClickOutsideDoesNothing() {
        UiContext ui = new UiContext();
        UiRect rect = new UiRect(10, 10, 100, 24);
        ui.beginFrame(clickAt(500, 500));
        assertFalse(ui.button("ok", "OK", rect));
        ui.endFrame();
        ui.beginFrame(releaseAt(500, 500));
        assertFalse(ui.button("ok", "OK", rect));
        ui.endFrame();
    }

    @Test
    void sliderDragsAndClamps() {
        UiContext ui = new UiContext();
        // Label takes the left 40% (80px of 200); the track starts
        // at x=10+80=90 and is 200-80-8=112 wide. Clicking its
        // middle (x=146) gives 0.5 -> 0.1 + 0.5 * 9.9 = 5.05.
        UiRect rect = new UiRect(10, 10, 200, 24);

        ui.beginFrame(clickAt(146, 20));
        float value = ui.slider("speed", "Speed", 1.0f, 0.1f, 10.0f, rect);
        ui.endFrame();
        assertEquals(5.05f, value, 0.01f);

        ui.beginFrame(heldAt(1000, 20));
        value = ui.slider("speed", "Speed", value, 0.1f, 10.0f, rect);
        ui.endFrame();
        assertEquals(10.0f, value, 0.001f);

        ui.beginFrame(heldAt(-100, 20));
        value = ui.slider("speed", "Speed", value, 0.1f, 10.0f, rect);
        ui.endFrame();
        assertEquals(0.1f, value, 0.001f);
    }

    @Test
    void sliderRejectsEmptyRange() {
        UiContext ui = new UiContext();
        ui.beginFrame(mouseAt(0, 0));
        assertThrows(IllegalArgumentException.class,
                () -> ui.slider("s", "S", 1, 5, 5, new UiRect(0, 0, 100, 24)));
        ui.endFrame();
    }

    @Test
    void labelRecordsText() {
        UiContext ui = new UiContext();
        ui.beginFrame(mouseAt(0, 0));
        ui.label("Hello", 10, 20);
        UiDrawList list = ui.endFrame();
        assertEquals(1, list.size());
        UiDrawList.Text text = (UiDrawList.Text) list.commands().get(0);
        assertEquals("Hello", text.text());
        assertEquals(10, text.x(), 0.001f);
        assertEquals(20, text.y(), 0.001f);
    }

    @Test
    void panelReturnsContentRectAndRequiresEndPanel() {
        UiContext ui = new UiContext();
        ui.beginFrame(mouseAt(0, 0));
        UiRect content = ui.panel("p", "Title", new UiRect(0, 0, 200, 100));
        assertEquals(8, content.x(), 0.001f);
        assertEquals(24 + 8, content.y(), 0.001f);
        assertEquals(200 - 16, content.width(), 0.001f);
        assertThrows(IllegalStateException.class, ui::endFrame);
        ui.endPanel();
        UiDrawList list = ui.endFrame();
        assertTrue(list.size() >= 2);
    }

    @Test
    void endPanelWithoutPanelThrows() {
        UiContext ui = new UiContext();
        ui.beginFrame(mouseAt(0, 0));
        assertThrows(IllegalStateException.class, ui::endPanel);
        ui.endFrame();
    }

    @Test
    void textFieldTypesBackspacesAndUnfocuses() {
        UiContext ui = new UiContext();
        UiRect rect = new UiRect(10, 10, 200, 24);

        ui.beginFrame(clickAt(50, 20));
        String value = ui.textField("search", "", rect);
        ui.endFrame();
        assertEquals("", value);
        assertEquals("search", ui.focusedTextField());

        UiInput typed = new UiInput(50, 20, false, false, false, false, false, 0,
                Set.of(), Set.of(), "abc", false, false);
        ui.beginFrame(typed);
        value = ui.textField("search", value, rect);
        ui.endFrame();
        assertEquals("abc", value);

        UiInput backspace = new UiInput(50, 20, false, false, false, false, false, 0,
                Set.of(), Set.of("BACKSPACE"), "", false, false);
        ui.beginFrame(backspace);
        value = ui.textField("search", value, rect);
        ui.endFrame();
        assertEquals("ab", value);

        UiInput enter = new UiInput(50, 20, false, false, false, false, false, 0,
                Set.of(), Set.of("ENTER"), "", false, false);
        ui.beginFrame(enter);
        value = ui.textField("search", value, rect);
        ui.endFrame();
        assertEquals("ab", value);
        assertEquals(null, ui.focusedTextField());
    }

    @Test
    void textFieldClickOutsideUnfocuses() {
        UiContext ui = new UiContext();
        UiRect rect = new UiRect(10, 10, 200, 24);
        ui.beginFrame(clickAt(50, 20));
        ui.textField("search", "", rect);
        ui.endFrame();
        ui.beginFrame(clickAt(500, 500));
        ui.textField("search", "", rect);
        ui.endFrame();
        assertEquals(null, ui.focusedTextField());
    }

    @Test
    void rectRejectsNegativeSize() {
        assertThrows(IllegalArgumentException.class, () -> new UiRect(0, 0, -1, 10));
        assertThrows(IllegalArgumentException.class, () -> new UiRect(0, 0, 10, -1));
    }

    @Test
    void drawListKeepsOrder() {
        UiContext ui = new UiContext();
        ui.beginFrame(mouseAt(0, 0));
        ui.label("first", 0, 0);
        ui.label("second", 0, 20);
        List<UiDrawList.Command> commands = ui.endFrame().commands();
        assertEquals("first", ((UiDrawList.Text) commands.get(0)).text());
        assertEquals("second", ((UiDrawList.Text) commands.get(1)).text());
    }

    @Test
    void tooltipShowsOnlyForTheHoveredWidget() {
        UiContext ui = new UiContext();
        UiRect rect = new UiRect(10, 10, 100, 24);

        ui.beginFrame(mouseAt(50, 20));
        ui.tooltip("Play (F5) - preview the game", rect);
        assertEquals("Play (F5) - preview the game", ui.hoveredTooltip());
        ui.endFrame();

        ui.beginFrame(mouseAt(500, 500));
        ui.tooltip("Play (F5) - preview the game", rect);
        assertEquals(null, ui.hoveredTooltip());
        ui.endFrame();
    }

    @Test
    void tooltipRecordsNothingIntoTheDrawList() {
        UiContext ui = new UiContext();
        ui.beginFrame(mouseAt(50, 20));
        ui.tooltip("Play (F5) - preview the game", new UiRect(10, 10, 100, 24));
        ui.label("after", 0, 0);
        List<UiDrawList.Command> commands = ui.endFrame().commands();
        assertEquals(1, commands.size());
        assertEquals("after", ((UiDrawList.Text) commands.get(0)).text());
    }

    @Test
    void tooltipNeedsNonBlankText() {
        UiContext ui = new UiContext();
        ui.beginFrame(mouseAt(50, 20));
        assertThrows(IllegalArgumentException.class,
                () -> ui.tooltip("  ", new UiRect(10, 10, 100, 24)));
        ui.endFrame();
    }
}
