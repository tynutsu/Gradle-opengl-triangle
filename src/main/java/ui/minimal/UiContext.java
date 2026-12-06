package ui.minimal;

import java.util.HashMap;
import java.util.Map;

/**
 * The ui-minimal toolkit (Chapter 04 §4.2): five widgets only —
 * button, slider, label, panel, text field — immediate-mode, with
 * the same call convention Chapter 08 will use, so the Phase 7
 * replacement is a swap, not a rewrite of every call site.
 *
 * <p>One frame is: {@link #beginFrame(UiInput)}, then the widget
 * calls in draw order, then {@link #endFrame()} to collect the
 * {@link UiDrawList}. The context owns the per-widget state that
 * immediate mode needs (which button is pressed, which slider is
 * being dragged, which text field has focus); the caller owns the
 * values (a slider's value, a text field's string) and passes them
 * in every frame. No theming, no focus model beyond text-field
 * focus, no gamepad navigation — keyboard/mouse only in Phase 3.
 *
 * <p>Rendering is not this class's job: it only records rects and
 * text into the draw list, and {@code renderEngine.UiRenderer}
 * turns those into quads + SDF text.
 */
public final class UiContext {

    /** Panel background. */
    public static final int PANEL_BG = 0xFF2A2D34;
    /** Panel title bar. */
    public static final int PANEL_TITLE_BG = 0xFF1E2026;
    /** Button, idle. */
    public static final int BUTTON_BG = 0xFF3A3F4A;
    /** Button, mouse over it. */
    public static final int BUTTON_HOVER_BG = 0xFF4A5060;
    /** Button, pressed. */
    public static final int BUTTON_ACTIVE_BG = 0xFF5A6A8A;
    /** Slider track. */
    public static final int SLIDER_TRACK_BG = 0xFF1E2026;
    /** Slider filled portion. */
    public static final int SLIDER_FILL = 0xFF5A8AC6;
    /** Text field background. */
    public static final int TEXT_FIELD_BG = 0xFF1E2026;
    /** Text field border when focused. */
    public static final int TEXT_FIELD_FOCUSED_BORDER = 0xFF5A8AC6;
    /** Splitter bar between layout regions. */
    public static final int SPLITTER_BG = 0xFF3A3F4A;
    /** Normal text. */
    public static final int TEXT = 0xFFE8E8E8;
    /** Dimmed text (hints, placeholders). */
    public static final int TEXT_DIM = 0xFFAAAAAA;

    /** Height of a panel's title bar, in pixels. */
    public static final float TITLE_BAR_HEIGHT = 24;
    /** Default widget height. */
    public static final float ROW_HEIGHT = 24;
    /** Default text size. */
    public static final float TEXT_SIZE = 14;
    /** Padding inside panels and around labels. */
    public static final float PADDING = 8;

    private UiInput input = UiInput.idle();
    private UiDrawList drawList = new UiDrawList();
    private final Map<String, Boolean> pressed = new HashMap<>();
    private final Map<String, Boolean> dragging = new HashMap<>();
    private String focusedTextField;
    private int openPanels;

    /** Starts a frame: clears the draw list and stores this frame's input. */
    public void beginFrame(UiInput input) {
        this.input = input;
        this.drawList = new UiDrawList();
        if (openPanels != 0) {
            throw new IllegalStateException("A panel was not closed with endPanel() last frame");
        }
    }

    /** Ends the frame and returns what was recorded. */
    public UiDrawList endFrame() {
        if (openPanels != 0) {
            throw new IllegalStateException("A panel was not closed with endPanel()");
        }
        // A click that started on a widget and ended outside it is
        // not a click; clear the press so it cannot fire next frame.
        if (input.leftReleased()) {
            pressed.clear();
        }
        return drawList;
    }

    /**
     * A filled rectangle, for highlights and splitter bars —
     * anything that is a plain coloured rect rather than a widget.
     */
    public void fill(UiRect rect, int argb) {
        drawList.addRect(rect.x(), rect.y(), rect.width(), rect.height(), argb);
    }

    /**
     * A text label at (x, y) — y is the top of the text. Draws
     * only; returns nothing.
     */
    public void label(String text, float x, float y) {
        label(text, x, y, TEXT_SIZE, TEXT);
    }

    /** A label with an explicit size and colour. */
    public void label(String text, float x, float y, float sizePx, int argb) {
        drawList.addText(x, y, text, sizePx, argb);
    }

    /**
     * A button. Returns true only on the frame the mouse is
     * released inside it, having been pressed inside it first —
     * a press that drags out and releases elsewhere is not a
     * click. The label is drawn left-aligned with padding.
     */
    public boolean button(String id, String label, UiRect rect) {
        boolean hovered = rect.contains(input.mouseX(), input.mouseY());
        boolean wasPressed = pressed.getOrDefault(id, false);
        if (hovered && input.leftClicked()) {
            pressed.put(id, true);
            wasPressed = true;
        }
        boolean clicked = false;
        if (wasPressed && input.leftReleased()) {
            clicked = hovered;
            pressed.remove(id);
        }
        int bg = wasPressed && input.leftDown() ? BUTTON_ACTIVE_BG
                : hovered ? BUTTON_HOVER_BG : BUTTON_BG;
        drawList.addRect(rect.x(), rect.y(), rect.width(), rect.height(), bg);
        drawList.addText(rect.x() + PADDING,
                rect.y() + (rect.height() - TEXT_SIZE) / 2, label, TEXT_SIZE, TEXT);
        return clicked;
    }

