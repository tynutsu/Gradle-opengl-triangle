package ui;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * The UI theme (Chapter 08 §8.5, Issue 17): the single place
 * that defines the widget palette and sizes. The game reads
 * {@code assets/ui/theme.json}; the editor reads
 * {@code assets/ui/theme-dark.json}, the dark variant — today
 * the same palette, kept as a separate file so the editor can
 * diverge without touching the game. {@link UiContext} reads
 * its colours and sizes from a Theme, never from literals.
 *
 * <p>A missing or corrupt file is the compiled-in defaults
 * (identical to the shipped theme.json) plus a WARN — a bad
 * theme file must never stop the game or the editor from
 * starting. Colours in JSON are {@code "#RRGGBB"} strings.
 */
public final class Theme {

    private static final Logger LOGGER = LoggerFactory.getLogger(Theme.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** Focus-ring colour: a light blue that reads on both dark panels and the game. */
    public static final int DEFAULT_FOCUS = 0xFF7FB3FF;
    /** Red vignette colour (alpha set by the HUD). */
    public static final int DEFAULT_DANGER = 0xFFFF5555;

    private final int panelBg;
    private final int panelTitleBg;
    private final int buttonBg;
    private final int buttonHoverBg;
    private final int buttonActiveBg;
    private final int sliderTrackBg;
    private final int sliderFill;
    private final int textFieldBg;
    private final int textFieldFocusedBorder;
    private final int splitterBg;
    private final int text;
    private final int textDim;
    private final int accentBg;
    private final int accentHoverBg;
    private final int sliderBorder;
    private final int textFieldBorder;
    private final int focus;
    private final float titleBarHeight;
    private final float rowHeight;
    private final float textSize;
    private final float titleTextSize;
    private final float bodyTextSize;
    private final float captionTextSize;
    private final float padding;

    private Theme(int panelBg, int panelTitleBg, int buttonBg, int buttonHoverBg,
                  int buttonActiveBg, int sliderTrackBg, int sliderFill, int textFieldBg,
                  int textFieldFocusedBorder, int splitterBg, int text, int textDim,
                  int accentBg, int accentHoverBg, int sliderBorder, int textFieldBorder,
                  int focus, float titleBarHeight, float rowHeight, float textSize,
                  float titleTextSize, float bodyTextSize, float captionTextSize, float padding) {
        this.panelBg = panelBg;
        this.panelTitleBg = panelTitleBg;
        this.buttonBg = buttonBg;
        this.buttonHoverBg = buttonHoverBg;
        this.buttonActiveBg = buttonActiveBg;
        this.sliderTrackBg = sliderTrackBg;
        this.sliderFill = sliderFill;
        this.textFieldBg = textFieldBg;
        this.textFieldFocusedBorder = textFieldFocusedBorder;
        this.splitterBg = splitterBg;
        this.text = text;
        this.textDim = textDim;
        this.accentBg = accentBg;
        this.accentHoverBg = accentHoverBg;
        this.sliderBorder = sliderBorder;
        this.textFieldBorder = textFieldBorder;
        this.focus = focus;
        this.titleBarHeight = titleBarHeight;
        this.rowHeight = rowHeight;
        this.textSize = textSize;
        this.titleTextSize = titleTextSize;
        this.bodyTextSize = bodyTextSize;
        this.captionTextSize = captionTextSize;
        this.padding = padding;
    }

    /** The compiled-in defaults — identical to the shipped {@code assets/ui/theme.json}. */
    public static Theme defaults() {
        return new Theme(0xFF2A2D34, 0xFF1E2026, 0xFF3A3F4A, 0xFF4A5060, 0xFF5A6A8A,
                0xFF1E2026, 0xFF5A8AC6, 0xFF1E2026, 0xFF5A8AC6, 0xFF3A3F4A,
                0xFFE8E8E8, 0xFFC8C8C8, 0xFF2E7D5B, 0xFF359668, 0xFF5A6A8A, 0xFF4A5060,
                DEFAULT_FOCUS, 24, 24, 14, 14, 13, 12, 8);
    }

    /** The editor's dark variant — today the same palette as the game theme. */
    public static Theme darkEditor() {
        return defaults();
    }

    /**
     * Loads a theme from a JSON file, falling back to
     * {@link #defaults()} (with a WARN) when the file is
     * missing or cannot be parsed. Unknown keys are ignored.
     */
    public static Theme load(Path path) {
        if (path == null || !Files.exists(path)) {
            if (path != null) {
                LOGGER.warn("Theme file {} is missing; using the built-in theme", path);
            }
            return defaults();
        }
        try {
            JsonNode root = MAPPER.readTree(path.toFile());
            Theme base = defaults();
            return new Theme(
                    colour(root, "panelBg", base.panelBg),
                    colour(root, "panelTitleBg", base.panelTitleBg),
                    colour(root, "buttonBg", base.buttonBg),
                    colour(root, "buttonHoverBg", base.buttonHoverBg),
                    colour(root, "buttonActiveBg", base.buttonActiveBg),
                    colour(root, "sliderTrackBg", base.sliderTrackBg),
                    colour(root, "sliderFill", base.sliderFill),
                    colour(root, "textFieldBg", base.textFieldBg),
                    colour(root, "textFieldFocusedBorder", base.textFieldFocusedBorder),
                    colour(root, "splitterBg", base.splitterBg),
                    colour(root, "text", base.text),
                    colour(root, "textDim", base.textDim),
                    colour(root, "accentBg", base.accentBg),
                    colour(root, "accentHoverBg", base.accentHoverBg),
                    colour(root, "sliderBorder", base.sliderBorder),
                    colour(root, "textFieldBorder", base.textFieldBorder),
                    colour(root, "focus", base.focus),
                    size(root, "titleBarHeight", base.titleBarHeight),
                    size(root, "rowHeight", base.rowHeight),
                    size(root, "textSize", base.textSize),
                    size(root, "titleTextSize", base.titleTextSize),
                    size(root, "bodyTextSize", base.bodyTextSize),
                    size(root, "captionTextSize", base.captionTextSize),
                    size(root, "padding", base.padding));
        } catch (IOException e) {
            LOGGER.warn("Could not read theme {} ({}); using the built-in theme",
                    path, e.getMessage());
            return defaults();
        }
    }

    private static int colour(JsonNode root, String key, int fallback) {
        JsonNode node = root.get(key);
        if (node == null || !node.isTextual()) {
            return fallback;
        }
        String value = node.asText().trim();
        try {
            if (value.startsWith("#")) {
                int rgb = Integer.parseInt(value.substring(1), 16);
                return 0xFF000000 | rgb;
            }
            return (int) Long.parseLong(value, 16);
        } catch (NumberFormatException e) {
            LOGGER.warn("Theme colour '{}' is not a hex colour; using the default", value);
            return fallback;
        }
    }

    private static float size(JsonNode root, String key, float fallback) {
        JsonNode node = root.get(key);
        return node != null && node.isNumber() ? (float) node.asDouble(fallback) : fallback;
    }

    public int panelBg() {
        return panelBg;
    }

    public int panelTitleBg() {
        return panelTitleBg;
    }

    public int buttonBg() {
        return buttonBg;
    }

    public int buttonHoverBg() {
        return buttonHoverBg;
    }

    public int buttonActiveBg() {
        return buttonActiveBg;
    }

    public int sliderTrackBg() {
        return sliderTrackBg;
    }

    public int sliderFill() {
        return sliderFill;
    }

    public int textFieldBg() {
        return textFieldBg;
    }

    public int textFieldFocusedBorder() {
        return textFieldFocusedBorder;
    }

    public int splitterBg() {
        return splitterBg;
    }

    public int text() {
        return text;
    }

    public int textDim() {
        return textDim;
    }

    public int accentBg() {
        return accentBg;
    }

    public int accentHoverBg() {
        return accentHoverBg;
    }

    public int sliderBorder() {
        return sliderBorder;
    }

    public int textFieldBorder() {
        return textFieldBorder;
    }

    public int focus() {
        return focus;
    }

    public float titleBarHeight() {
        return titleBarHeight;
    }

    public float rowHeight() {
        return rowHeight;
    }

    public float textSize() {
        return textSize;
    }

    public float titleTextSize() {
        return titleTextSize;
    }

    public float bodyTextSize() {
        return bodyTextSize;
    }

    public float captionTextSize() {
        return captionTextSize;
    }

    public float padding() {
        return padding;
    }

    @Override
    public String toString() {
        return String.format(Locale.ROOT, "Theme[textSize=%.0f rowHeight=%.0f]", textSize, rowHeight);
    }
}
