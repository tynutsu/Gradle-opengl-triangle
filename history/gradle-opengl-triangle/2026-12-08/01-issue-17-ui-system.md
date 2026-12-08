# 2026-12-08 — Issue 17: Phase 7 UI system (GitHub #22)

## Decisions

- Implemented Issue 17 on `feature/issue-17-ui-system` from main
  `55b0b94` (PR #77 merge), on Tinu's "Merged get next issue"
  go-ahead. Local only — not pushed, no PR, no merge.
- ADR 0016 (`docs/decisions/0016-ui-system.md`) records all design
  decisions, honest gaps and deviations; `docs/ui.md` is a short
  user-facing overview.
- One widget set, one convention (button family returns click state;
  toggle/slider return the new value). `ui` is a move + extension of
  `ui.minimal`; `ui.minimal` is deleted.
- Focus model, scrolling panels (fixes ADR 0015's details-panel
  cut-off), DPI content scale, theme (`assets/ui/theme.json` +
  dark editor variant), i18n (`messages.properties` / `messages_ro.properties`,
  `!key!` fallback), `ScreenManager`, `GameSession`, HUD, settings
  screen driving the real video/audio/input objects.
- Win/lose are demo triggers (F9/F10, pause "Complete Level (Demo)")
  — no real win condition exists yet. Lantern total 0 in the demo
  scene. No live catch trigger. Gamepad-only verification is
  simulated input (no physical gamepad in the sandbox). `GameState`
  CUTSCENE extension is later (Chapter 11), per the issue.
- HUD legibility fix found by inspecting the goldens: bare white
  HUD text was unreadable over the game's light sky, so all floating
  HUD text now sits on a dark chip (the prompt already had one).

## Test results

- Baseline on main 55b0b94: 603 tests, 1 failed (flaky SmokeTest
  GPU-leak log check — log actually showed 0 leaked resources),
  1 skipped.
- After: `test` 681 tests, 0 failed, 1 skipped; `./gradlew test
  --tests '*Ui*'` passes (91 `ui.*` tests); `testVisual` 19 tests,
  0 failed.
- 8 new goldens (`golden-ui-{menu,pause,settings,hud}-{720p,1080p}.png`),
  all inspected by eye. 1080p uses logical 1280×720 at content
  scale 1.5, as Main draws it. Pre-existing editor goldens
  unchanged — no polish regression.
- Fresh-clone verification: clean clone of the branch, `test`
  681/0/1 and `testVisual` 19/0/0 from scratch.
- Bugs fixed while testing: `List.copyOf(...).indexOf(null)` NPE in
  `moveFocus` (immutable list rejects null focus); Enter starting
  text-field typing also committed it the same frame
  (`startedTyping` flag); test geometry/assertion fixes
  (settings RO button, lose-screen focus wrap, 65.2f tenth digit,
  loading-bar width).

## Commit

- `8afd3e9` "Issue 17: Phase 7 UI system (Chapter 08)" on
  `feature/issue-17-ui-system` (67 files, +4979/-192). Closes #22
  in the message; needs Tinu's confirmation before push/PR.

## Open / next

- Tinu to review; push + PR #78 need his confirmation.
- Next in sequence after #22: Issue 18 (Phase 8?) — check
  ACTION_PLAN.md / the blocker chain; needs a fresh go-ahead.
- Genuinely unfinished items carried from earlier issues are
  untouched (Issue 09 shadow sign-off, Issue 13 timed test, Issue 14
  listening check, Issue 15 real-gamepad checks, Issue 16 weak-laptop
  story, Issue 10 60-fps claim).
