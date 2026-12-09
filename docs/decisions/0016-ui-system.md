# ADR 0016: UI system — the Chapter 08 widget set, screens and HUD

- **Status:** Accepted (implemented on `feature/issue-17-ui-system`, unmerged)
- **Date:** 2026-12-08
- **Context:** Issue 17 (GitHub #22, Phase 7, 8 points) — main menu,
  pause, settings (Video/Audio/Controls/Language), HUD, win/lose
  screens, all from one widget set (Chapter 08). It was blocked by
  the imgui-java spike (#9), the editor shell (#13) and input (#15);
  all three are done. ADR 0014 decided BUILD IN-HOUSE: no imgui-java.
  ADR 0015's editor polish is the foundation — this issue replaces
  the polish's `ui.minimal` package with the Chapter 08 set and
  deletes it.

## Decisions

### One widget set, one convention

- Package `ui` is a move + extension of `ui.minimal`, not a rewrite:
  `UiRect`, `UiInput`, `UiDrawList`, `TextMetrics` moved verbatim
  (package change only); `UiContext` moved and extended. The six
  widgets the menus need are label, button, toggle, slider, text
  field, panel/window. There is no second, competing set.
- One convention (the issue's out-of-scope rule): the button family
  (`button`, `toggleButton`, `accentButton`) returns click state;
  `toggle` / `slider` return the new value. `checkbox` (editor
  legacy, `"[x] label"` via button) also returns the new value.
  The two conventions are not mixed anywhere.
- `UiContext` keeps the polish's behaviour — measured text,
  per-panel clipping, thumbnails, status bar — on the new set, and
  adds: theme-driven instance colours/sizes (static constants kept
  as compiled-in defaults identical to `assets/ui/theme.json`),
  the focus model, `UiNav`, scrollable panels, DPI content scale,
  the `toggle` widget and a slider suffix overload (volume reads
  "80%", FOV reads without the editor's "x" suffix).

### Focus model

- Widgets register ids in draw order each frame. `beginFrame`
  moves focus from the previous frame's order on Tab/Up/Down
  (Shift+Tab goes previous) or `UiNav` up/down; Enter/Space /
  `nav.confirm()` activates the focused widget; a mouse click
  focuses without the focus ring; the ring is drawn only for
  keyboard/gamepad focus. Stale focus is cleared at `endFrame`
  when the widget stops being built. Tab away from a text field
  cancels the edit, the same as clicking away.
- `isTextInputActive()` (a text field is being typed into) is what
  Main uses to suspend game actions. The Enter that starts typing
  via keyboard focus must not also commit the field in the same
  frame — a `startedTyping` flag skips the commit check that frame.
- `UiNav.fromInput(InputManager)`: move actions navigate (WASD /
  left stick), Jump confirms (Space / gamepad A), Pause goes back
  (Esc/P / Start). Arrow keys and Tab also arrive through
  `UiInput.keysPressed()`.
- `UiInputBridge` (new, `ui` package) translates GLFW state into
  `UiInput` for the game window — polls keys/mouse buttons with
  `glfwGetKey` / `glfwGetMouseButton` (edges from the previous
  frame), sets ONLY the char callback (the `GlfwInputSource` does
  not use one), and takes the wheel from
  `InputManager.scrollDelta()`. It never replaces the input
  source's key/mouse/scroll/focus callbacks.

### Scrolling (ADR 0015's known limitation, fixed here)

- `beginScrollPanel(id, title, rect)` /
  `endScrollPanel(contentBottomY)`; the scroll range comes from the
  previous frame's content height (the first frame cannot scroll
  yet); the wheel scrolls one row per step only while the mouse is
  over the panel; scroll offsets are per-panel-id persistent state.
  All recording goes through `putRect/putText/putLine/putImage/
  putClip` helpers that translate logical → physical coordinates
  (subtract total scroll offset, multiply by content scale); mouse
  coordinates are divided by scale on input. Scrollable panels do
  not nest. The clip stack stays in logical space; only emitted
  commands are physical.
- The concrete case is the editor details panel
  (`DetailsPanel.build` now uses a scroll panel); the details
  overflow that ADR 0015 showed as a cut-off now scrolls.

### DPI

- `UiContext.setContentScale(float)`; logical pixels × scale =
  physical; `textWidth` measures at `sizePx × scale` and divides
  back. Default scale 1 (no behaviour change for the editor, which
  lays out in framebuffer pixels). Main computes scale per frame as
  `framebufferWidth / videoSettings.width()` — the game UI is laid
  out in logical 1280×720 and scaled to the framebuffer.

### Theme and i18n

- `Theme.defaults()` == shipped `assets/ui/theme.json` values;
  `Theme.load(Path)` falls back to defaults with WARN on a missing
  or corrupt file; `theme-dark.json` is the editor variant (today
  the same palette, kept as a separate file). `UiContext.setTheme()`
  applies colours + sizes to instance fields.
- `I18n` is a `ResourceBundle` over
  `src/main/resources/i18n/messages.properties` (English, the
  fallback) and `messages_ro.properties` (Romanian, with `\u`
  escapes); `tr(key)` returns `!key!` when missing everywhere;
  `setLanguage` accepts "en"/"ro" (and "ro-RO" shortened); anything
  else falls back to English with WARN. SDF fonts already cover
  Romanian diacritics (U+0100–U+017F plus U+0218–U+021B; golden
  `golden-sdf-romanian.png`).

### ScreenManager and GameSession

- `ScreenManager`: `Screen` enum MAIN_MENU/PLAYING/PAUSED/SETTINGS/
  WIN/LOSE/LOADING; `show()` replaces the stack, `push()`/`pop()`
  for the settings back-stack; 200 ms fade (`FADE_SECONDS = 0.2f`),
  `fadeAlpha()` 0..1; Main draws the fade as a black fullscreen
  rect with alpha `(1 - fadeAlpha) × 255` after the screen build,
  before `endFrame()`. `GameState` is NOT extended with `CUTSCENE`
  here — the issue says that extension comes later (Chapter 11).
- `GameSession`: timer, lanterns collected/total, best time
  (`NO_BEST_TIME = -1`), HUD visible flag (F12), transient
  messages, caught vignette strength, `completeLevel()` /
  `failLevel()`, `promptAction` (nullable — the prompt is hidden
  when null), `formatTime` ("M:SS" / "M:SS.t"). Best time + language
  persist in `config/user-settings.json` under the `"ui"` block via
  new `UiSettingsStore` (pattern copied from `AudioSettingsStore`).

### HUD

- `Hud.build`: lantern diamonds top-left (or "No lanterns in this
  scene" when total is 0), timer + best top-right, centre dot,
  interaction prompt bottom-centre only when the session names an
  action (text from existing `input.HudPrompt`, so it follows
  remaps), transient message, controls reminder built from
  `ActionMap.describe` (WASD/interact/pause keys), red vignette
  borders when caught, hidden entirely when the HUD is off.
- Floating HUD text sits on a dark chip (the panel title colour).
  Found by inspecting the first HUD golden: bare white text over
  the game's light sky was unreadable. The prompt already had the
  chip; the lantern row, timer, transient message and controls
  reminder now use the same `chipLabel` helper.

### Settings screen

- Instance class with tab state (VIDEO/AUDIO/CONTROLS/LANGUAGE; the
  tab row is a segmented `toggleButton` group — there is no separate
  tabs widget, and the six-widget cut has none). Video edits a
  working copy (`VideoSettings` draft) and applies on Apply;
  audio/controls/language mutate the real objects immediately
  (write-through). Video Apply goes through a `Callbacks.applyVideo`
  supplied by Main, which copies the draft into the live settings,
  applies to GL, updates the FramePacer cap, persists, and starts a
  `DisplayModeChangeSession` (15 s keep/revert, Chapter 07 §7.4)
  when display mode or resolution changed; the screen draws the
  countdown bar and handles Keep/Revert/timeout (on revert it copies
  the old settings back into the draft and re-applies). Controls tab
  reuses `RemappingSession` with the same capture-feeding rules as
  the editor's Controls panel (feed only when already capturing at
  frame start); conflict dialog Swap/Replace/Cancel. Language tab
  sets `I18n` immediately and persists via the `languageChanged`
  callback. `VideoSettings.copyFrom(VideoSettings)` was added
  (mirrors the copy constructor) for Apply.
- The preset dropdown includes CUSTOM (a computed preset can be
  CUSTOM — selecting it is a no-op, not an `applyPreset` call). The
  resolution dropdown is 1280×720/1920×1080/2560×1440/3840×2160/
  Custom plus width/height text fields parsed on Apply (invalid →
  status message, no apply). The FPS cap dropdown includes
  Unlimited (0).

### Main rewiring

- Opens on MAIN_MENU (cursor released), renders the scene behind
  menus; PLAYING captures the cursor; pause via nav.back (Esc/Start)
  or focus loss (focus gain resumes only a focus-loss pause);
  LOADING screen shown once before scene load (dark clear +
  `LoadingScreen` + swap); the preset suggestion now also shows as
  a transient HUD message; shutdown also clears the `UiRenderer`.
  The old `paused[]` boolean is removed; focus listeners now drive
  the `ScreenManager`.

### Editor swap

- Mechanical import change `ui.minimal.*` → `ui.*` in EditorApp,
  DetailsPanel, ControlsPanel, ContentBrowserView, EditorLayout,
  EditorCamera, EditorPicker, Gizmo, UiRenderer and the tests.
  `GlfwInputPoller` gained UP/DOWN/TAB/SPACE key names for the focus
  model. EditorApp sets the dark theme via
  `Theme.load(Paths.get("assets", "ui", "theme-dark.json"))` (needed
  an explicit `import ui.Theme` — the local variable `ui` shadows
  the package name).

## Honest gaps and deviations

- **Win/lose triggers are demo triggers, not gameplay.** The game
  is still a triangle/demo scene with no win condition, no physics
  or scripting, placeholder audio clips. WIN is reachable via F9
  (raw GLFW key via `InputManager.rawKeysPressed()`), F10 loses it,
  and the pause menu has a labelled "Complete Level (Demo)" button.
  `GameSession.caught()` exists for future gameplay; no live catch
  trigger exists yet. Lantern total is 0 in the demo scene.
- **Gamepad-only verification is simulated input** in the sandbox
  (no physical gamepad), as in Issue 15. The flow is the same
  scripted flow with `UiNav` edges; `UiFocusTest` covers gamepad
  nav confirm/move.
- **`GameState` CUTSCENE extension is later**, per the issue
  (Chapter 11) — not done here.
- **Settings tabs are segmented toggle buttons**, not a separate
  tabs widget — the six-widget cut has no tabs widget, and the
  issue says the other widgets return when a screen needs them.
- **HUD chips are a deliberate addition** beyond the issue's literal
  text: the issue does not ask for chips, but bare HUD text was
  unreadable over the light sky in the golden, and the prompt
  already had the chip pattern.

## Verification

- Baseline on main 55b0b94: 603 tests, 1 failed (flaky SmokeTest
  GPU-leak log check — the log actually showed 0 leaked resources),
  1 skipped.
- After: `test` 681 tests, 0 failed, 1 skipped (the same skipped
  test); `./gradlew test --tests '*Ui*'` passes (91 `ui.*` tests in
  the full run, 0 failed); `testVisual` passes — 8 new goldens
  (`golden-ui-{menu,pause,settings,hud}-{720p,1080p}.png`) plus the
  pre-existing editor goldens, which did not change. All goldens
  were inspected by eye before committing. The 1080p goldens use
  logical 1280×720 at content scale 1.5, exactly as Main draws them.
- New tests: `UiFocusTest`, `UiScrollTest`, `ThemeTest`, `I18nTest`,
  `ScreenManagerTest`, `GameSessionTest`, `HudTest`,
  `ScreensFlowTest` (scripted menu → game → pause → settings →
  resume → win, keyboard-only), `SettingsScreenTest`,
  `UiSettingsStoreTest`, `UiDpiTest`, `UiGameVisualTest`.
- Fresh-clone verification: clean clone of the branch to /tmp,
  `test` 681 tests / 0 failed / 1 skipped and `testVisual` 19
  tests / 0 failed, from scratch.
