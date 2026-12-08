package ui.minimal;

/**
 * How wide a string is, in pixels, at a given text size — the
 * measurement the UI toolkit sizes buttons and truncates labels
 * with. The real implementation is the SDF font atlas
 * ({@code renderEngine.SdfFontAtlas#textWidth}); the context
 * falls back to a per-character estimate when none is injected,
 * so headless unit tests still work.
 */
@FunctionalInterface
public interface TextMetrics {

    /** The width of {@code text} rendered at {@code sizePx} pixels. */
    float textWidth(String text, float sizePx);
}
