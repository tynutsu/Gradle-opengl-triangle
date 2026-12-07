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
        // The label is measured ("Speed" is 5 * 14 * 0.57 = 40px
        // at the estimate, + 8 padding = 48), the value "1x" takes
        // 24px on the right, so the track starts at x=10+48+6=64
        // and is 200-48-24-12-8=108 wide. Clicking its middle
        // (x=118) gives 0.5 -> 0.1 + 0.5 * 9.9 = 5.05.
        UiRect rect = new UiRect(10, 10, 200, 24);

        ui.beginFrame(clickAt(118, 20));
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

    @Test
    void textWidthFallsBackToAnEstimateWithoutMetrics() {
        UiContext ui = new UiContext();
        // The old length * 8 at 14 px, scaled by size.
        assertEquals(5 * 14 * 0.57f, ui.textWidth("Speed", 14), 0.01f);
        assertEquals(0, ui.textWidth("", 14), 0.001f);
    }

    @Test
    void textWidthUsesInjectedMetrics() {
        UiContext ui = new UiContext();
        ui.setTextMetrics((text, sizePx) -> text.length() * 7.0f);
        assertEquals(35, ui.textWidth("Speed", 14), 0.001f);
    }

    @Test
    void ellipsizeKeepsTheExtensionAndUsesAsciiDots() {
        UiContext ui = new UiContext();
        ui.setTextMetrics((text, sizePx) -> text.length() * 7.0f);
        // "triangle.scene.json" is 133 px at 7 px a char; at
        // 100 px it must shorten, keep ".json", and use "..." —
        // the SDF atlas has no U+2026 ellipsis (2026-12-07
        // editor UI review, finding 15).
        String shortened = ui.ellipsize("triangle.scene.json", 12, 100);
        assertTrue(shortened.endsWith(".json"), "The extension must survive: " + shortened);
        assertTrue(shortened.contains("..."), "The ellipsis must be ASCII: " + shortened);
        assertTrue(!shortened.contains("…"), "No U+2026 ellipsis: " + shortened);
        assertTrue(ui.textWidth(shortened, 12) <= 100,
                "The shortened name must fit: " + shortened);
        assertEquals("triangle.scene.json",
                ui.ellipsize("triangle.scene.json", 12, 200));
    }

    @Test
    void buttonLabelFitsWhenSizedFromMeasurement() {
        UiContext ui = new UiContext();
        ui.setTextMetrics((text, sizePx) -> text.length() * 7.0f);
        String label = "Perspective";
        float width = ui.textWidth(label, UiContext.TEXT_SIZE) + 2 * UiContext.PADDING;
        UiRect rect = new UiRect(10, 10, width, UiContext.ROW_HEIGHT);

        ui.beginFrame(mouseAt(0, 0));
        ui.button("persp", label, rect);
        List<UiDrawList.Command> commands = ui.endFrame().commands();

        // The centred label must sit inside its button rect.
        UiDrawList.Text text = null;
        for (UiDrawList.Command command : commands) {
            if (command instanceof UiDrawList.Text found) {
                text = found;
            }
        }
        assertTrue(text != null, "The button should draw its label");
        assertTrue(text.x() >= rect.x(), "The label must not start left of the button");
        assertTrue(text.x() + ui.textWidth(text.text(), text.sizePx()) <= rect.right() + 0.01f,
                "The label must not run past the button's right edge");
    }

    @Test
    void sliderLabelAndValueFitInsideTheSliderRect() {
        UiContext ui = new UiContext();
        ui.setTextMetrics((text, sizePx) -> text.length() * 7.0f);
        // 170 px, the toolbar's Speed width: the old 100 px slot
        // sliced the "d" off "Speed" (2026-12-07 editor UI
        // review, finding 2).
        UiRect rect = new UiRect(10, 10, 170, UiContext.ROW_HEIGHT);

        ui.beginFrame(mouseAt(0, 0));
        ui.slider("speed", "Speed", 1.0f, 0.1f, 10.0f, rect);
        List<UiDrawList.Command> commands = ui.endFrame().commands();

        List<UiDrawList.Text> texts = new java.util.ArrayList<>();
        for (UiDrawList.Command command : commands) {
            if (command instanceof UiDrawList.Text found) {
                texts.add(found);
            }
        }
        assertEquals(2, texts.size(), "The slider draws its label and its value");
        for (UiDrawList.Text text : texts) {
            assertTrue(text.x() >= rect.x(), "Slider text must not start left of the rect: "
                    + text.text());
            assertTrue(text.x() + ui.textWidth(text.text(), text.sizePx())
                            <= rect.right() + 0.01f,
                    "Slider text must not run past the rect's right edge: " + text.text());
        }
        assertEquals("Speed", texts.get(0).text());
        assertEquals("1x", texts.get(1).text());
    }

    @Test
    void disabledButtonDrawsDimmedAndNeverFires() {
        UiContext ui = new UiContext();
        UiRect rect = new UiRect(10, 10, 100, 24);

        ui.beginFrame(clickAt(50, 20));
        assertFalse(ui.button("reimport", "Reimport", rect, false));
        ui.endFrame();

        ui.beginFrame(releaseAt(50, 20));
        assertFalse(ui.button("reimport", "Reimport", rect, false));
        List<UiDrawList.Command> commands = ui.endFrame().commands();
        // The disabled button draws its panel-coloured
        // background, not the button background.
        boolean dimmed = false;
        for (UiDrawList.Command command : commands) {
            if (command instanceof UiDrawList.Rect found
                    && found.argb() == UiContext.PANEL_BG) {
                dimmed = true;
            }
        }
        assertTrue(dimmed, "A disabled button should draw dimmed");
    }
}
