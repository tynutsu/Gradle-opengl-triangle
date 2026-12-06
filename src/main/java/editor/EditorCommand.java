package editor;

/**
 * One editor mutation (Chapter 04 §4.5): every change to the
 * scene goes through a command, so undo/redo covers every
 * mutation and there is no code path that changes the scene
 * without going through undo.
 *
 * <p>A command is transactional in the same sense as scene
 * loading: {@link #execute()} validates first, then mutates. A
 * command that fails halfway must leave the scene unchanged —
 * the stack only pushes a command whose {@code execute()} ran
 * cleanly, so a failed command is never undoable into a broken
 * state. {@link #undo()} reverses exactly what {@code execute()}
 * did, and a second {@code execute()} after an undo redoes it.
 */
public interface EditorCommand {

    /**
     * Applies the change. Validates first (unknown entity,
     * duplicate name, a reparent that would cycle, …) and
     * throws {@link IllegalStateException} or
     * {@link IllegalArgumentException} without mutating
     * anything when the change cannot be applied.
     */
    void execute();

    /** Reverses {@link #execute()} exactly. */
    void undo();

    /**
     * The label the Edit menu shows, e.g. "Undo Move Wall" —
     * a verb and the thing it acted on, never a bare "Undo".
     */
    String label();
}
