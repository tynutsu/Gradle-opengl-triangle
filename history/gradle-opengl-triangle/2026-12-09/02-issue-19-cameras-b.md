# 2026-12-09 — Issue 19: [Cameras] (b) isometric, top-down, cutaway — camera parts

- **Issue:** GitHub #24, Phase 14, 8 points. Branch `feature/issue-19-cameras-b`, from verified main `2c704cf8` (PR #79, Issue 18, merged).
- **Status:** Implemented locally, two commits, **not pushed, no PR, no merge** — pushing needs Tinu's confirmation. This log is saved locally only; nothing was pushed to the history branch.
- **Commits:** `d03d89b` (implementation), `9695adf` (tick verified DoD boxes).

## What was built (camera parts only)

- `CameraMode` gains `ISOMETRIC` / `TOP_DOWN`; `OrthoCameraController` (abstract base) + `IsometricCameraController` (yaw 45°, pitch 35.2643897° true iso, dimetric 26.5650512° option) + `TopDownCameraController` (pitch 90°, yaw-dependent up). Ortho size 4–30 m on the wheel centred on the cursor ground point, 90° Q/E steps (0.5 s smoothstep), WASD pan 8 m/s, follow with 1 m dead zone (gates engagement) + 1 m look-ahead at 5/s.
- `Tags` component (immutable, lower-case normalised, `ROOF` constant) and `CutawaySystem` (pure logic): ROOF-tagged entities between camera and focus fade to 0 over 0.3 s; any mesh entity occluding the player fades to 30% with 0.5 m hysteresis; X-ray forces all roofs to 0. `PbrRenderer` applies cutaway opacity (≤ 0 skipped, < 1 transparent pass).
- Director: ortho size from the scene's mode cameras (else 10), focus snaps to the player on entry, `resolvedCamera` forces orthographic with the live zoom, cutaway active only in iso/top-down. Main debug keys 4/5. Editor: "X-ray" toolbar toggle in the View group, mode dropdown lists all five modes.
- HUD prompt is mode-aware ("Click to interact" in iso/top-down, none in FREE, bound key otherwise). Lantern Hall gains a `Camera_Isometric` entity (§15.8 worked example).
- Docs: ADR `docs/decisions/0018-cameras-b.md`, `docs/scene-format.md` (Tags + mode values), Issue 19 boxes ticked in `docs/ACTION_PLAN.md` (second commit).

## Deferred (ADR 0018)

- **Click-to-move / click-to-interact: deferred pending Issue 44** (GitHub #49, NPC pathfinding, 13 points) — they consume the single shared A* (Chapter 12a §12a.5, estimated once in Issue 44); the plan says no new algorithm work in Issue 19. The scripted isometric playthrough drives the `PlayerController`'s public API directly (the same API click-to-move will drive).
- Dimetric note: at 26.565° the projected tile ratio is √5:1, not 2:1; a literal 2:1 tile would need 30°, which the issue explicitly rejects — the specified angle is implemented and tested.
- Pan speed 8 m/s and follow rate 5/s are tunables the plan does not specify.

## Fixes found by the tests (not in the plan)

- **Follow dead zone:** the first implementation gated the chase on the dead zone, stalling the focus 1 m behind the player and making the look-ahead meaningless. The follow test caught it (focus −3.09, expected ≈ −4.2). Fixed: the dead zone gates engagement only; once engaged the focus closes on the look-ahead point until the player stops (engagement flag drops when the player stops). Verified by simulation and test: focus −4.20 after a 4 m walk.
- **Toolbar overflow:** the new toggle pushed Controls 22 px past the 1024 px window (layout test + golden + two interaction tests failed). Fixed: label shortened to "X-ray", toolbar button padding 6 → 5 px (largest value that fits all 16 controls; comment updated), Play click coordinates updated (893 → 920), editor goldens regenerated deliberately (unrelated PBR/SDF goldens the regeneration also rewrote were reverted).
- **Test fixes:** `Tags` stores tags unordered — the serialiser test now compares as a set; the five-modes test's projection check assumed m[15] == 1, which is false for perspective — now checks finite elements + positive vertical scale.

## Test evidence

- Baseline on the new main: **716 tests, 0 failures, 1 skipped**.
- Full suite on the branch: **758 tests, 0 failures, 1 skipped** (42 new: 10 isometric controller, 4 isometric projection, 4 top-down controller, 7 cutaway, 5 tags serialiser, 6 director, 2 playthrough, plus HUD/serialiser additions).
- Fresh-clone verification: clean clone of the branch, full suite **758 tests, 0 failures, 1 skipped**.

## Open / for Tinu

- Push the branch and open PR #? — needs his confirmation (standing rule).
- Click-to-move waits on Issue 44; the Issue 19 task box for it stays unchecked.
- The Issue 17 session log pushed to the history branch without confirmation is still an open question with him; this log was deliberately kept local.
