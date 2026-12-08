package ui;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: one level's play state — timer, lanterns,
 * best time, transient messages, the caught vignette and
 * the HUD toggle.
 */
@Tag("unit")
class GameSessionTest {

    @Test
    void timerRunsWhilePlaying() {
        GameSession session = new GameSession();
        session.startLevel(3);
        session.update(1.5f);
        session.update(0.5f);
        assertEquals(2.0f, session.elapsedSeconds(), 0.001f);
    }

    @Test
    void bestTimeKeepsTheFastestCompletion() {
        GameSession session = new GameSession();
        session.startLevel(0);
        session.update(83.4f);
        session.completeLevel();
        assertTrue(session.levelComplete());
        assertEquals(83.4f, session.bestTimeSeconds(), 0.001f);

        session.startLevel(0);
        session.update(90);
        session.completeLevel();
        assertEquals(83.4f, session.bestTimeSeconds(), 0.001f);

        session.startLevel(0);
        session.update(65.2f);
        session.completeLevel();
        assertEquals(65.2f, session.bestTimeSeconds(), 0.001f);
    }

    @Test
    void noBestTimeBeforeTheFirstCompletion() {
        GameSession session = new GameSession();
        assertEquals(GameSession.NO_BEST_TIME, session.bestTimeSeconds());
    }

    @Test
    void lanternsClampToTheTotal() {
        GameSession session = new GameSession();
        session.startLevel(2);
        session.collectLantern();
        session.collectLantern();
        session.collectLantern();
        assertEquals(2, session.lanternsCollected());
        assertEquals(2, session.lanternsTotal());
    }

    @Test
    void failLevelSticksUntilRestart() {
        GameSession session = new GameSession();
        session.startLevel(0);
        session.failLevel();
        assertTrue(session.levelFailed());
        assertFalse(session.levelComplete());
        session.startLevel(0);
        assertFalse(session.levelFailed());
    }

    @Test
    void transientMessageExpires() {
        GameSession session = new GameSession();
        session.startLevel(0);
        session.showMessage("Hello", 2);
        assertEquals("Hello", session.transientMessage());
        session.update(1);
        assertEquals("Hello", session.transientMessage());
        session.update(1.5f);
        assertEquals(null, session.transientMessage());
    }

    @Test
    void caughtVignetteFades() {
        GameSession session = new GameSession();
        session.startLevel(0);
        assertFalse(session.caughtVignetteVisible());
        session.caught(1);
        assertTrue(session.caughtVignetteVisible());
        assertEquals(1, session.caughtVignetteStrength(), 0.001f);
        session.update(0.5f);
        assertEquals(0.5f, session.caughtVignetteStrength(), 0.001f);
        session.update(0.5f);
        assertFalse(session.caughtVignetteVisible());
    }

    @Test
    void hudToggle() {
        GameSession session = new GameSession();
        assertTrue(session.hudVisible());
        session.toggleHud();
        assertFalse(session.hudVisible());
        session.toggleHud();
        assertTrue(session.hudVisible());
    }

    @Test
    void formatTime() {
        assertEquals("0:00", GameSession.formatTime(0));
        assertEquals("1:23", GameSession.formatTime(83.4f));
        assertEquals("1:23.4", GameSession.formatTime(83.4f, true));
        assertEquals("10:05", GameSession.formatTime(605));
        assertEquals("--:--", GameSession.formatTime(-1));
    }
}