    /**
     * A slider: the label on the left, a track with a fill and a
     * handle. Returns the new value — the caller's value while
     * untouched, a dragged value while the mouse is held down
     * on it. The value is always clamped to [min, max].
     */
    public float slider(String id, String label, float value, float min, float max, UiRect rect) {
        if (min >= max) {
            throw new IllegalArgumentException("A slider needs min < max, got " + min + " >= " + max);
        }
        float clamped = Math.min(max, Math.max(min, value));
        float labelWidth = Math.min(rect.width() * 0.4f, 120);
        UiRect track = new UiRect(rect.x() + labelWidth, rect.y() + 6,
                Math.max(0, rect.width() - labelWidth - 8), rect.height() - 12);
        drawList.addText(rect.x(), rect.y() + (rect.height() - TEXT_SIZE) / 2,
                label, TEXT_SIZE, TEXT);
        drawList.addRect(track.x(), track.y(), track.width(), track.height(), SLIDER_TRACK_BG);
        float fraction = (clamped - min) / (max - min);
        drawList.addRect(track.x(), track.y(), track.width() * fraction, track.height(), SLIDER_FILL);
        float handleX = track.x() + track.width() * fraction - 4;
        drawList.addRect(handleX, track.y() - 2, 8, track.height() + 4, TEXT);

        boolean hovered = track.contains(input.mouseX(), input.mouseY());
        boolean wasDragging = dragging.getOrDefault(id, false);
        if (hovered && input.leftClicked()) {
            dragging.put(id, true);
            wasDragging = true;
        }
        if (wasDragging && !input.leftDown()) {
            dragging.remove(id);
            wasDragging = false;
        }
        if (wasDragging) {
            float at = track.width() <= 0 ? 0
                    : (input.mouseX() - track.x()) / track.width();
            return Math.min(max, Math.max(min, min + at * (max - min)));
        }
        return clamped;
    }

    /**
     * Opens a panel: draws its background and title bar, and
     * returns the content rect its children lay out in. Every
     * {@code panel()} must be closed with {@link #endPanel()}.
     */
    public UiRect panel(String id, String title, UiRect rect) {
        drawList.addRect(rect.x(), rect.y(), rect.width(), rect.height(), PANEL_BG);
        drawList.addRect(rect.x(), rect.y(), rect.width(), TITLE_BAR_HEIGHT, PANEL_TITLE_BG);
        drawList.addText(rect.x() + PADDING, rect.y() + (TITLE_BAR_HEIGHT - TEXT_SIZE) / 2,
                title, TEXT_SIZE, TEXT);
        openPanels++;
        return new UiRect(rect.x() + PADDING, rect.y() + TITLE_BAR_HEIGHT + PADDING,
                Math.max(0, rect.width() - 2 * PADDING),
                Math.max(0, rect.height() - TITLE_BAR_HEIGHT - 2 * PADDING));
    }

    /** Closes the most recent panel. */
    public void endPanel() {
        if (openPanels == 0) {
            throw new IllegalStateException("endPanel() called with no open panel");
        }
        openPanels--;
    }

    /**
     * A text field. Clicking inside focuses it (clicking anywhere
     * else unfocuses); while focused, typed characters are
     * appended, Backspace deletes, Enter/Escape unfocus. Returns
     * the new value. A focused field draws a {@code |} cursor.
     */
    public String textField(String id, String value, UiRect rect) {
        String current = value == null ? "" : value;
        boolean hovered = rect.contains(input.mouseX(), input.mouseY());
        if (input.leftClicked()) {
            focusedTextField = hovered ? id : null;
        }
        boolean focused = id.equals(focusedTextField);
        if (focused) {
            StringBuilder edited = new StringBuilder(current);
            for (String key : input.keysPressed()) {
                if (key.equals("BACKSPACE") && edited.length() > 0) {
                    edited.deleteCharAt(edited.length() - 1);
                }
            }
            if (!input.typedText().isEmpty()) {
                edited.append(input.typedText());
            }
            if (input.keysPressed().contains("ENTER") || input.keysPressed().contains("ESCAPE")) {
                focusedTextField = null;
                focused = false;
            }
            current = edited.toString();
        }
        drawList.addRect(rect.x(), rect.y(), rect.width(), rect.height(), TEXT_FIELD_BG);
        if (focused) {
            drawList.addRect(rect.x(), rect.y(), rect.width(), 1, TEXT_FIELD_FOCUSED_BORDER);
            drawList.addRect(rect.x(), rect.y() + rect.height() - 1, rect.width(), 1,
                    TEXT_FIELD_FOCUSED_BORDER);
            drawList.addRect(rect.x(), rect.y(), 1, rect.height(), TEXT_FIELD_FOCUSED_BORDER);
            drawList.addRect(rect.x() + rect.width() - 1, rect.y(), 1, rect.height(),
                    TEXT_FIELD_FOCUSED_BORDER);
        }
        String shown = current.isEmpty() && !focused ? "" : current;
        drawList.addText(rect.x() + 4, rect.y() + (rect.height() - TEXT_SIZE) / 2,
                focused ? shown + "|" : shown, TEXT_SIZE, TEXT);
        return current;
    }

    /** The id of the focused text field, or null. */
    public String focusedTextField() {
        return focusedTextField;
    }
}
