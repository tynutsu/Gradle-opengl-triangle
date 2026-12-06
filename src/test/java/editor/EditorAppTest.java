package editor;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Smoke layer: the editor starts with {@code --editor}, creates
 * a window, runs frames and exits cleanly — the same bar as the
 * game's SmokeTest, for the editor mode. Needs a display: run
 * under xvfb-run on headless Linux.
 */
@Tag("smoke")
public class EditorAppTest {

    @Test
    void editorStartsDrawsFramesAndExitsCleanly() throws Exception {
        Path log = Paths.get("logs", "engine.log");
        long logOffset = Files.exists(log) ? Files.size(log) : 0;

        AtomicReference<Throwable> failure = new AtomicReference<>();
        Thread app = new Thread(
                () -> EditorApp.run(new String[]{"--editor", "assets/scenes/triangle.scene.json"}),
                "editor-smoke-main");
        app.setDaemon(true);
        app.setUncaughtExceptionHandler((thread, error) -> failure.set(error));
        app.start();

        long deadline = System.currentTimeMillis() + 15_000;
        while (!EditorApp.isDisplayCreated() && System.currentTimeMillis() < deadline) {
            if (failure.get() != null) {
                break;
            }
            Thread.sleep(100);
        }
        assertNull(failure.get(), "The editor should not throw an uncaught exception");
        assertTrue(EditorApp.isDisplayCreated(), "The editor should create a window within 15 s");
        Thread.sleep(1_000);
        EditorApp.requestClose();

        app.join(15_000);
        assertFalse(app.isAlive(), "The editor should exit after the window is asked to close");
        assertNull(failure.get(), "The editor should not throw an uncaught exception");

        assertTrue(Files.exists(log), "A run should write logs/engine.log");
        // The offset is a byte offset (Files.size), so slice
        // bytes, not chars: the log holds multi-byte characters
        // (em dashes in WARN lines), and a char substring from
        // a byte offset lands past the run's first lines.
        byte[] bytes = Files.readAllBytes(log);
        int offset = (int) Math.min(logOffset, bytes.length);
        String newLog = new String(bytes, offset, bytes.length - offset, StandardCharsets.UTF_8);
        assertTrue(newLog.contains("Starting editor"),
                "The editor should log its startup");
    }
}
