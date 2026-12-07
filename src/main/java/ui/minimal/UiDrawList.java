package ui.minimal;

import java.util.ArrayList;
import java.util.List;

/**
 * What one UI frame draws: an ordered list of filled rects and
 * text strings, recorded by {@link UiContext} and consumed by the
 * renderer ({@code renderEngine.UiRenderer}). The toolkit itself
 * never touches the GPU — that is the whole point of the split:
 * the widgets are pure logic, unit-testable with scripted input,
 * and the renderer is the only place that knows about quads and
 * the SDF font atlas (Chapter 04 §4.2: "rendering is batched
 * quads + the Chapter 03 SDF font atlas").
 *
 * <p>Colours are ARGB ints ({@code 0xAARRGGBB}). Text {@code y} is
 * the top of the text, not the baseline — the renderer places the
 * baseline from the font ascent.
 */
public final class UiDrawList {

    /** One draw command. */
    public sealed interface Command permits Rect, Text, Line, Clip, ClipClear, Image {
    }

    /** A filled rectangle. */
    public record Rect(float x, float y, float width, float height, int argb) implements Command {
    }

    /** A text string, drawn at the given size. */
    public record Text(float x, float y, String text, float sizePx, int argb) implements Command {
    }

    /**
     * A straight line of the given thickness in pixels — the
     * editor gizmo's axes (Chapter 04 §4.3). The renderer draws
     * it as a rotated quad, so a diagonal line costs the same as
     * a rect.
     */
    public record Line(float x1, float y1, float x2, float y2, float thickness, int argb)
            implements Command {
    }

    /**
     * A scissor rect: every command after this one draws only
     * inside it, until a {@link ClipClear} or the next Clip.
     * Coordinates are UI pixels, y-down like everything else;
     * the renderer flips them for GL. Panels push one for their
     * content rect so an over-long label or row cannot spill
     * onto the panel below (the 2026-12-07 editor UI review:
     * nothing was clipped anywhere, so every overflow was
     * silent).
     */
    public record Clip(float x, float y, float width, float height) implements Command {
    }

    /** Clears the scissor rect set by the last {@link Clip}. */
    public record ClipClear() implements Command {
    }

    /**
     * A textured quad: the image file at {@code imagePath}
     * (repo-relative, e.g. a thumbnail under
     * {@code assets/.thumbnails/}) drawn into the rect. The
     * renderer loads and caches the texture; a file it cannot
     * load draws nothing (and logs once), never a crash.
     */
    public record Image(float x, float y, float width, float height, String imagePath)
            implements Command {
    }

    private final List<Command> commands = new ArrayList<>();

    /** Adds a filled rect. */
    public void addRect(float x, float y, float width, float height, int argb) {
        commands.add(new Rect(x, y, width, height, argb));
    }

    /** Adds a text string, {@code y} being the top of the text. */
    public void addText(float x, float y, String text, float sizePx, int argb) {
        commands.add(new Text(x, y, text, sizePx, argb));
    }

    /** Adds a line from (x1, y1) to (x2, y2), {@code thickness} pixels wide. */
    public void addLine(float x1, float y1, float x2, float y2, float thickness, int argb) {
        commands.add(new Line(x1, y1, x2, y2, thickness, argb));
    }

    /** Adds a scissor rect: later commands draw only inside it. */
    public void addClip(float x, float y, float width, float height) {
        commands.add(new Clip(x, y, width, height));
    }

    /** Clears the scissor rect set by the last {@link #addClip}. */
    public void addClipClear() {
        commands.add(new ClipClear());
    }

    /** Adds a textured quad for the image file at {@code imagePath}. */
    public void addImage(float x, float y, float width, float height, String imagePath) {
        commands.add(new Image(x, y, width, height, imagePath));
    }

    /** The commands in the order they were recorded (draw order). */
    public List<Command> commands() {
        return List.copyOf(commands);
    }

    /** The number of commands recorded. */
    public int size() {
        return commands.size();
    }

    /** True when nothing was recorded. */
    public boolean isEmpty() {
        return commands.isEmpty();
    }
}
