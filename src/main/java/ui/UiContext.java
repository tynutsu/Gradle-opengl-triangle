package ui;

import java.util.HashMap;
import java.util.Map;

/**
 * The Chapter 08 widget set (Issue 17): the six widgets the
 * menus need — label, button, toggle, slider, text field,
 * window/panel — immediate-mode, with one convention: a button
 * returns click state, a toggle or slider returns the new
 * value. One focus model serves keyboard, gamepad and mouse;
 * panels scroll; coordinates are logical pixels scaled by the
 * content scale; colours and sizes come from a {@link Theme}.
 *
 * <p>One frame is: {@link #beginFrame(UiInput, UiNav)}, then the
 * widget calls in draw order, then {@link #endFrame()} to
 * collect the {@link UiDrawList}. The context owns the
 * per-widget state that immediate mode needs (which button is
 * pressed, which slider is being dragged, which text field has
 * focus, which widget holds the keyboard focus); the caller
 * owns the values (a slider's value, a text field's string)
 * and passes them in every frame.
 *
 * <p>Rendering is not this class's job: it only records rects and
 * text into the draw list, and {@code renderEngine.UiRenderer}
 * turns those into quads + SDF text.
 *
 * <p>Editor composites built on the six widgets — the
 * drag-to-scrub number field, the dropdown, the checkbox, the
 * segmented toggle button and the accent button — live here
 * too, so the editor keeps working on the one widget set.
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


    // --- Chapter 08 (Issue 17): the theme owns these values. The
    // static constants above are the compiled-in defaults (identical
    // to assets/ui/theme.json); setTheme() replaces the instance
    // values below, which is what the widgets actually read.
    private int panelBg = PANEL_BG;
    private int panelTitleBg = PANEL_TITLE_BG;
    private int buttonBg = BUTTON_BG;
    private int buttonHoverBg = BUTTON_HOVER_BG;
    private int buttonActiveBg = BUTTON_ACTIVE_BG;
    private int sliderTrackBg = SLIDER_TRACK_BG;
    private int sliderFillColour = SLIDER_FILL;
    private int textFieldBg = TEXT_FIELD_BG;
    private int textFieldFocusedBorder = TEXT_FIELD_FOCUSED_BORDER;
    private int splitterBg = SPLITTER_BG;
    private int textColour = TEXT;
    private int textDimColour = TEXT_DIM;
    private int accentBg = ACCENT_BG;
    private int accentHoverBg = ACCENT_HOVER_BG;
    private int sliderBorderColour = SLIDER_BORDER;
    private int textFieldBorderColour = TEXT_FIELD_BORDER;
    private int focusColour = Theme.DEFAULT_FOCUS;
    private float titleBarHeightPx = TITLE_BAR_HEIGHT;
    private float rowHeightPx = ROW_HEIGHT;
    private float textSizePx = TEXT_SIZE;
    private float titleTextSizePx = TITLE_TEXT_SIZE;
    private float bodyTextSizePx = BODY_TEXT_SIZE;
    private float captionTextSizePx = CAPTION_TEXT_SIZE;
    private float paddingPx = PADDING;
    /** The theme these instance values came from. */
    private Theme theme = Theme.defaults();
    /** Logical pixels per physical pixel multiplier (content scale, Chapter 08 §8.2). */
    private float contentScale = 1;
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

    /** The navigation edges for this frame (keyboard arrows/Tab, gamepad, or none). */
    private UiNav nav = UiNav.idle();
    /** Focusable widget ids in the order they were built this frame. */
    private final java.util.List<String> focusOrder = new java.util.ArrayList<>();
    /** The focus order of the previous frame — navigation moves within it. */
    private java.util.List<String> lastFocusOrder = java.util.List.of();
    /** The id of the keyboard/gamepad-focused widget, or null. */
    private String focusedId;
    /** True once focus moved by keyboard or gamepad (the ring shows); a mouse click hides it. */
    private boolean focusVisible;
    /** Scroll offsets by scrollable-panel id, in logical pixels. */
    private final Map<String, Float> scrollOffsets = new HashMap<>();
    /** Content heights by scrollable-panel id, from the previous frame. */
    private final Map<String, Float> scrollContentHeights = new HashMap<>();
    /** The scrollable panels currently open, innermost last. */
    private final java.util.ArrayDeque<ScrollFrame> scrollStack = new java.util.ArrayDeque<>();

    /** One open scrollable panel: its id, its current offset, and where its content starts. */
    private record ScrollFrame(String id, float offset, float contentTopY) {
    }

    /**
     * Installs a theme: the widgets read their colours and sizes
     * from it from now on. A null theme is the built-in defaults.
     */
    public void setTheme(Theme theme) {
        this.theme = theme == null ? Theme.defaults() : theme;
        panelBg = this.theme.panelBg();
        panelTitleBg = this.theme.panelTitleBg();
        buttonBg = this.theme.buttonBg();
        buttonHoverBg = this.theme.buttonHoverBg();
        buttonActiveBg = this.theme.buttonActiveBg();
        sliderTrackBg = this.theme.sliderTrackBg();
        sliderFillColour = this.theme.sliderFill();
        textFieldBg = this.theme.textFieldBg();
        textFieldFocusedBorder = this.theme.textFieldFocusedBorder();
        splitterBg = this.theme.splitterBg();
        textColour = this.theme.text();
        textDimColour = this.theme.textDim();
        accentBg = this.theme.accentBg();
        accentHoverBg = this.theme.accentHoverBg();
        sliderBorderColour = this.theme.sliderBorder();
        textFieldBorderColour = this.theme.textFieldBorder();
        focusColour = this.theme.focus();
        titleBarHeightPx = this.theme.titleBarHeight();
        rowHeightPx = this.theme.rowHeight();
        textSizePx = this.theme.textSize();
        titleTextSizePx = this.theme.titleTextSize();
        bodyTextSizePx = this.theme.bodyTextSize();
        captionTextSizePx = this.theme.captionTextSize();
        paddingPx = this.theme.padding();
    }

    /** The theme the widgets currently read. */
    public Theme theme() {
        return theme;
    }

    /**
     * The content scale (Chapter 08 §8.2): logical pixels are
     * multiplied by this when recorded, and the mouse is divided
     * by it on the way in, so a 200%-scaled display lays out in
     * the same logical pixels. Must be positive; 1 is unscaled.
     */
    public void setContentScale(float contentScale) {
        if (contentScale <= 0 || !Float.isFinite(contentScale)) {
            throw new IllegalArgumentException("A content scale must be positive, got " + contentScale);
        }
        this.contentScale = contentScale;
    }

    /** The content scale in force. */
    public float contentScale() {
        return contentScale;
    }

    /** The mouse x in logical pixels (physical pixels divided by the content scale). */
    public float mouseX() {
        return input.mouseX() / contentScale;
    }

    /** The mouse y in logical pixels, in the current scrolled space. */
    public float mouseY() {
        return input.mouseY() / contentScale + totalScrollOffset();
    }

    /** The total vertical scroll offset of the panels currently open, in logical pixels. */
    private float totalScrollOffset() {
        float total = 0;
        for (ScrollFrame frame : scrollStack) {
            total += frame.offset();
        }
        return total;
    }

    private float physicalX(float x) {
        return x * contentScale;
    }

    private float physicalY(float y) {
        return (y - totalScrollOffset()) * contentScale;
    }

    /** Records a rect, translating logical coordinates to physical ones. */
    private void putRect(float x, float y, float width, float height, int argb) {
        drawList.addRect(physicalX(x), physicalY(y), width * contentScale, height * contentScale, argb);
    }

    /** Records text, translating logical coordinates to physical ones. */
    private void putText(float x, float y, String text, float sizePx, int argb) {
        drawList.addText(physicalX(x), physicalY(y), text, sizePx * contentScale, argb);
    }

    /** Records a line, translating logical coordinates to physical ones. */
    private void putLine(float x1, float y1, float x2, float y2, float thickness, int argb) {
        drawList.addLine(physicalX(x1), physicalY(y1), physicalX(x2), physicalY(y2),
                thickness * contentScale, argb);
    }

    /** Records an image, translating logical coordinates to physical ones. */
    private void putImage(float x, float y, float width, float height, String imagePath) {
        drawList.addImage(physicalX(x), physicalY(y), width * contentScale, height * contentScale, imagePath);
    }

    /** Records a scissor rect, translating logical coordinates to physical ones. */
    private void putClip(float x, float y, float width, float height) {
        drawList.addClip(physicalX(x), physicalY(y), width * contentScale, height * contentScale);
    }

    /** Clears the scissor rect. */
    private void putClipClear() {
        drawList.addClipClear();
    }

    /** A rect command in physical coordinates, for popup content recorded now and drawn at endFrame. */
    private UiDrawList.Rect rectCommand(float x, float y, float width, float height, int argb) {
        return new UiDrawList.Rect(physicalX(x), physicalY(y),
                width * contentScale, height * contentScale, argb);
    }

    /** A text command in physical coordinates, for popup content. */
    private UiDrawList.Text textCommand(float x, float y, String text, float sizePx, int argb) {
        return new UiDrawList.Text(physicalX(x), physicalY(y), text, sizePx * contentScale, argb);
    }

    /** A line command in physical coordinates, for popup content. */
    private UiDrawList.Line lineCommand(float x1, float y1, float x2, float y2, float thickness, int argb) {
        return new UiDrawList.Line(physicalX(x1), physicalY(y1), physicalX(x2), physicalY(y2),
                thickness * contentScale, argb);
    }

    /**
     * The id of the keyboard/gamepad-focused widget, or null.
     * The game reads this only for debugging; the widgets
     * themselves draw the focus ring.
     */
    public String focusedId() {
        return focusedId;
    }

    /**
     * True while a text field is being typed into — the game
     * suspends its actions while this is true (Chapter 08
     * §8.2: text input suspends game actions), so typing in a
     * field never also jumps or pauses.
     */
    public boolean isTextInputActive() {
        return focusedTextField != null;
    }

    /** Registers a focusable widget for this frame; true when it is the focused one. */
    private boolean registerFocusable(String id) {
        if (!focusOrder.contains(id)) {
            focusOrder.add(id);
        }
        return id.equals(focusedId);
    }

    /** Moves the keyboard/gamepad focus by {@code direction} (+1 next, -1 previous), wrapping. */
    private void moveFocus(int direction) {
        if (lastFocusOrder.isEmpty()) {
            return;
        }
        int index = focusedId == null ? -1 : lastFocusOrder.indexOf(focusedId);
        if (index < 0) {
            index = direction > 0 ? -1 : 0;
        }
        int next = (index + direction + lastFocusOrder.size()) % lastFocusOrder.size();
        focusedId = lastFocusOrder.get(next);
        focusVisible = true;
        // Tabbing away from a text field cancels the edit, the
        // same as clicking away does.
        if (focusedTextField != null && !focusedId.equals(focusedTextField)) {
            focusedTextField = null;
        }
    }

    /** Applies this frame's navigation keys to the focus, from the previous frame's order. */
    private void handleNavKeys() {
        boolean next = input.keysPressed().contains("TAB") && !input.shiftDown()
                || input.keysPressed().contains("DOWN") || nav.down();
        boolean previous = input.keysPressed().contains("TAB") && input.shiftDown()
                || input.keysPressed().contains("UP") || nav.up();
        if (next) {
            moveFocus(1);
        } else if (previous) {
            moveFocus(-1);
        }
    }

    /** Draws the focus ring around a focused widget (keyboard/gamepad focus only). */
    private void drawFocusRing(UiRect rect) {
        putRect(rect.x() - 2, rect.y() - 2, rect.width() + 4, 1, focusColour);
        putRect(rect.x() - 2, rect.y() + rect.height() + 1, rect.width() + 4, 1, focusColour);
        putRect(rect.x() - 2, rect.y() - 1, 1, rect.height() + 2, focusColour);
        putRect(rect.x() + rect.width() + 1, rect.y() - 1, 1, rect.height() + 2, focusColour);
    }

    /** True when the focused widget should activate on Enter/Space/confirm this frame. */
    private boolean keyActivated(boolean focused) {
        return focused && focusVisible
                && (input.keysPressed().contains("ENTER") || input.keysPressed().contains("SPACE")
                || nav.confirm());
    }

    /** A mouse click on a focusable widget focuses it (and hides the keyboard focus ring). */
    private void focusOnClick(String id, boolean hovered) {
        if (hovered && input.leftClicked()) {
            focusedId = id;
            focusVisible = false;
        }
    }

    /**
     * Injects real text measurement (the SDF font atlas, via the
     * renderer). Until then {@link #textWidth} estimates, so
     * headless unit tests still work.
     */
    public void setTextMetrics(TextMetrics textMetrics) {
        this.textMetrics = textMetrics;
    }

    /**
     * The width of {@code text} at {@code sizePx}, in logical
     * pixels: measured when metrics were injected (at the
     * scaled size, divided back down), otherwise the old
     * {@code length * 8} estimate at 14 px, scaled by size.
     * Never negative.
     */
    public float textWidth(String text, float sizePx) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        if (textMetrics != null) {
            return textMetrics.textWidth(text, sizePx * contentScale) / contentScale;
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
        beginFrame(input, UiNav.idle());
    }

    /** Starts a frame with navigation edges (keyboard/gamepad) as well as raw input. */
    public void beginFrame(UiInput input, UiNav nav) {
        this.input = input;
        this.nav = nav == null ? UiNav.idle() : nav;
        this.drawList = new UiDrawList();
        this.hoveredTooltip = null;
        this.focusOrder.clear();
        if (openPanels != 0) {
            throw new IllegalStateException("A panel was not closed with endPanel() last frame");
        }
        handleNavKeys();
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
        lastFocusOrder = java.util.List.copyOf(focusOrder);
        focusOrder.clear();
        if (focusedId != null && !lastFocusOrder.contains(focusedId)) {
            focusedId = null;
        }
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
        putClip(effective.x(), effective.y(), effective.width(), effective.height());
    }

    /** Pops the scissor rect pushed by the matching {@link #pushClip}. */
    public void popClip() {
        if (clipStack.isEmpty()) {
            throw new IllegalStateException("popClip() called with no clip pushed");
        }
        clipStack.pop();
        UiRect outer = clipStack.peek();
        if (outer == null) {
            putClipClear();
        } else {
            putClip(outer.x(), outer.y(), outer.width(), outer.height());
        }
    }

    /**
     * A straight line, for the editor gizmo's axes (Chapter 04
     * §4.3). Recorded, not drawn — the renderer turns it into a
     * rotated quad.
     */
    public void line(float x1, float y1, float x2, float y2, float thickness, int argb) {
        putLine(x1, y1, x2, y2, thickness, argb);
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
        if (rect.contains(mouseX(), mouseY())) {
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
                if (optionRects.get(index).contains(mouseX(), mouseY())) {
                    openDropdown = null;
                    dropdownOptions.remove(id);
                    return new DropdownEdit(options.get(index), true);
                }
            }
            if (!rect.contains(mouseX(), mouseY())) {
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
                UiRect option = new UiRect(rect.x(), rect.y() + (index + 1) * rowHeightPx,
                        rect.width(), rowHeightPx);
                rects.add(option);
                popupCommands.add(rectCommand(option.x(), option.y(),
                        option.width(), option.height(),
                        options.get(index).equals(current) ? buttonActiveBg : buttonBg));
                popupCommands.add(textCommand(option.x() + paddingPx,
                        option.y() + (rowHeightPx - textSizePx) / 2,
                        options.get(index), textSizePx, textColour));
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
                    || (input.leftClicked() && !rect.contains(mouseX(), mouseY()));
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
            boolean hovered = rect.contains(mouseX(), mouseY());
            if (drag == null && hovered && input.leftClicked()) {
                drag = new NumberDrag(mouseX(), value, false);
                numberDrags.put(id, drag);
            }
            if (drag != null) {
                float dx = mouseX() - drag.startMouseX();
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
        putText(rect.x(), rect.y() + (rect.height() - textSizePx) / 2,
                label, textSizePx, textColour);
        // Measured, like the slider's: the old 40%-of-width slot
        // sliced labels exactly as it sliced "Speed" (2026-12-07
        // editor UI review finding 2).
        float labelWidth = Math.min(textWidth(label, textSizePx) + paddingPx,
                rect.width() * 0.6f);
        UiRect field = new UiRect(rect.x() + labelWidth, rect.y(),
                Math.max(0, rect.width() - labelWidth), rect.height());
        putRect(field.x(), field.y(), field.width(), field.height(),
                focused ? textFieldBg : sliderTrackBg);
        String text = focused ? numberTexts.getOrDefault(id, formatNumber(value)) + "|"
                : formatNumber(shown);
        putText(field.x() + 4, field.y() + (field.height() - textSizePx) / 2,
                text, textSizePx, textColour);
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
        putRect(rect.x(), rect.y(), rect.width(), rect.height(), argb);
    }

    /** Draws an image file (a thumbnail PNG) in UI space. A missing file draws nothing. */
    public void image(String imagePath, float x, float y, float width, float height) {
        putImage(x, y, width, height, imagePath);
    }

    /**
     * A text label at (x, y) — y is the top of the text. Draws
     * only; returns nothing.
     */
    public void label(String text, float x, float y) {
        label(text, x, y, textSizePx, textColour);
    }

    /** A label with an explicit size and colour. */
    public void label(String text, float x, float y, float sizePx, int argb) {
        putText(x, y, text, sizePx, argb);
    }

    /**
     * A button. Returns true only on the frame the mouse is
     * released inside it, having been pressed inside it first —
     * a press that drags out and releases elsewhere is not a
     * click — or on the frame Enter/Space/confirm fires while
     * the button holds the keyboard/gamepad focus. The label
     * is drawn centred (2026-12-07 editor UI review:
     * left-aligned labels hugged the button edge).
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
        boolean focused = registerFocusable(id);
        boolean hovered = enabled && rect.contains(mouseX(), mouseY());
        boolean wasPressed = pressed.getOrDefault(id, false);
        if (hovered && input.leftClicked()) {
            pressed.put(id, true);
            wasPressed = true;
        }
        focusOnClick(id, hovered);
        boolean clicked = false;
        if (wasPressed && input.leftReleased()) {
            clicked = hovered;
            pressed.remove(id);
        }
        if (enabled && keyActivated(focused)) {
            clicked = true;
        }
        int bg = !enabled ? panelBg
                : wasPressed && input.leftDown() ? buttonActiveBg
                : hovered ? buttonHoverBg : buttonBg;
        putRect(rect.x(), rect.y(), rect.width(), rect.height(), bg);
        if (focused && focusVisible) {
            drawFocusRing(rect);
        }
        drawCentredText(label, rect, textSizePx, enabled ? textColour : textDimColour);
        return clicked;
    }

    /**
     * A toggle (Chapter 08 §8.2): a switch with a label.
     * Returns the NEW value — toggled on the frame the mouse
     * is released inside it (having been pressed inside it
     * first) or Enter/Space/confirm fires while it holds the
     * focus. This is the one convention: buttons return click
     * state, toggles and sliders return the new value.
     */
    public boolean toggle(String id, String label, boolean value, UiRect rect) {
        boolean focused = registerFocusable(id);
        boolean hovered = rect.contains(mouseX(), mouseY());
        boolean wasPressed = pressed.getOrDefault(id, false);
        if (hovered && input.leftClicked()) {
            pressed.put(id, true);
            wasPressed = true;
        }
        focusOnClick(id, hovered);
        boolean clicked = false;
        if (wasPressed && input.leftReleased()) {
            clicked = hovered;
            pressed.remove(id);
        }
        if (keyActivated(focused)) {
            clicked = true;
        }
        float trackWidth = 36;
        float trackHeight = 18;
        float trackX = rect.x();
        float trackY = rect.y() + (rect.height() - trackHeight) / 2;
        putRect(trackX, trackY, trackWidth, trackHeight, value ? accentBg : buttonBg);
        float knobX = value ? trackX + trackWidth - 16 : trackX + 2;
        putRect(knobX, trackY + 2, 14, 14, textColour);
        putText(trackX + trackWidth + 8, rect.y() + (rect.height() - textSizePx) / 2,
                label, textSizePx, textColour);
        if (focused && focusVisible) {
            drawFocusRing(new UiRect(trackX - 2, trackY - 2, trackWidth + 4, trackHeight + 4));
        }
        return clicked ? !value : value;
    }

    /**
     * A toggle button: same click behaviour as {@link #button},
     * but the active state is a highlighted background, never
     * "[ ]" brackets in the label — brackets change the label
     * width, so toggling a mode shifted the buttons after it
     * (2026-12-07 editor UI review finding 5). A segmented
     * control, not the toggle widget: it returns click state,
     * like every button.
     */
    public boolean toggleButton(String id, String label, UiRect rect, boolean active) {
        boolean focused = registerFocusable(id);
        boolean hovered = rect.contains(mouseX(), mouseY());
        boolean wasPressed = pressed.getOrDefault(id, false);
        if (hovered && input.leftClicked()) {
            pressed.put(id, true);
            wasPressed = true;
        }
        focusOnClick(id, hovered);
        boolean clicked = false;
        if (wasPressed && input.leftReleased()) {
            clicked = hovered;
            pressed.remove(id);
        }
        if (keyActivated(focused)) {
            clicked = true;
        }
        int bg = wasPressed && input.leftDown() ? buttonActiveBg
                : active ? buttonActiveBg
                : hovered ? buttonHoverBg : buttonBg;
        putRect(rect.x(), rect.y(), rect.width(), rect.height(), bg);
        if (focused && focusVisible) {
            drawFocusRing(rect);
        }
        drawCentredText(label, rect, textSizePx, textColour);
        return clicked;
    }

    /**
     * An accent button: the Play button, which must read as the
     * primary action instead of one of fifteen identical grey
     * buttons (2026-12-07 editor UI review finding 5).
     */
    public boolean accentButton(String id, String label, UiRect rect) {
        boolean focused = registerFocusable(id);
        boolean hovered = rect.contains(mouseX(), mouseY());
        boolean wasPressed = pressed.getOrDefault(id, false);
        if (hovered && input.leftClicked()) {
            pressed.put(id, true);
            wasPressed = true;
        }
        focusOnClick(id, hovered);
        boolean clicked = false;
        if (wasPressed && input.leftReleased()) {
            clicked = hovered;
            pressed.remove(id);
        }
        if (keyActivated(focused)) {
            clicked = true;
        }
        int bg = wasPressed && input.leftDown() ? accentBg
                : hovered ? accentHoverBg : accentBg;
        putRect(rect.x(), rect.y(), rect.width(), rect.height(), bg);
        if (focused && focusVisible) {
            drawFocusRing(rect);
        }
        drawCentredText(label, rect, textSizePx, textColour);
        return clicked;
    }

    /**
     * Draws a triangle outline centred at (cx, cy) with the
     * given half-size — the mesh type glyph in the outliner.
     * Drawn shapes replace the "[M] o" text glyphs the 2026-12-07
     * editor UI review called cryptic (finding 6).
     */
    public void drawTriangleGlyph(float cx, float cy, float size, int argb) {
        putLine(cx, cy - size, cx + size, cy + size, 1, argb);
        putLine(cx + size, cy + size, cx - size, cy + size, 1, argb);
        putLine(cx - size, cy + size, cx, cy - size, 1, argb);
    }

    /** Draws a diamond outline centred at (cx, cy) — the light type glyph. */
    public void drawDiamondGlyph(float cx, float cy, float size, int argb) {
        putLine(cx, cy - size, cx + size, cy, 1, argb);
        putLine(cx + size, cy, cx, cy + size, 1, argb);
        putLine(cx, cy + size, cx - size, cy, 1, argb);
        putLine(cx - size, cy, cx, cy - size, 1, argb);
    }

    /** Draws a hollow square centred at (cx, cy) — the empty/camera type glyph. */
    public void drawSquareGlyph(float cx, float cy, float size, int argb) {
        putLine(cx - size, cy - size, cx + size, cy - size, 1, argb);
        putLine(cx + size, cy - size, cx + size, cy + size, 1, argb);
        putLine(cx + size, cy + size, cx - size, cy + size, 1, argb);
        putLine(cx - size, cy + size, cx - size, cy - size, 1, argb);
    }

    /**
     * Draws a visibility eye: a filled dot for a visible entity,
     * a hollow square with a slash for a hidden one — drawn,
     * not "[M] o", per the 2026-12-07 editor UI review (finding 6).
     */
    public void drawVisibilityGlyph(float cx, float cy, float size, boolean visible, int argb) {
        if (visible) {
            putRect(cx - size / 2, cy - size / 2, size, size, argb);
        } else {
            drawSquareGlyph(cx, cy, size, argb);
            putLine(cx - size, cy + size, cx + size, cy - size, 1, argb);
        }
    }

    /** Draws {@code text} centred in {@code rect} at the given size and colour. */
    public void drawCentredText(String text, UiRect rect, float sizePx, int argb) {
        if (text == null || text.isEmpty()) {
            return;
        }
        float textWidth = textWidth(text, sizePx);
        float x = rect.x() + Math.max(0, (rect.width() - textWidth) / 2);
        putText(x, rect.y() + (rect.height() - sizePx) / 2, text, sizePx, argb);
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
        return slider(id, label, value, min, max, rect, "x");
    }

    /**
     * A slider with a value suffix (Chapter 08 §8.2): the plain
     * {@link #slider} reads as a multiplier ("1x", the editor's
     * camera speed), but a volume slider reads as a percentage
     * ("80%") and a field-of-view as degrees ("60°"). The
     * suffix is display only; the returned value is unchanged.
     */
    public float slider(String id, String label, float value, float min, float max, UiRect rect,
                        String valueSuffix) {
        if (min >= max) {
            throw new IllegalArgumentException("A slider needs min < max, got " + min + " >= " + max);
        }
        boolean focused = registerFocusable(id);
        float clamped = Math.min(max, Math.max(min, value));
        float labelWidth = textWidth(label, textSizePx) + paddingPx;
        String valueText = formatNumber(clamped) + (valueSuffix == null ? "" : valueSuffix);
        float valueWidth = textWidth(valueText, textSizePx) + paddingPx;
        float gap = 6;
        UiRect track = new UiRect(rect.x() + labelWidth + gap, rect.y() + 6,
                Math.max(0, rect.width() - labelWidth - valueWidth - 2 * gap - 8),
                rect.height() - 12);
        putText(rect.x(), rect.y() + (rect.height() - textSizePx) / 2,
                label, textSizePx, textColour);
        // Border first, then the track inside it, so the track
        // reads as a control even when the fill is ~0 px wide.
        putRect(track.x() - 1, track.y() - 1, track.width() + 2, track.height() + 2,
                sliderBorderColour);
        putRect(track.x(), track.y(), track.width(), track.height(), sliderTrackBg);
        float fraction = (clamped - min) / (max - min);
        putRect(track.x(), track.y(), track.width() * fraction, track.height(), sliderFillColour);
        float handleX = track.x() + track.width() * fraction - 5;
        putRect(handleX, track.y() - 3, 10, track.height() + 6, textColour);
        putText(track.right() + gap,
                rect.y() + (rect.height() - textSizePx) / 2, valueText, textSizePx, textColour);
        if (focused && focusVisible) {
            drawFocusRing(rect);
        }

        boolean hovered = track.contains(mouseX(), mouseY());
        boolean wasDragging = dragging.getOrDefault(id, false);
        if (hovered && input.leftClicked()) {
            dragging.put(id, true);
            wasDragging = true;
        }
        focusOnClick(id, hovered);
        if (wasDragging && !input.leftDown()) {
            dragging.remove(id);
            wasDragging = false;
        }
        if (wasDragging) {
            float at = track.width() <= 0 ? 0
                    : (mouseX() - track.x()) / track.width();
            return Math.min(max, Math.max(min, min + at * (max - min)));
        }
        // Keyboard/gamepad: Left/Right (or nav) steps the value
        // by a twentieth of the range while the slider holds the
        // focus — menus stay usable without a mouse.
        if (focused && focusVisible) {
            float step = (max - min) / 20;
            if (input.keysPressed().contains("LEFT") || nav.left()) {
                return Math.min(max, Math.max(min, clamped - step));
            }
            if (input.keysPressed().contains("RIGHT") || nav.right()) {
                return Math.min(max, Math.max(min, clamped + step));
            }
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
        putRect(rect.x(), rect.y(), rect.width(), rect.height(), panelBg);
        putRect(rect.x(), rect.y(), rect.width(), titleBarHeightPx, panelTitleBg);
        putText(rect.x() + paddingPx, rect.y() + (titleBarHeightPx - titleTextSizePx) / 2,
                title, titleTextSizePx, textColour);
        openPanels++;
        UiRect content = new UiRect(rect.x() + paddingPx, rect.y() + titleBarHeightPx + paddingPx,
                Math.max(0, rect.width() - 2 * paddingPx),
                Math.max(0, rect.height() - titleBarHeightPx - 2 * paddingPx));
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
        putRect(rect.x(), rect.y(), rect.width(), rect.height(), panelBg);
        openPanels++;
        UiRect content = new UiRect(rect.x() + paddingPx, rect.y() + paddingPx,
                Math.max(0, rect.width() - 2 * paddingPx),
                Math.max(0, rect.height() - 2 * paddingPx));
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
     * Opens a scrollable panel (Chapter 08 §8.2): like
     * {@link #panel}, but the content is taller than the panel
     * and the mouse wheel scrolls it — the fix for ADR 0015's
     * known limitation (the details panel's overflow showed as
     * a cut-off instead of a spill). The caller lays out in
     * logical content coordinates (taller than the panel) and
     * closes with {@link #endScrollPanel(float)}, passing the
     * bottom y its content reached; the scroll range comes
     * from the previous frame's content height, so the first
     * frame cannot scroll yet. The wheel scrolls only while
     * the mouse is over the panel, one row per wheel step.
     * Scrollable panels do not nest.
     */
    public UiRect beginScrollPanel(String id, String title, UiRect rect) {
        putRect(rect.x(), rect.y(), rect.width(), rect.height(), panelBg);
        putRect(rect.x(), rect.y(), rect.width(), titleBarHeightPx, panelTitleBg);
        putText(rect.x() + paddingPx, rect.y() + (titleBarHeightPx - titleTextSizePx) / 2,
                title, titleTextSizePx, textColour);
        openPanels++;
        UiRect content = new UiRect(rect.x() + paddingPx, rect.y() + titleBarHeightPx + paddingPx,
                Math.max(0, rect.width() - 2 * paddingPx),
                Math.max(0, rect.height() - titleBarHeightPx - 2 * paddingPx));
        pushClip(content);
        float maxScroll = Math.max(0, scrollContentHeights.getOrDefault(id, 0f) - content.height());
        float offset = Math.min(maxScroll, Math.max(0, scrollOffsets.getOrDefault(id, 0f)));
        if (rect.contains(mouseX(), mouseY()) && input.scrollY() != 0) {
            offset = Math.min(maxScroll, Math.max(0, offset - input.scrollY() * rowHeightPx));
            scrollOffsets.put(id, offset);
        }
        scrollStack.push(new ScrollFrame(id, offset, content.y()));
        return content;
    }

    /** Closes a scrollable panel, recording this frame's content height for the next frame. */
    public void endScrollPanel(float contentBottomY) {
        if (openPanels == 0 || scrollStack.isEmpty()) {
            throw new IllegalStateException("endScrollPanel() called with no scrollable panel open");
        }
        ScrollFrame frame = scrollStack.pop();
        scrollContentHeights.put(frame.id(), Math.max(0, contentBottomY - frame.contentTopY()));
        openPanels--;
        popClip();
    }

    /** The scroll offset of a scrollable panel, in logical pixels (0 until it has scrolled). */
    public float scrollOffset(String id) {
        return scrollOffsets.getOrDefault(id, 0f);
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
        boolean navFocused = registerFocusable(id);
        boolean hovered = rect.contains(mouseX(), mouseY());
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
        focusOnClick(id, hovered);
        // Keyboard/gamepad: Enter/confirm on the nav-focused
        // field starts typing in it. The Enter that starts
        // typing must not also commit it in the same frame.
        boolean startedTyping = false;
        if (navFocused && focusVisible && !id.equals(focusedTextField)
                && (input.keysPressed().contains("ENTER") || nav.confirm())) {
            focusedTextField = id;
            startedTyping = true;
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
            if (!startedTyping
                    && (input.keysPressed().contains("ENTER") || input.keysPressed().contains("ESCAPE"))) {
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
        putRect(rect.x(), rect.y(), rect.width(), rect.height(), textFieldBg);
        int border = focused ? textFieldFocusedBorder : textFieldBorderColour;
        putRect(rect.x(), rect.y(), rect.width(), 1, border);
        putRect(rect.x(), rect.y() + rect.height() - 1, rect.width(), 1, border);
        putRect(rect.x(), rect.y(), 1, rect.height(), border);
        putRect(rect.x() + rect.width() - 1, rect.y(), 1, rect.height(), border);
        if (navFocused && focusVisible && !focused) {
            drawFocusRing(rect);
        }
        String shown = current.isEmpty() && !focused ? "" : current;
        if (shown.isEmpty() && !focused && placeholder != null && !placeholder.isEmpty()) {
            putText(rect.x() + 4, rect.y() + (rect.height() - textSizePx) / 2,
                    placeholder, textSizePx, textDimColour);
        } else {
            putText(rect.x() + 4, rect.y() + (rect.height() - textSizePx) / 2,
                    focused ? shown + "|" : shown, textSizePx, textColour);
        }
        return current;
    }

    /** The id of the focused text field, or null. */
    public String focusedTextField() {
        return focusedTextField;
    }
}
