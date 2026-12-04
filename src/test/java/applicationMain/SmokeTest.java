package applicationMain;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import renderEngine.RenderManager;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Smoke layer: the application starts, creates a window, runs frames
 * and exits with code 0 (the thread finishes), with no uncaught
 * exception. Fails if Main cannot start, cannot draw, or cannot shut
 * down cleanly. Needs a display: run under xvfb-run on headless Linux.
 */
@Tag("smoke")
public class SmokeTest {

    @Test
    void mainStartsDrawsFramesAndExitsCleanly() throws Exception {
        // The log file accumulates across runs, so mark where this
        // run's output starts and only assert on the new lines.
        Path log = Paths.get("logs", "engine.log");
        long logOffset = Files.exists(log) ? Files.size(log) : 0;

        AtomicReference<Throwable> failure = new AtomicReference<>();
        Thread app = new Thread(() -> Main.main(new String[0]), "smoke-main");
        app.setDaemon(true);
        app.setUncaughtExceptionHandler((thread, error) -> failure.set(error));
        app.start();

        long deadline = System.currentTimeMillis() + 15_000;
        while (!RenderManager.isDisplayCreated() && System.currentTimeMillis() < deadline) {
            // Fail fast with the real error: without this, a Main that
            // dies on its first line (e.g. the SLF4J substitute-factory
            // race in Main.applyLogLevel, fixed in Issue 06) only shows
            // up as a 15 s timeout with no cause at all.
            if (failure.get() != null) {
                break;
            }
            Thread.sleep(100);
        }
        assertNull(failure.get(), "Main should not throw an uncaught exception");
        assertTrue(RenderManager.isDisplayCreated(),
                "Main should create a window within 15 s");
        // Let it draw a few frames before asking it to close.
        Thread.sleep(1_000);
        RenderManager.requestClose();

        app.join(15_000);
        assertFalse(app.isAlive(), "Main should exit after the window is asked to close");
        assertNull(failure.get(), "Main should not throw an uncaught exception");

        assertTrue(Files.exists(log), "A run should write logs/engine.log");
        String newLog = Files.readString(log).substring((int) Math.min(logOffset, Files.size(log)));
        assertTrue(newLog.contains("0 leaked GPU resources"),
                "A clean exit should log zero leaked GPU resources");
    }
}
