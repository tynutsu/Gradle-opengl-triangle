package editor;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * The editor's undo stack (Chapter 04 §4.5): one stack, 100
 * commands deep, shared by every mutation — gizmo drags, details
 * edits, outliner reparenting, adds and deletes. A gizmo drag is
 * one command, not one per frame of the drag: the drag accumulates
 * deltas and commits on mouse release.
 *
 * <p>When the stack overflows the oldest command is dropped. The
 * undo/redo labels name what will be undone or redone ("Undo Move
 * Wall"), so the Edit menu always says what it is about to do.
 */
public final class UndoStack {

    /** How deep the stack goes (Chapter 04 §4.5: 100, configurable). */
    public static final int MAX_DEPTH = 100;

    private final Deque<EditorCommand> undoStack = new ArrayDeque<>();
    private final Deque<EditorCommand> redoStack = new ArrayDeque<>();

    /**
     * Runs a command and pushes it, clearing the redo stack. A
     * command whose {@code execute()} throws is not pushed — the
     * stack never holds a command that did not apply cleanly.
     */
    public void execute(EditorCommand command) {
        command.execute();
        undoStack.push(command);
        redoStack.clear();
        while (undoStack.size() > MAX_DEPTH) {
            undoStack.removeLast();
        }
    }

    /**
     * Pushes a command that is already applied (a drag or scrub
     * that mutated the scene live while it ran) without running
     * {@code execute()} again. The command must already hold the
     * before/after values; the stack still clears the redo stack
     * and still enforces the depth limit.
     */
    public void pushApplied(EditorCommand command) {
        undoStack.push(command);
        redoStack.clear();
        while (undoStack.size() > MAX_DEPTH) {
            undoStack.removeLast();
        }
    }

    /** Undoes the most recent command. A no-op when there is nothing to undo. */
    public void undo() {
        if (undoStack.isEmpty()) {
            return;
        }
        EditorCommand command = undoStack.pop();
        command.undo();
        redoStack.push(command);
    }

    /** Redoes the most recently undone command. A no-op when there is nothing to redo. */
    public void redo() {
        if (redoStack.isEmpty()) {
            return;
        }
        EditorCommand command = redoStack.pop();
        command.execute();
        undoStack.push(command);
    }

    /** True when there is something to undo. */
    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    /** True when there is something to redo. */
    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    /** The label of what {@link #undo()} would undo, or "" when there is nothing to undo. */
    public String undoLabel() {
        return undoStack.isEmpty() ? "" : undoStack.peek().label();
    }

    /** The label of what {@link #redo()} would redo, or "" when there is nothing to redo. */
    public String redoLabel() {
        return redoStack.isEmpty() ? "" : redoStack.peek().label();
    }

    /** The number of commands on the undo stack. */
    public int depth() {
        return undoStack.size();
    }

    /** Clears both stacks (a new scene, for example). */
    public void clear() {
        undoStack.clear();
        redoStack.clear();
    }
}
