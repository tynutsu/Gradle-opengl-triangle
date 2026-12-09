package ui;

import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: logical pixels + content scale (Chapter 08
 * §8.2) — recording multiplies by the scale, the mouse
 * divides by it, and text measures in logical pixels.
 */
@Tag("unit")
class UiDpiTest {

    private static UiInput idle() {
        return new UiInput(0, 0, false, false, false, false, false, 0,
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

    @Test
    void scaleTwoRecordsAtDoubleSize() {
        UiContext ui = new UiContext();
        ui.setContentScale(2);
        ui.beginFrame(idle());
        ui.button("b", "B", new UiRect(10, 10, 100, 24));
        UiDrawList list = ui.endFrame();
        UiDrawList.Rect rect = (UiDrawList.Rect) list.commands().get(0);
        assertEquals(20, rect.x(), 0.001f);
        assertEquals(20, rect.y(), 0.001f);
        assertEquals(200, rect.width(), 0.001f);
        assertEquals(48, rect.height(), 0.001f);
    }

    @Test
    void scaleTwoClicksWithPhysicalMouseCoordinates() {
        UiContext ui = new UiContext();
        ui.setContentScale(2);
        UiRect rect = new UiRect(10, 10, 100, 24);
        // Physical (50, 30) is logical (25, 15): inside the button.
        ui.beginFrame(clickAt(50, 30));
        assertTrue(!ui.button("b", "B", rect));
        ui.endFrame();
        ui.beginFrame(releaseAt(50, 30));
        assertTrue(ui.button("b", "B", rect));
        ui.endFrame();
    }

    @Test
    void textWidthIsMeasuredInLogicalPixels() {
        UiContext ui = new UiContext();
        ui.setContentScale(2);
        ui.setTextMetrics((text, sizePx) -> {
            // The metrics see the scaled size.
            assertEquals(28, sizePx, 0.001f);
            return 100;
        });
        assertEquals(50, ui.textWidth("hello", 14), 0.001f);
    }

    @Test
    void scaleOneIsTheIdentity() {
        UiContext ui = new UiContext();
        assertEquals(1, ui.contentScale(), 0.001f);
        ui.beginFrame(idle());
        ui.button("b", "B", new UiRect(10, 10, 100, 24));
        UiDrawList list = ui.endFrame();
        UiDrawList.Rect rect = (UiDrawList.Rect) list.commands().get(0);
        assertEquals(10, rect.x(), 0.001f);
        assertEquals(100, rect.width(), 0.001f);
    }

    @Test
    void nonPositiveScaleIsRejected() {
        UiContext ui = new UiContext();
        assertThrows(IllegalArgumentException.class, () -> ui.setContentScale(0));
        assertThrows(IllegalArgumentException.class, () -> ui.setContentScale(-1));
    }
}
