package editor;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the undo stack (Chapter 04 §4.5) — no scene, no GL.
 * Fails if execute/undo/redo, the 100-deep limit, or a failed
 * command's effect on the stack is wrong.
 */
@Tag("unit")
public class UndoStackTest {

    /** A command that counts executions and undos. */
    private static final class CountingCommand implements EditorCommand {
        int executions;
        int undos;
        final String label;
        boolean failOnExecute;

        CountingCommand(String label) {
            this.label = label;
        }

        @Override
        public void execute() {
            if (failOnExecute) {
                throw new IllegalStateException("cannot execute");
            }
            executions++;
        }

        @Override
        public void undo() {
            undos++;
        }

        @Override
        public String label() {
            return label;
        }
    }

    @Test
    void executeUndoRedoRoundTrip() {
        UndoStack stack = new UndoStack();
        CountingCommand command = new CountingCommand("Do a thing");
        stack.execute(command);
        assertEquals(1, command.executions);
        assertTrue(stack.canUndo());
        assertFalse(stack.canRedo());
        assertEquals("Do a thing", stack.undoLabel());

        stack.undo();
        assertEquals(1, command.undos);
        assertFalse(stack.canUndo());
        assertTrue(stack.canRedo());
        assertEquals("Do a thing", stack.redoLabel());

        stack.redo();
        assertEquals(2, command.executions);
        assertTrue(stack.canUndo());
        assertFalse(stack.canRedo());
    }

    @Test
    void undoAndRedoOnAnEmptyStackAreNoOps() {
        UndoStack stack = new UndoStack();
        stack.undo();
        stack.redo();
        assertFalse(stack.canUndo());
        assertFalse(stack.canRedo());
        assertEquals("", stack.undoLabel());
        assertEquals("", stack.redoLabel());
    }

    @Test
    void aNewCommandClearsTheRedoStack() {
        UndoStack stack = new UndoStack();
        CountingCommand first = new CountingCommand("First");
        CountingCommand second = new CountingCommand("Second");
        stack.execute(first);
        stack.undo();
        assertTrue(stack.canRedo());
        stack.execute(second);
        assertFalse(stack.canRedo());
        assertEquals("Second", stack.undoLabel());
    }

    @Test
    void overflowDropsTheOldestCommand() {
        UndoStack stack = new UndoStack();
        for (int index = 0; index < UndoStack.MAX_DEPTH + 1; index++) {
            stack.execute(new CountingCommand("Command " + index));
        }
        assertEquals(UndoStack.MAX_DEPTH, stack.depth());
        assertEquals("Command " + UndoStack.MAX_DEPTH, stack.undoLabel());
        // Undoing everything reaches Command 1, never Command 0.
        for (int index = 0; index < UndoStack.MAX_DEPTH; index++) {
            stack.undo();
        }
        assertFalse(stack.canUndo());
        assertEquals("Command 1", stack.redoLabel());
    }

    @Test
    void aFailedCommandIsNotPushed() {
        UndoStack stack = new UndoStack();
        CountingCommand failing = new CountingCommand("Fails");
        failing.failOnExecute = true;
        assertThrows(IllegalStateException.class, () -> stack.execute(failing));
        assertEquals(0, stack.depth());
        assertFalse(stack.canUndo());
    }

    @Test
    void pushAppliedPushesWithoutExecuting() {
        UndoStack stack = new UndoStack();
        CountingCommand command = new CountingCommand("Dragged");
        stack.pushApplied(command);
        assertEquals(0, command.executions);
        assertEquals(1, stack.depth());
        assertEquals("Dragged", stack.undoLabel());
        stack.undo();
        assertEquals(1, command.undos);
    }

    @Test
    void clearEmptiesBothStacks() {
        UndoStack stack = new UndoStack();
        stack.execute(new CountingCommand("One"));
        stack.undo();
        stack.clear();
        assertFalse(stack.canUndo());
        assertFalse(stack.canRedo());
        assertEquals(0, stack.depth());
    }
}
