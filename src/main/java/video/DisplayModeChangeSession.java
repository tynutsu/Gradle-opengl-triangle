package video;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.LongSupplier;

/**
 * The Apply + confirm safety net for display-mode changes
 * (Chapter 07 §7.4). Switching to FULLSCREEN is the one video
 * change that can black-screen the player, so it uses Apply +
 * confirm instead of applying live: on Apply, the mode
 * changes and a dialog counts down 15 seconds — "Keep these
 * display settings? — Keep / Revert (15…14…)". If the user
 * does nothing, or the game crashes, the old settings are
 * restored on the next start.
 *
 * <p>This class owns the persistence and the countdown, not
 * the pixels: the caller applies the new mode to the window
 * (through {@link VideoSettings#apply}), renders the dialog
 * (Phase 7 UI), and calls {@link #confirm()} or
 * {@link #revert()} from the dialog's buttons. The clock is
 * injectable so the 15-second countdown is unit-testable
 * without waiting.</p>
 *
 * <p>Protocol: {@link #begin()} copies the current
 * user-settings file to {@code user-settings.json.bak} and
 * saves the new settings marked unconfirmed. {@link
 * #confirm()} marks them confirmed and deletes the backup.
 * {@link #revert()} (or the countdown expiring in
 * {@link #update()}) restores the backup over the main file
 * and deletes it. A crash between begin and confirm leaves
 * the backup and the unconfirmed flag behind, which
 * {@link VideoSettingsStore#recoverUnconfirmedDisplayMode}
 * picks up at the next start.</p>
 */
public final class DisplayModeChangeSession {

    /** The countdown (§7.4): 15 seconds to keep or revert. */
    public static final long CONFIRM_SECONDS = 15;

    private final VideoSettings oldSettings;
    private final VideoSettings newSettings;
    private final Path userSettingsPath;
    private final LongSupplier clockNanos;
    private long startedAtNanos = -1;
    private boolean done;

    /**
     * Creates a session for changing from {@code oldSettings}
     * to {@code newSettings}. The clock supplies
     * {@code System.nanoTime()} in production and a fake clock
     * in tests.
     */
    public DisplayModeChangeSession(VideoSettings oldSettings, VideoSettings newSettings,
                                    Path userSettingsPath, LongSupplier clockNanos) {
        this.oldSettings = new VideoSettings(oldSettings);
        this.newSettings = new VideoSettings(newSettings);
        this.userSettingsPath = userSettingsPath;
        this.clockNanos = clockNanos;
    }

    /** Creates a session with the real clock. */
    public DisplayModeChangeSession(VideoSettings oldSettings, VideoSettings newSettings,
                                    Path userSettingsPath) {
        this(oldSettings, newSettings, userSettingsPath, System::nanoTime);
    }

    /**
     * Starts the session: writes the backup of the current
     * settings file, then saves the new settings marked
     * unconfirmed. The caller applies the new mode to the
     * window after this returns.
     */
    public void begin() throws IOException {
        if (startedAtNanos >= 0) {
            throw new IllegalStateException("Display-mode change already begun");
        }
        if (Files.exists(userSettingsPath)) {
            VideoSettingsStore.copyBackup(userSettingsPath);
        }
        VideoSettingsStore.save(userSettingsPath, newSettings, false);
        startedAtNanos = clockNanos.getAsLong();
    }

    /** The user kept the new mode: marks it confirmed and deletes the backup. */
    public void confirm() throws IOException {
        requireBegun();
        if (done) {
            return;
        }
        VideoSettingsStore.save(userSettingsPath, newSettings, true);
        Files.deleteIfExists(VideoSettingsStore.backupPath(userSettingsPath));
        done = true;
    }

    /** The user (or the countdown) reverted: restores the backup over the main file. */
    public void revert() throws IOException {
        requireBegun();
        if (done) {
            return;
        }
        Path backup = VideoSettingsStore.backupPath(userSettingsPath);
        if (Files.exists(backup)) {
            Files.copy(backup, userSettingsPath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            Files.deleteIfExists(backup);
        } else {
            VideoSettingsStore.save(userSettingsPath, oldSettings, true);
        }
        done = true;
    }

    /**
     * Advances the countdown. When 15 seconds have passed
     * without a confirm, the change reverts automatically
     * and this returns true.
     */
    public boolean update() throws IOException {
        requireBegun();
        if (done) {
            return false;
        }
        if (remainingSeconds() <= 0) {
            revert();
            return true;
        }
        return false;
    }

    /** Whole seconds left on the countdown (0 once it has expired). */
    public long remainingSeconds() {
        requireBegun();
        if (done) {
            return 0;
        }
        long elapsedSeconds = (clockNanos.getAsLong() - startedAtNanos) / 1_000_000_000L;
        return Math.max(0, CONFIRM_SECONDS - elapsedSeconds);
    }

    /** True once the session ended (confirmed or reverted). */
    public boolean isDone() {
        return done;
    }

    /** The settings the change would revert to. */
    public VideoSettings oldSettings() {
        return new VideoSettings(oldSettings);
    }

    /** The settings being tried. */
    public VideoSettings newSettings() {
        return new VideoSettings(newSettings);
    }

    private void requireBegun() {
        if (startedAtNanos < 0) {
            throw new IllegalStateException("Display-mode change has not begun");
        }
    }
}
