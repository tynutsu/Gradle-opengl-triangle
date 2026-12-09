package ui;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit layer: the theme — one file owns the palette and
 * sizes, a missing or corrupt file falls back to the
 * built-in defaults, never a crash.
 */
@Tag("unit")
class ThemeTest {

    @Test
    void defaultsMatchTheShippedThemeFile() {
        Theme fromFile = Theme.load(Path.of("assets", "ui", "theme.json"));
        Theme defaults = Theme.defaults();
        assertEquals(defaults.panelBg(), fromFile.panelBg());
        assertEquals(defaults.buttonBg(), fromFile.buttonBg());
        assertEquals(defaults.text(), fromFile.text());
        assertEquals(defaults.textDim(), fromFile.textDim());
        assertEquals(defaults.textSize(), fromFile.textSize(), 0.001f);
        assertEquals(defaults.rowHeight(), fromFile.rowHeight(), 0.001f);
        assertEquals(defaults.padding(), fromFile.padding(), 0.001f);
    }

    @Test
    void missingFileFallsBackToDefaults() {
        Theme theme = Theme.load(Path.of("assets", "ui", "no-such-theme.json"));
        assertEquals(Theme.defaults().panelBg(), theme.panelBg());
        assertEquals(Theme.defaults().textSize(), theme.textSize(), 0.001f);
    }

    @Test
    void corruptFileFallsBackToDefaults(@TempDir Path temp) throws Exception {
        Path bad = temp.resolve("theme.json");
        Files.writeString(bad, "{ not json");
        Theme theme = Theme.load(bad);
        assertEquals(Theme.defaults().panelBg(), theme.panelBg());
    }

    @Test
    void customValuesLoadAndUnknownKeysAreIgnored(@TempDir Path temp) throws Exception {
        Path custom = temp.resolve("theme.json");
        Files.writeString(custom, """
                {"panelBg": "#FF0000", "textSize": 20, "futureKey": true}
                """);
        Theme theme = Theme.load(custom);
        assertEquals(0xFFFF0000, theme.panelBg());
        assertEquals(20, theme.textSize(), 0.001f);
        assertEquals(Theme.defaults().buttonBg(), theme.buttonBg());
    }

    @Test
    void darkEditorVariantLoads(@TempDir Path temp) throws Exception {
        Theme theme = Theme.load(Path.of("assets", "ui", "theme-dark.json"));
        assertEquals(Theme.defaults().panelBg(), theme.panelBg());
    }

    @Test
    void contextTakesItsColoursFromTheTheme() {
        UiContext ui = new UiContext();
        assertEquals(Theme.defaults().panelBg(), ui.theme().panelBg());
        ui.setTheme(Theme.load(Path.of("assets", "ui", "theme.json")));
        assertEquals(0xFF2A2D34, ui.theme().panelBg());
    }
}
