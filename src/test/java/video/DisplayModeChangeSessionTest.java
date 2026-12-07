package video;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import video.VideoSettings.DisplayMode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the 15-second Apply + confirm safety net
 * (Chapter 07 §7.4). The clock is fake, so no test waits
 * 15 real seconds.
 */
@Tag("unit")
public class DisplayModeChangeSessionTest {

    private static final long SECOND_NANOS = 1_000_000_000L;

    @Test
    void beginWritesBackupAndMarksUnconfirmed(@TempDir Path temp) throws IOException {
        Path file = temp.resolve("user-settings.json");
        VideoSettings oldSettings = new VideoSettings();
        VideoSettingsStore.save(file, oldSettings, true);

        VideoSettings next = new VideoSettings();
        next.setDisplayMode(DisplayMode.FULLSCREEN);
        next.setWidth(1920);
        next.setHeight(1080);
        AtomicLong clock = new AtomicLong(0);
        DisplayModeChangeSession session = new DisplayModeChangeSession(
                oldSettings, next, file, clock::get);
        session.begin();

        assertTrue(Files.exists(VideoSettingsStore.backupPath(file)));
        assertFalse(VideoSettingsStore.isDisplayModeConfirmed(file));
        assertEquals(DisplayMode.FULLSCREEN, VideoSettingsStore.load(file).displayMode());
        assertEquals(15, session.remainingSeconds());
        assertFalse(session.isDone());
    }

    @Test
    void confirmKeepsTheNewModeAndDeletesTheBackup(@TempDir Path temp) throws IOException {
        Path file = temp.resolve("user-settings.json");
        VideoSettings oldSettings = new VideoSettings();
        VideoSettingsStore.save(file, oldSettings, true);
        VideoSettings next = new VideoSettings();
        next.setDisplayMode(DisplayMode.FULLSCREEN);
        AtomicLong clock = new AtomicLong(0);
        DisplayModeChangeSession session = new DisplayModeChangeSession(
                oldSettings, next, file, clock::get);
        session.begin();
        clock.addAndGet(5 * SECOND_NANOS);
        session.confirm();

        assertTrue(session.isDone());
        assertTrue(VideoSettingsStore.isDisplayModeConfirmed(file));
        assertFalse(Files.exists(VideoSettingsStore.backupPath(file)));
        assertEquals(DisplayMode.FULLSCREEN, VideoSettingsStore.load(file).displayMode());
    }

    @Test
    void revertRestoresTheOldSettings(@TempDir Path temp) throws IOException {
        Path file = temp.resolve("user-settings.json");
        VideoSettings oldSettings = new VideoSettings();
        oldSettings.setWidth(1280);
        VideoSettingsStore.save(file, oldSettings, true);
        VideoSettings next = new VideoSettings();
        next.setDisplayMode(DisplayMode.FULLSCREEN);
        next.setWidth(1920);
        AtomicLong clock = new AtomicLong(0);
        DisplayModeChangeSession session = new DisplayModeChangeSession(
                oldSettings, next, file, clock::get);
        session.begin();
        session.revert();

        assertTrue(session.isDone());
        VideoSettings restored = VideoSettingsStore.load(file);
        assertEquals(1280, restored.width());
        assertEquals(DisplayMode.WINDOWED, restored.displayMode());
        assertFalse(Files.exists(VideoSettingsStore.backupPath(file)));
    }

    @Test
    void doingNothingForFifteenSecondsRevertsAutomatically(@TempDir Path temp) throws IOException {
        Path file = temp.resolve("user-settings.json");
        VideoSettings oldSettings = new VideoSettings();
        VideoSettingsStore.save(file, oldSettings, true);
        VideoSettings next = new VideoSettings();
        next.setDisplayMode(DisplayMode.FULLSCREEN);
        AtomicLong clock = new AtomicLong(0);
        DisplayModeChangeSession session = new DisplayModeChangeSession(
                oldSettings, next, file, clock::get);
        session.begin();

        clock.addAndGet(14 * SECOND_NANOS);
        assertFalse(session.update());
        assertEquals(1, session.remainingSeconds());
        clock.addAndGet(1 * SECOND_NANOS);
        assertTrue(session.update());

        assertTrue(session.isDone());
        assertEquals(DisplayMode.WINDOWED, VideoSettingsStore.load(file).displayMode());
    }

    @Test
    void countdownCountsDown(@TempDir Path temp) throws IOException {
        Path file = temp.resolve("user-settings.json");
        VideoSettingsStore.save(file, new VideoSettings(), true);
        AtomicLong clock = new AtomicLong(0);
        DisplayModeChangeSession session = new DisplayModeChangeSession(
                new VideoSettings(), new VideoSettings(), file, clock::get);
        session.begin();
        assertEquals(15, session.remainingSeconds());
        clock.addAndGet(7 * SECOND_NANOS);
        assertEquals(8, session.remainingSeconds());
    }
}
