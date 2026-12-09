package ui;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the Chapter 08 focus model — one focus for
 * keyboard, gamepad and mouse. Arrow keys / Tab move it,
 * Enter / Space / confirm activates it, a mouse click
 * focuses without the ring, and text input suspends game
 * actions while typing.
 */
@Tag("unit")
class UiFocusTest {

    private static UiInput idle() {
        return new UiInput(0, 0, false, false, false, false, false, 0,
                Set.of(), Set.of(), "", false, false);
    }

    private static UiInput key(String... pressed) {
        return new UiInput(0, 0, false, false, false, false, false, 0,
                Set.of(), Set.of(pressed), "", false, false);
    }

    private static UiInput clickAt(float x, float y) {
        return new UiInput(x, y, true, true, false, false, false, 0,
                Set.of(), Set.of(), "", false, false);
    }

    private static UiInput releaseAt(float x, float y) {
        return new UiInput(x, y, false, false, true, false, false, 0,
                Set.of(), Set.of(), "", false, false);
    }

    private static final UiRect FIRST = new UiRect(10, 10, 100, 24);
    private static final UiRect SECOND = new UiRect(10, 40, 100, 24);

    private static void twoButtons(UiContext ui) {
        ui.button("first", "First", FIRST);
        ui.button("second", "Second", SECOND);
    }

    @Test
    void downThenEnterClicksTheFirstButton() {
        UiContext ui = new UiContext();
        ui.beginFrame(idle());
        twoButtons(ui);
        ui.endFrame();

        ui.beginFrame(key("DOWN"));
        twoButtons(ui);
        ui.endFrame();
        assertEquals("first", ui.focusedId());

        ui.beginFrame(key("ENTER"));
        assertTrue(ui.button("first", "First", FIRST));
        ui.button("second", "Second", SECOND);
        ui.endFrame();
    }

    @Test
    void focusWrapsAround() {
        UiContext ui = new UiContext();
        ui.beginFrame(idle());
        twoButtons(ui);
        ui.endFrame();

        ui.beginFrame(key("DOWN"));
        twoButtons(ui);
        ui.endFrame();
        ui.beginFrame(key("DOWN"));
        twoButtons(ui);
        ui.endFrame();
        assertEquals("second", ui.focusedId());
        ui.beginFrame(key("DOWN"));
        twoButtons(ui);
        ui.endFrame();
        assertEquals("first", ui.focusedId());
    }

    @Test
    void upMovesToThePreviousButton() {
        UiContext ui = new UiContext();
        ui.beginFrame(idle());
        twoButtons(ui);
        ui.endFrame();

        ui.beginFrame(key("UP"));
        twoButtons(ui);
        ui.endFrame();
        // No focus yet, so Up wraps to the last button.
        assertEquals("second", ui.focusedId());
    }

    @Test
    void gamepadNavMovesFocusAndConfirms() {
        UiContext ui = new UiContext();
        ui.beginFrame(idle());
        twoButtons(ui);
        ui.endFrame();

        ui.beginFrame(idle(), new UiNav(false, true, false, false, false, false));
        twoButtons(ui);
        ui.endFrame();
        assertEquals("first", ui.focusedId());

        ui.beginFrame(idle(), new UiNav(false, false, false, false, true, false));
        assertTrue(ui.button("first", "First", FIRST));
        ui.button("second", "Second", SECOND);
        ui.endFrame();
    }

    @Test
    void mouseClickFocusesWithoutTheKeyboardRing() {
        UiContext ui = new UiContext();
        ui.beginFrame(clickAt(50, 50));
        twoButtons(ui);
        ui.endFrame();
        ui.beginFrame(releaseAt(50, 50));
        assertTrue(ui.button("second", "Second", SECOND));
        ui.button("first", "First", FIRST);
        ui.endFrame();
        assertEquals("second", ui.focusedId());

        // The mouse-focused button does not fire on Enter.
        ui.beginFrame(key("ENTER"));
        assertFalse(ui.button("second", "Second", SECOND));
        ui.button("first", "First", FIRST);
        ui.endFrame();
    }

