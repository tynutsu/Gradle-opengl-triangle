package ui.minimal;

/**
 * A rectangle in UI space: pixels, origin at the top-left of the
 * window, y growing downwards (Chapter 04 §4.2, ui-minimal).
 * Immutable; the layout code hands rects to the widgets, the
 * widgets never mutate them.
 */
public record UiRect(float x, float y, float width, float height) {

    public UiRect {
        if (width < 0 || height < 0) {
            throw new IllegalArgumentException(
                    "A UI rect cannot have a negative size, got " + width + "x" + height);
        }
    }

    /** True when the point (in the same pixels, y-down) is inside this rect. */
    public boolean contains(float px, float py) {
        return px >= x && px < x + width && py >= y && py < y + height;
    }

    /** This rect shrunk by the given inset on every side. */
    public UiRect inset(float amount) {
        return new UiRect(x + amount, y + amount,
                Math.max(0, width - 2 * amount), Math.max(0, height - 2 * amount));
    }

    /** This rect with its top {@code amount} pixels removed. */
    public UiRect below(float amount) {
        return new UiRect(x, y + amount, width, Math.max(0, height - amount));
    }

    /** The right edge, for splitter and column arithmetic. */
    public float right() {
        return x + width;
    }

    /** The bottom edge. */
    public float bottom() {
        return y + height;
    }
}
