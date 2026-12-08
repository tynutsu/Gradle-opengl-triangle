package ui;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit layer: i18n — English and Romanian strings, the
 * {@code !key!} debug fallback for a missing key, and
 * unknown languages falling back to English.
 */
@Tag("unit")
class I18nTest {

    @Test
    void englishStrings() {
        I18n i18n = new I18n(I18n.ENGLISH);
        assertEquals("en", i18n.language());
        assertEquals("Play", i18n.tr("menu.play"));
        assertEquals("Settings", i18n.tr("menu.settings"));
        assertEquals("You Win!", i18n.tr("win.title"));
        assertEquals("Level complete in 1:23. Best time: 1:05.",
                i18n.tr("win.message", "1:23", "1:05"));
    }

    @Test
    void romanianStrings() {
        I18n i18n = new I18n(I18n.ROMANIAN);
        assertEquals("ro", i18n.language());
        assertEquals("Joacă", i18n.tr("menu.play"));
        assertEquals("Setări", i18n.tr("menu.settings"));
        assertEquals("Pauz\u0103", i18n.tr("pause.title"));
        assertEquals("Ai câ\u0219tigat!", i18n.tr("win.title"));
        assertEquals("Continu\u0103", i18n.tr("pause.resume"));
    }

    @Test
    void missingKeyReadsBackAsBangKeyBang() {
        I18n i18n = new I18n(I18n.ENGLISH);
        assertEquals("!no.such.key!", i18n.tr("no.such.key"));
        I18n romanian = new I18n(I18n.ROMANIAN);
        assertEquals("!no.such.key!", romanian.tr("no.such.key"));
    }

    @Test
    void unknownLanguageFallsBackToEnglish() {
        I18n i18n = new I18n("xx");
        assertEquals("en", i18n.language());
        assertEquals("Play", i18n.tr("menu.play"));
    }

    @Test
    void languageTagWithRegionIsAccepted() {
        I18n i18n = new I18n("ro-RO");
        assertEquals("ro", i18n.language());
        assertEquals("Joacă", i18n.tr("menu.play"));
    }

    @Test
    void switchingLanguageMidRun() {
        I18n i18n = new I18n();
        assertEquals("Play", i18n.tr("menu.play"));
        i18n.setLanguage(I18n.ROMANIAN);
        assertEquals("Joacă", i18n.tr("menu.play"));
        i18n.setLanguage(I18n.ENGLISH);
        assertEquals("Play", i18n.tr("menu.play"));
    }
}
