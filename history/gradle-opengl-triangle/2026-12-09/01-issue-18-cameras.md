# 2026-12-09 — Issue 18: [Cameras] (a) first/third-person, free, director

- **Issue:** GitHub #23, 8 points, Phase 14. Tinu's go-ahead: "go ahead with issue 18" (2026-12-09).
- **Branch:** `feature/issue-18-cameras`, from main `0966982` (PR #78 merge).
- **Commits (local only, NOT pushed):**
  - `806aa7d` Issue 18: [Cameras] (a) first/third-person, free, director (#23)
  - `858611b` Issue 18: tick verified Definition of Done boxes
- **Status:** Implemented, tested, ready for Tinu's review. Do NOT push / open a PR / merge without his confirmation (standing rule). GitHub issue #23 was read, not edited. Nothing pushed to the `history` branch.

## What was built

- `CameraMode` (`FIRST_PERSON` / `THIRD_PERSON` / `FREE`) on the camera component + `CameraDirector` (input package — `scene` may only depend on `core`). 0.8 s eased transitions, movement input ignored mid-blend, fallback to FREE if the target is destroyed. `Camera.setMode` Lua binding is Issue 24 — Java API only here.
- First-person: wraps `PlayerController` (eye 1.6 m, yaw/pitch ±89° clamp, no smoothing, optional head bob off by default, centre interaction ray). `PlayerController.update` split into `updateLook` / `updateMovement` (behaviour-identical).
- Third-person: behind 4 m (wheel 2–8 m), 0.8 m above head, 0.5 m shoulder offset, wall pull-in min 0.5 m against unit-cube occluder approximation (exact mesh bounds / physics raycast is Chapter 09 work).
- Free: spectator fly camera (WASD + QE, wheel = speed). Editor keeps its own `EditorCamera`.
- Main renders through the director's resolved camera (FOV override preserved via new `PbrRenderer.applyFieldOfViewOverride`); debug mode keys 1/2/3; mode resets to the scene's authored mode on (re)start.
- `isMain` clarification: exactly one camera may be main; any number of `isMain=false` cameras may exist; director chooses by mode. Updated in Chapter 03 §3.2.1, `Camera`/`CameraSystem` javadoc, ADR 0017. Editor details panel gained a Mode dropdown and preserves mode across edits.
- Shipped scene files gained `"mode" : "first_person"` (canonical-form tests required it): lantern-hall-audio, reference-pbr, spatial-probes, shadow-review, spatial-probes-source.

## Deviations (recorded in ADR 0017)

- "Lantern Hall completes": no lantern/door/shadow gameplay exists yet (ADR 0016), so the scripted playthrough walks the hall, collects 3 lanterns by proximity, reaches the door and completes the session, with mode switches mid-run. Full win-condition playthrough belongs to the Chapter 19 gameplay issue.
- No `setTarget` API (cutscene issue can add it). Gravity pauses mid-blend (movement step skipped whole). Menu background follows the director.

## Test results

- Baseline on main `0966982`: **681 tests, 0 failures, 1 skipped** (second run; first run had 1 flaky SmokeTest GPU-leak failure that did not reproduce — pre-existing flake, order-dependent).
- Branch full suite: **716 tests, 0 failures, 1 skipped** (35 new: 12 director, 6 third-person, 5 free, 5 first-person/head-bob, 2 player-controller split, 1 camera component, 3 camera serializer, 1 Lantern Hall playthrough integration).
- `./gradlew test --tests '*Camera*'` and the new controller/director/playthrough tests: all pass.
- Fresh clone of branch head `858611b`: **716 tests, 0 failures, 1 skipped**. (An earlier fresh-clone run of `806aa7d` showed 2 skipped: `RenderBackendIntegrationTest` skipped on "Unable to initialize GLFW" — Xvfb contention during the parallel run; it passes in isolation. Environmental, not code.)

## Environment fix (outside the repo)

- The build could not resolve dependencies: `~/.gradle/gradle.properties` held a stale egress-proxy password (Gradle's `systemProp` overrides JVM flags). Removed the proxy lines from `gradle.properties` and updated `~/tools/run-gradle.sh` to derive proxy settings from the session environment on every run (proxy props in `GRADLE_OPTS` only — the JVM echoes `JAVA_TOOL_OPTIONS` on startup, which would leak the password into logs). Recorded in `~/AGENTS.md`.

## Open steps / for Tinu

- Confirm push of `feature/issue-18-cameras`, then PR #? (not opened) and merge — all need his say-so.
- After merge: GitHub issue #23 checkboxes + close (auto-closes on merge; in-issue boxes need ticking).
- Next in sequence is Issue 19 (isometric / top-down, GitHub #24) — needs a fresh go-ahead.
- Still open from Issue 17: whether the unconfirmed history-branch push stands, and whether the 2026-11-29 log should go up. This session's log is local only.