    @Test
    void toggleReturnsTheNewValueOnEnter() {
        UiContext ui = new UiContext();
        UiRect rect = new UiRect(10, 10, 200, 24);
        ui.beginFrame(idle());
        assertFalse(ui.toggle("t", "VSync", false, rect));
        ui.endFrame();

        ui.beginFrame(key("DOWN"));
        assertFalse(ui.toggle("t", "VSync", false, rect));
        ui.endFrame();

        ui.beginFrame(key("ENTER"));
        assertTrue(ui.toggle("t", "VSync", false, rect));
        ui.endFrame();
    }

    @Test
    void sliderStepsWithLeftAndRight() {
        UiContext ui = new UiContext();
        UiRect rect = new UiRect(10, 10, 300, 24);
        ui.beginFrame(idle());
        assertEquals(50, ui.slider("s", "Volume", 50, 0, 100, rect));
        ui.endFrame();

        ui.beginFrame(key("DOWN"));
        assertEquals(50, ui.slider("s", "Volume", 50, 0, 100, rect));
        ui.endFrame();

        ui.beginFrame(key("RIGHT"));
        assertEquals(55, ui.slider("s", "Volume", 50, 0, 100, rect));
        ui.endFrame();

        ui.beginFrame(key("LEFT"));
        assertEquals(45, ui.slider("s", "Volume", 50, 0, 100, rect));
        ui.endFrame();
    }

    @Test
    void textFieldStartsTypingOnEnterAndSuspendsGameActions() {
        UiContext ui = new UiContext();
        UiRect rect = new UiRect(10, 10, 200, 24);
        ui.beginFrame(idle());
        assertEquals("", ui.textField("name", "", rect));
        ui.endFrame();
        assertFalse(ui.isTextInputActive());

        ui.beginFrame(key("DOWN"));
        assertEquals("", ui.textField("name", "", rect));
        ui.endFrame();

        ui.beginFrame(key("ENTER"));
        assertEquals("", ui.textField("name", "", rect));
        ui.endFrame();
        assertTrue(ui.isTextInputActive());

        UiInput typed = new UiInput(0, 0, false, false, false, false, false, 0,
                Set.of(), Set.of(), "x", false, false);
        ui.beginFrame(typed);
        assertEquals("x", ui.textField("name", "", rect));
        ui.endFrame();
        assertTrue(ui.isTextInputActive());

        ui.beginFrame(key("ENTER"));
        assertEquals("x", ui.textField("name", "x", rect));
        ui.endFrame();
        assertFalse(ui.isTextInputActive());
    }

    @Test
    void focusClearsWhenTheWidgetStopsBeingBuilt() {
        UiContext ui = new UiContext();
        ui.beginFrame(idle());
        twoButtons(ui);
        ui.endFrame();

        ui.beginFrame(key("DOWN"));
        twoButtons(ui);
        ui.endFrame();
        assertEquals("first", ui.focusedId());

        ui.beginFrame(idle());
        ui.button("other", "Other", new UiRect(10, 70, 100, 24));
        ui.endFrame();
        assertEquals(null, ui.focusedId());
    }

    @Test
    void navWithoutEdgesIsIdle() {
        assertFalse(UiNav.idle().any());
        assertTrue(new UiNav(true, false, false, false, false, false).any());
        assertEquals(UiNav.idle(), UiNav.fromInput(null));
    }

    @Test
    void focusOrderIsDrawOrder() {
        UiContext ui = new UiContext();
        ui.beginFrame(idle());
        ui.button("a", "A", new UiRect(10, 10, 50, 24));
        ui.slider("b", "B", 1, 0, 2, new UiRect(10, 40, 200, 24));
        ui.toggle("c", "C", false, new UiRect(10, 70, 200, 24));
        ui.endFrame();

        // Down three times walks a → b → c.
        for (String expected : List.of("a", "b", "c")) {
            ui.beginFrame(key("DOWN"));
            ui.button("a", "A", new UiRect(10, 10, 50, 24));
            ui.slider("b", "B", 1, 0, 2, new UiRect(10, 40, 200, 24));
            ui.toggle("c", "C", false, new UiRect(10, 70, 200, 24));
            ui.endFrame();
            assertEquals(expected, ui.focusedId());
        }
    }
}
