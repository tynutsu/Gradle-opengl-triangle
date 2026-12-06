package editor;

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
        String newLog = Files.readString(log).substring((int) Math.min(logOffset, Files.size(log)));
        assertTrue(newLog.contains("Starting editor"),
                "The editor should log its startup");
    }
}
