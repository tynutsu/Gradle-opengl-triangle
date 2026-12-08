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
    // 0xFFC8C8C8, not 0xFFAAAAAA: the dim grey was the least
    // legible text in the editor (2026-12-07 UI review) and is
    // now only used for true hints and placeholders.
    public static final int TEXT_DIM = 0xFFC8C8C8;
    /** Accent fill: the Play button, the active gizmo segment. */
    public static final int ACCENT_BG = 0xFF2E7D5B;
    /** Accent fill, mouse over it. */
    public static final int ACCENT_HOVER_BG = 0xFF359668;
    /** Slider track border. */
    public static final int SLIDER_BORDER = 0xFF5A6A8A;
    /** Text field border when unfocused. */
    public static final int TEXT_FIELD_BORDER = 0xFF4A5060;

    /** Height of a panel's title bar, in pixels. */
    public static final float TITLE_BAR_HEIGHT = 24;
    /** Default widget height. */
    public static final float ROW_HEIGHT = 24;
    /** Default text size. */
    public static final float TEXT_SIZE = 14;
    /** Panel title size. */
    public static final float TITLE_TEXT_SIZE = 14;
    /** Body text size. */
    public static final float BODY_TEXT_SIZE = 13;
    /** Caption text size (card types, hints). */
    public static final float CAPTION_TEXT_SIZE = 12;
    /** Padding inside panels and around labels. */
    public static final float PADDING = 8;

    private UiInput input = UiInput.idle();
    private UiDrawList drawList = new UiDrawList();
    private final Map<String, Boolean> pressed = new HashMap<>();
    private final Map<String, Boolean> dragging = new HashMap<>();
    private String focusedTextField;
    private int openPanels;
    /** Real font metrics when the renderer injected them; null keeps the old estimate. */
    private TextMetrics textMetrics;
    /** The clip rects in force, innermost last — one per open panel. */
    private final java.util.ArrayDeque<UiRect> clipStack = new java.util.ArrayDeque<>();

    /**
     * Injects real text measurement (the SDF font atlas, via the
     * renderer). Until then {@link #textWidth} estimates, so
     * headless unit tests still work.
     */
    public void setTextMetrics(TextMetrics textMetrics) {
        this.textMetrics = textMetrics;
    }

    /**
     * The width of {@code text} at {@code sizePx}: measured when
     * metrics were injected, otherwise the old {@code length * 8}
     * estimate at 14 px, scaled by size. Never negative.
     */
    public float textWidth(String text, float sizePx) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        if (textMetrics != null) {
            return textMetrics.textWidth(text, sizePx);
        }
        return text.length() * sizePx * 0.57f;
    }

    /**
     * Shortens {@code text} to fit {@code maxWidth} pixels at
     * {@code sizePx}, with ASCII "..." (the SDF atlas has no
     * U+2026 ellipsis — it rendered as a missing-glyph box).
     * A file extension is preserved: "triangle.scene.json"
     * becomes "triangle.sc....json", never "triangle.scene.js…".
     * Text that already fits is returned unchanged.
     */
    public String ellipsize(String text, float sizePx, float maxWidth) {
        if (text == null || text.isEmpty() || textWidth(text, sizePx) <= maxWidth) {
            return text;
        }
        String dots = "...";
        float dotsWidth = textWidth(dots, sizePx);
        if (maxWidth <= dotsWidth) {
            return dots;
        }
        int dot = text.lastIndexOf('.');
        String stem = dot > 0 ? text.substring(0, dot) : text;
        String extension = dot > 0 ? text.substring(dot) : "";
        float extensionWidth = textWidth(extension, sizePx);
        float available = maxWidth - dotsWidth - extensionWidth;
        StringBuilder kept = new StringBuilder();
        for (int index = 0; index < stem.length(); index++) {
            String candidate = kept.toString() + stem.charAt(index);
            if (textWidth(candidate, sizePx) > available) {
                break;
            }
            kept.append(stem.charAt(index));
        }
        return kept + dots + extension;
    }

    /** Number-field drags in progress: id → where the drag started and what the value was. */
    private final Map<String, NumberDrag> numberDrags = new HashMap<>();
    /** Number fields being typed into: id → the text so far (seeded with the formatted value). */
    private final Map<String, String> numberTexts = new HashMap<>();
    /** The last parse error a number field reported, cleared when read. */
    private final Map<String, String> numberErrors = new HashMap<>();
    /** The dropdown open this frame, if any — only one at a time. */
    private String openDropdown;
    /** The option rects of the open dropdown, from the frame they were drawn. */
    private final Map<String, java.util.List<UiRect>> dropdownOptions = new HashMap<>();
    /** Popup commands deferred to the end of the frame, so they draw over later content. */
    private final java.util.List<UiDrawList.Command> popupCommands = new java.util.ArrayList<>();
    /** The tooltip text of the widget under the mouse this frame, or null when none is hovered. */
    private String hoveredTooltip;

    /** A drag-to-scrub number field in progress. */
    private record NumberDrag(float startMouseX, float startValue, boolean moved) {
    }

    /**
     * What a number field did this frame: the value to show, whether
     * the user just finished an edit (drag released, or Enter in the
     * text edit) — that is the frame the caller commits one undo
     * command for — and a parse error to show in the status bar, if
     * the typed text was not a number (the value then reverts).
     */
    public record NumberEdit(float value, boolean committed, String error) {
    }

    /** What a dropdown did this frame: the selected value, and whether the user just picked it. */
    public record DropdownEdit(String value, boolean changed) {
    }

    /** Starts a frame: clears the draw list and stores this frame's input. */
    public void beginFrame(UiInput input) {
        this.input = input;
        this.drawList = new UiDrawList();
        this.hoveredTooltip = null;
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
        // Popup content (open dropdowns) draws last, over whatever
        // was laid out after the widget that opened it.
        for (UiDrawList.Command command : popupCommands) {
            if (command instanceof UiDrawList.Rect rect) {
                drawList.addRect(rect.x(), rect.y(), rect.width(), rect.height(), rect.argb());
            } else if (command instanceof UiDrawList.Text text) {
                drawList.addText(text.x(), text.y(), text.text(), text.sizePx(), text.argb());
            } else if (command instanceof UiDrawList.Line line) {
                drawList.addLine(line.x1(), line.y1(), line.x2(), line.y2(),
                        line.thickness(), line.argb());
            }
        }
        popupCommands.clear();
        clipStack.clear();
        return drawList;
    }

    /**
     * Pushes a scissor rect for the given content rect, clipped
     * to the rect already in force (panels nest). The renderer
     * applies it until the matching {@link #popClip()}.
     */
    public void pushClip(UiRect rect) {
        UiRect effective = rect;
        UiRect outer = clipStack.peek();
        if (outer != null) {
            float x = Math.max(outer.x(), rect.x());
            float y = Math.max(outer.y(), rect.y());
            float right = Math.min(outer.right(), rect.right());
            float bottom = Math.min(outer.bottom(), rect.bottom());
            effective = new UiRect(x, y, Math.max(0, right - x), Math.max(0, bottom - y));
        }
        clipStack.push(effective);
        drawList.addClip(effective.x(), effective.y(), effective.width(), effective.height());
    }

    /** Pops the scissor rect pushed by the matching {@link #pushClip}. */
    public void popClip() {
        if (clipStack.isEmpty()) {
            throw new IllegalStateException("popClip() called with no clip pushed");
        }
        clipStack.pop();
        UiRect outer = clipStack.peek();
        if (outer == null) {
            drawList.addClipClear();
        } else {
            drawList.addClip(outer.x(), outer.y(), outer.width(), outer.height());
        }
    }

    /**
     * A straight line, for the editor gizmo's axes (Chapter 04
     * §4.3). Recorded, not drawn — the renderer turns it into a
     * rotated quad.
     */
    public void line(float x1, float y1, float x2, float y2, float thickness, int argb) {
        drawList.addLine(x1, y1, x2, y2, thickness, argb);
    }

    /**
     * A tooltip for a widget: when the mouse is over {@code rect}
     * this frame, {@code text} is the hovered tooltip — the caller
     * draws it (the editor shows it in a chip at the bottom of the
     * viewport). It records nothing into the draw list itself, so
     * a tooltip never changes the layout it describes. The last
     * hovered tooltip wins when rects overlap; call it after the
     * widget it describes, so the topmost widget's text is the
     * one shown. ASCII only: the SDF font atlas has no em-dash
     * or ellipsis, and a tooltip with one would render as gaps.
     */
    public void tooltip(String text, UiRect rect) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("A tooltip needs non-blank text");
        }
        if (rect.contains(input.mouseX(), input.mouseY())) {
            hoveredTooltip = text;
        }
    }

    /** The tooltip text of the widget under the mouse this frame, or null when none is hovered. */
    public String hoveredTooltip() {
        return hoveredTooltip;
    }

    /**
     * A checkbox: a {@code [x]} / {@code [ ]} box and a label.
     * Returns the new value — toggled on the frame the mouse is
     * released inside it, having been pressed inside it first.
     */
    public boolean checkbox(String id, String label, boolean value, UiRect rect) {
        boolean clicked = button(id, value ? "[x] " + label : "[ ] " + label, rect);
        return clicked ? !value : value;
    }

    /**
     * A dropdown (Chapter 04 §4.4): a button showing the current
     * value; clicking it opens the options below it, drawn over
     * the content that follows. Clicking an option picks it
     * (reported once, via {@code changed}); clicking anywhere
     * else closes the list without picking. The options are the
     * caller's strings, in order.
     */
    public DropdownEdit dropdown(String id, java.util.List<String> options, String selected,
                                 UiRect rect) {
        if (options == null || options.isEmpty()) {
            throw new IllegalArgumentException("A dropdown needs at least one option");
        }
        String current = selected == null ? options.get(0) : selected;
        if (!options.contains(current)) {
            current = options.get(0);
        }
        boolean isOpen = id.equals(openDropdown);
        // The option rects from the frame they were drawn: the
        // click that picks an option lands a frame after the list
        // opened, so the test must use last frame's rects.
        java.util.List<UiRect> optionRects = dropdownOptions.getOrDefault(id, java.util.List.of());
        if (isOpen && input.leftClicked()) {
            for (int index = 0; index < optionRects.size() && index < options.size(); index++) {
                if (optionRects.get(index).contains(input.mouseX(), input.mouseY())) {
                    openDropdown = null;
                    dropdownOptions.remove(id);
                    return new DropdownEdit(options.get(index), true);
                }
            }
            if (!rect.contains(input.mouseX(), input.mouseY())) {
                openDropdown = null;
                dropdownOptions.remove(id);
                isOpen = false;
            }
        }
        if (button(id, current + "  v", rect)) {
            openDropdown = isOpen ? null : id;
            isOpen = !isOpen;
        }
        if (isOpen) {
            java.util.List<UiRect> rects = new java.util.ArrayList<>();
            for (int index = 0; index < options.size(); index++) {
                UiRect option = new UiRect(rect.x(), rect.y() + (index + 1) * ROW_HEIGHT,
                        rect.width(), ROW_HEIGHT);
                rects.add(option);
                popupCommands.add(new UiDrawList.Rect(option.x(), option.y(),
                        option.width(), option.height(),
                        options.get(index).equals(current) ? BUTTON_ACTIVE_BG : BUTTON_BG));
                popupCommands.add(new UiDrawList.Text(option.x() + PADDING,
                        option.y() + (ROW_HEIGHT - TEXT_SIZE) / 2,
                        options.get(index), TEXT_SIZE, TEXT));
            }
            dropdownOptions.put(id, rects);
        } else {
            dropdownOptions.remove(id);
        }
        return new DropdownEdit(current, false);
    }

    /**
     * A number field with drag-to-scrub (Chapter 04 §4.4 — the
     * single most productivity-relevant editor control): drag left
     * or right to change the value by {@code step} per pixel, or
     * click without dragging to type a value. Dragging updates the
     * value live; {@code committed} is true only on the frame the
     * drag is released or Enter is pressed — that is the frame the
     * caller commits one undo command for. A typed value that is
     * not a number reverts to the passed-in value with an error
     * for the status bar; Escape cancels the text edit.
     */
    public NumberEdit numberField(String id, String label, float value, float step, UiRect rect) {
        float shown = value;
        boolean committed = false;
        String error = null;
        boolean focused = id.equals(focusedTextField);
        if (focused) {
            String text = numberTexts.getOrDefault(id, formatNumber(value));
            StringBuilder edited = new StringBuilder(text);
            for (String key : input.keysPressed()) {
                if (key.equals("BACKSPACE") && edited.length() > 0) {
                    edited.deleteCharAt(edited.length() - 1);
                }
            }
            if (!input.typedText().isEmpty()) {
                edited.append(input.typedText());
            }
            boolean commit = input.keysPressed().contains("ENTER")
                    || (input.leftClicked() && !rect.contains(input.mouseX(), input.mouseY()));
            boolean cancel = input.keysPressed().contains("ESCAPE");
            if (commit || cancel) {
                if (!cancel) {
                    try {
                        shown = Float.parseFloat(edited.toString().trim());
                        committed = true;
                    } catch (NumberFormatException e) {
                        error = "Not a number: '" + edited + "' - kept " + formatNumber(value);
                    }
                }
                focusedTextField = null;
                numberTexts.remove(id);
                focused = false;
            } else {
                numberTexts.put(id, edited.toString());
            }
        } else {
            NumberDrag drag = numberDrags.get(id);
            boolean hovered = rect.contains(input.mouseX(), input.mouseY());
            if (drag == null && hovered && input.leftClicked()) {
                drag = new NumberDrag(input.mouseX(), value, false);
                numberDrags.put(id, drag);
            }
            if (drag != null) {
                float dx = input.mouseX() - drag.startMouseX();
                boolean moved = drag.moved() || Math.abs(dx) > 3;
                shown = drag.startValue() + dx * step;
                if (input.leftReleased()) {
                    numberDrags.remove(id);
                    if (moved) {
                        committed = true;
                    } else {
                        // Clicked without dragging: type a value.
                        focusedTextField = id;
                        numberTexts.put(id, formatNumber(value));
                        focused = true;
                    }
                } else if (moved) {
                    numberDrags.put(id, new NumberDrag(drag.startMouseX(), drag.startValue(), true));
                }
            }
        }
        drawList.addText(rect.x(), rect.y() + (rect.height() - TEXT_SIZE) / 2,
                label, TEXT_SIZE, TEXT);
        // Measured, like the slider's: the old 40%-of-width slot
        // sliced labels exactly as it sliced "Speed" (2026-12-07
        // editor UI review finding 2).
        float labelWidth = Math.min(textWidth(label, TEXT_SIZE) + PADDING,
                rect.width() * 0.6f);
        UiRect field = new UiRect(rect.x() + labelWidth, rect.y(),
                Math.max(0, rect.width() - labelWidth), rect.height());
        drawList.addRect(field.x(), field.y(), field.width(), field.height(),
                focused ? TEXT_FIELD_BG : SLIDER_TRACK_BG);
        String text = focused ? numberTexts.getOrDefault(id, formatNumber(value)) + "|"
                : formatNumber(shown);
        drawList.addText(field.x() + 4, field.y() + (field.height() - TEXT_SIZE) / 2,
                text, TEXT_SIZE, TEXT);
        return new NumberEdit(shown, committed, error);
    }

    /** Formats a number field value: up to 3 decimals, trailing zeros trimmed. */
    static String formatNumber(float value) {
        if (value == (long) value) {
            return Long.toString((long) value);
        }
        String text = String.format(java.util.Locale.ROOT, "%.3f", value);
        while (text.endsWith("0")) {
            text = text.substring(0, text.length() - 1);
        }
        if (text.endsWith(".")) {
            text = text.substring(0, text.length() - 1);
        }
        return text;
    }

    /**
     * A filled rectangle, for highlights and splitter bars —
     * anything that is a plain coloured rect rather than a widget.
     */
    public void fill(UiRect rect, int argb) {
        drawList.addRect(rect.x(), rect.y(), rect.width(), rect.height(), argb);
    }

    /** Draws an image file (a thumbnail PNG) in UI space. A missing file draws nothing. */
    public void image(String imagePath, float x, float y, float width, float height) {
        drawList.addImage(x, y, width, height, imagePath);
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
     * click. The label is drawn centred (2026-12-07 editor UI
     * review: left-aligned labels hugged the button edge).
     */
    public boolean button(String id, String label, UiRect rect) {
        return button(id, label, rect, true);
    }

    /**
     * A button that can be disabled: a disabled button draws
     * dimmed and never fires (Reimport with nothing selected,
     * 2026-12-07 editor UI review finding 13).
     */
    public boolean button(String id, String label, UiRect rect, boolean enabled) {
        boolean hovered = enabled && rect.contains(input.mouseX(), input.mouseY());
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
        int bg = !enabled ? PANEL_BG
                : wasPressed && input.leftDown() ? BUTTON_ACTIVE_BG
                : hovered ? BUTTON_HOVER_BG : BUTTON_BG;
        drawList.addRect(rect.x(), rect.y(), rect.width(), rect.height(), bg);
        drawCentredText(label, rect, TEXT_SIZE, enabled ? TEXT : TEXT_DIM);
        return clicked;
    }

    /**
     * A toggle button: same click behaviour as {@link #button},
     * but the active state is a highlighted background, never
     * "[ ]" brackets in the label — brackets change the label
     * width, so toggling a mode shifted the buttons after it
     * (2026-12-07 editor UI review finding 5).
     */
    public boolean toggleButton(String id, String label, UiRect rect, boolean active) {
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
                : active ? BUTTON_ACTIVE_BG
                : hovered ? BUTTON_HOVER_BG : BUTTON_BG;
        drawList.addRect(rect.x(), rect.y(), rect.width(), rect.height(), bg);
        drawCentredText(label, rect, TEXT_SIZE, TEXT);
        return clicked;
    }

    /**
     * An accent button: the Play button, which must read as the
     * primary action instead of one of fifteen identical grey
     * buttons (2026-12-07 editor UI review finding 5).
     */
    public boolean accentButton(String id, String label, UiRect rect) {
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
        int bg = wasPressed && input.leftDown() ? ACCENT_BG
                : hovered ? ACCENT_HOVER_BG : ACCENT_BG;
        drawList.addRect(rect.x(), rect.y(), rect.width(), rect.height(), bg);
        drawCentredText(label, rect, TEXT_SIZE, TEXT);
        return clicked;
    }

    /**
     * Draws a triangle outline centred at (cx, cy) with the
     * given half-size — the mesh type glyph in the outliner.
     * Drawn shapes replace the "[M] o" text glyphs the 2026-12-07
     * editor UI review called cryptic (finding 6).
     */
    public void drawTriangleGlyph(float cx, float cy, float size, int argb) {
        drawList.addLine(cx, cy - size, cx + size, cy + size, 1, argb);
        drawList.addLine(cx + size, cy + size, cx - size, cy + size, 1, argb);
        drawList.addLine(cx - size, cy + size, cx, cy - size, 1, argb);
    }

    /** Draws a diamond outline centred at (cx, cy) — the light type glyph. */
    public void drawDiamondGlyph(float cx, float cy, float size, int argb) {
        drawList.addLine(cx, cy - size, cx + size, cy, 1, argb);
        drawList.addLine(cx + size, cy, cx, cy + size, 1, argb);
        drawList.addLine(cx, cy + size, cx - size, cy, 1, argb);
        drawList.addLine(cx - size, cy, cx, cy - size, 1, argb);
    }

    /** Draws a hollow square centred at (cx, cy) — the empty/camera type glyph. */
    public void drawSquareGlyph(float cx, float cy, float size, int argb) {
        drawList.addLine(cx - size, cy - size, cx + size, cy - size, 1, argb);
        drawList.addLine(cx + size, cy - size, cx + size, cy + size, 1, argb);
        drawList.addLine(cx + size, cy + size, cx - size, cy + size, 1, argb);
        drawList.addLine(cx - size, cy + size, cx - size, cy - size, 1, argb);
    }

    /**
     * Draws a visibility eye: a filled dot for a visible entity,
     * a hollow square with a slash for a hidden one — drawn,
     * not "[M] o", per the 2026-12-07 editor UI review (finding 6).
     */
    public void drawVisibilityGlyph(float cx, float cy, float size, boolean visible, int argb) {
        if (visible) {
            drawList.addRect(cx - size / 2, cy - size / 2, size, size, argb);
        } else {
            drawSquareGlyph(cx, cy, size, argb);
            drawList.addLine(cx - size, cy + size, cx + size, cy - size, 1, argb);
        }
    }

    /** Draws {@code text} centred in {@code rect} at the given size and colour. */
    public void drawCentredText(String text, UiRect rect, float sizePx, int argb) {
        if (text == null || text.isEmpty()) {
            return;
        }
        float textWidth = textWidth(text, sizePx);
        float x = rect.x() + Math.max(0, (rect.width() - textWidth) / 2);
        drawList.addText(x, rect.y() + (rect.height() - sizePx) / 2, text, sizePx, argb);
    }

    /**
     * A slider: the label on the left, a track with a fill and a
     * handle, and the value as a number on the right. Returns the
     * new value — the caller's value while untouched, a dragged
     * value while the mouse is held down on it. The value is
     * always clamped to [min, max].
     *
     * <p>The label is measured, not guessed: the old
     * {@code min(width * 0.4, 120)} slot gave "Speed" 40 px for a
     * 42 px label, so the track sliced the "d" in half and the
     * near-black track was the whole control (2026-12-07 editor
     * UI review finding 2). The track now has a visible border
     * and a larger handle, and the value reads as text.
     */
    public float slider(String id, String label, float value, float min, float max, UiRect rect) {
        if (min >= max) {
            throw new IllegalArgumentException("A slider needs min < max, got " + min + " >= " + max);
        }
        float clamped = Math.min(max, Math.max(min, value));
        float labelWidth = textWidth(label, TEXT_SIZE) + PADDING;
        String valueText = formatNumber(clamped) + "x";
        float valueWidth = textWidth(valueText, TEXT_SIZE) + PADDING;
        float gap = 6;
        UiRect track = new UiRect(rect.x() + labelWidth + gap, rect.y() + 6,
                Math.max(0, rect.width() - labelWidth - valueWidth - 2 * gap - 8),
                rect.height() - 12);
        drawList.addText(rect.x(), rect.y() + (rect.height() - TEXT_SIZE) / 2,
                label, TEXT_SIZE, TEXT);
        // Border first, then the track inside it, so the track
        // reads as a control even when the fill is ~0 px wide.
        drawList.addRect(track.x() - 1, track.y() - 1, track.width() + 2, track.height() + 2,
                SLIDER_BORDER);
        drawList.addRect(track.x(), track.y(), track.width(), track.height(), SLIDER_TRACK_BG);
        float fraction = (clamped - min) / (max - min);
        drawList.addRect(track.x(), track.y(), track.width() * fraction, track.height(), SLIDER_FILL);
        float handleX = track.x() + track.width() * fraction - 5;
        drawList.addRect(handleX, track.y() - 3, 10, track.height() + 6, TEXT);
        drawList.addText(track.right() + gap,
                rect.y() + (rect.height() - TEXT_SIZE) / 2, valueText, TEXT_SIZE, TEXT);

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
     * The content is clipped to the content rect, so a long row
     * or label cannot spill onto the panel below (the 2026-12-07
     * editor UI review: nothing was clipped anywhere).
     */
    public UiRect panel(String id, String title, UiRect rect) {
        drawList.addRect(rect.x(), rect.y(), rect.width(), rect.height(), PANEL_BG);
        drawList.addRect(rect.x(), rect.y(), rect.width(), TITLE_BAR_HEIGHT, PANEL_TITLE_BG);
        drawList.addText(rect.x() + PADDING, rect.y() + (TITLE_BAR_HEIGHT - TITLE_TEXT_SIZE) / 2,
                title, TITLE_TEXT_SIZE, TEXT);
        openPanels++;
        UiRect content = new UiRect(rect.x() + PADDING, rect.y() + TITLE_BAR_HEIGHT + PADDING,
                Math.max(0, rect.width() - 2 * PADDING),
                Math.max(0, rect.height() - TITLE_BAR_HEIGHT - 2 * PADDING));
        pushClip(content);
        return content;
    }

    /**
     * Opens a panel without a title bar: background only, and
     * the content rect is the panel minus padding. The toolbar
     * uses this — the title bar's 24 px plus padding pushed the
     * 24 px buttons 8 px out of a 48 px toolbar (2026-12-07
     * editor UI review, finding 1), and the "Editor - …" title
     * duplicated the window title anyway (finding 12). Must be
     * closed with {@link #endPanel()}.
     */
    public UiRect panelPlain(String id, UiRect rect) {
        drawList.addRect(rect.x(), rect.y(), rect.width(), rect.height(), PANEL_BG);
        openPanels++;
        UiRect content = new UiRect(rect.x() + PADDING, rect.y() + PADDING,
                Math.max(0, rect.width() - 2 * PADDING),
                Math.max(0, rect.height() - 2 * PADDING));
        pushClip(content);
        return content;
    }

    /** Closes the most recent panel. */
    public void endPanel() {
        if (openPanels == 0) {
            throw new IllegalStateException("endPanel() called with no open panel");
        }
        openPanels--;
        popClip();
    }

    /**
     * A text field. Clicking inside focuses it (clicking anywhere
     * else unfocuses); while focused, typed characters are
     * appended, Backspace deletes, Enter/Escape unfocus. Returns
     * the new value. A focused field draws a {@code |} cursor.
     */
    public String textField(String id, String value, UiRect rect) {
        return textField(id, value, "", rect);
    }

    /**
     * A text field with a placeholder: the placeholder shows,
     * dimmed, when the field is empty — so a search field reads
     * as a search field instead of a black rectangle (2026-12-07
     * editor UI review finding 4). The field always has a
     * border, focused or not, so it reads as a field even when
     * empty and unfocused.
     */
    public String textField(String id, String value, String placeholder, UiRect rect) {
        String current = value == null ? "" : value;
        boolean hovered = rect.contains(input.mouseX(), input.mouseY());
        if (input.leftClicked()) {
            // Only this field may change the focus, and only in
            // its own favour: the old "hovered ? id : null" let
            // every text field built after the clicked one steal
            // the focus back, so only the last field built in a
            // frame (the browser search) could ever be focused.
            // A click on this field focuses it; a click elsewhere
            // unfocuses it only if it was the focused one.
            if (hovered) {
                focusedTextField = id;
            } else if (id.equals(focusedTextField)) {
                focusedTextField = null;
            }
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
                // Escape cancels: the caller sees the original
                // value, so a cancelled edit never looks like a
                // commit. Enter keeps the edited text.
                if (!input.keysPressed().contains("ESCAPE")) {
                    current = edited.toString();
                }
            } else {
                current = edited.toString();
            }
        }
        drawList.addRect(rect.x(), rect.y(), rect.width(), rect.height(), TEXT_FIELD_BG);
        int border = focused ? TEXT_FIELD_FOCUSED_BORDER : TEXT_FIELD_BORDER;
        drawList.addRect(rect.x(), rect.y(), rect.width(), 1, border);
        drawList.addRect(rect.x(), rect.y() + rect.height() - 1, rect.width(), 1, border);
        drawList.addRect(rect.x(), rect.y(), 1, rect.height(), border);
        drawList.addRect(rect.x() + rect.width() - 1, rect.y(), 1, rect.height(), border);
        String shown = current.isEmpty() && !focused ? "" : current;
        if (shown.isEmpty() && !focused && placeholder != null && !placeholder.isEmpty()) {
            drawList.addText(rect.x() + 4, rect.y() + (rect.height() - TEXT_SIZE) / 2,
                    placeholder, TEXT_SIZE, TEXT_DIM);
        } else {
            drawList.addText(rect.x() + 4, rect.y() + (rect.height() - TEXT_SIZE) / 2,
                    focused ? shown + "|" : shown, TEXT_SIZE, TEXT);
        }
        return current;
    }

    /** The id of the focused text field, or null. */
    public String focusedTextField() {
        return focusedTextField;
    }
}
