# UI system (Chapter 08)

The game and editor share one immediate-mode widget set in package
`ui` (ADR 0016). Six widgets: label, button, toggle, slider, text
field, panel/window. Buttons return click state; toggle/slider
return the new value — one convention, no second set.

## Screens

`ScreenManager` (`MAIN_MENU / PLAYING / PAUSED / SETTINGS / WIN /
LOSE / LOADING`, push/pop back stack, 200 ms fades) drives the game
in `Main`. The flow is menu → game → pause → settings → resume →
win; the win/lose triggers are demo triggers (F9 wins, F10 loses,
pause menu "Complete Level (Demo)") until the game has a real
objective. `GameSession` owns the timer, lanterns, best time, HUD
visibility (F12) and transient messages; best time + language persist
under the `"ui"` block in `config/user-settings.json`.

Navigation is one focus model: Tab/Up/Down or `UiNav` (WASD / left
stick to move, Jump / gamepad A to confirm, Pause / Start to go
back). Mouse click focuses without the focus ring. Text input
suspends game actions (`UiContext.isTextInputActive()`).

## HUD

Lantern diamonds, timer + best time, centre dot, interaction prompt
(from `input.HudPrompt`, so it follows remaps), transient messages,
controls reminder, red vignette on catch. Floating text sits on a
dark chip so it stays readable over any scene.

## Theme and i18n

Single theme in `assets/ui/theme.json` (+ `theme-dark.json` for the
editor); `Theme.load` falls back to defaults with WARN. `I18n.tr(key)`
reads `src/main/resources/i18n/messages.properties` (English fallback)
and `messages_ro.properties` (Romanian); missing keys render
`!key!`. SDF fonts cover Romanian diacritics.

## Tests

- `./gradlew test --tests '*Ui*'` — unit tests for focus, scrolling,
  theme, i18n, screens, HUD, settings, DPI, plus the scripted
  `ScreensFlowTest` (menu → game → pause → settings → resume → win).
- `./gradlew testVisual` — golden screenshots for menu/pause/settings/
  HUD at 720p and 1080p (`src/test/resources/renderEngine/golden-ui-*.png`).
  Regenerate deliberately with `-DupdateGolden=true` and review the
  images before committing. The 1080p goldens use logical 1280×720
  at content scale 1.5, exactly as Main draws them.
