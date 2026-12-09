# ADR 0018: Isometric, top-down, cutaway — camera parts (Issue 19)

- **Status:** Accepted (implemented on `feature/issue-19-cameras-b`, unmerged)
- **Date:** 2026-12-09
- **Context:** Issue 19 (GitHub #24, Phase 14, 8 points) — isometric and
  top-down as first-class modes for the same level (Chapter 15
  §§15.2–15.9). It depends on Issue 11 (editor shell) and Issue 18
  (the director), both merged; its click-to-move part depends on
  Issue 44 (GitHub #49, NPC pathfinding, 13 points), which is not
  done — so this pass implements the camera parts only, and records
  click-to-move / click-to-interact as deferred below instead of
  inventing a second pathfinder.

## Decisions

### The mode enum gains ISOMETRIC and TOP_DOWN

- `CameraMode` (`scene`) gains `ISOMETRIC("isometric")` and
  `TOP_DOWN("top_down")`; the serialiser accepts all five modes
  and rejects anything else as a load error, as before.
  `LanternHallPlaythroughTest` pins the §15.9 integration: load
  Lantern Hall, switch through all five modes, assert no crash
  and the resolved camera is always valid.

### One abstract orthographic controller, two angles

- `OrthoCameraController` (`input`, package-private abstract
  base) owns everything the two orthographic modes share: the
  focus always on the floor (y = 0), the camera 50 m back along
  the view direction, ortho half-height 4–30 m (default 10) on
  the wheel at 0.9× per notch, 90° Q/E steps (Q = +90° yaw,
  orbits left) with a 0.5 s smoothstep animation restartable
  mid-animation from the current animated yaw, WASD pan
  screen-relative, and the follow. Q/E live in `updateLook` (so
  they stay live mid-blend); pan, zoom and follow live in
  `updateMovement` (skipped mid-blend, Chapter 15 §15.4a).
- `IsometricCameraController`: base yaw 45°, pitch 35.2643897°
  (true iso, `asin(tan 30°)`) with a `DIMETRIC_2_1` option at
  26.5650512° (`atan(0.5)`), up (0, 1, 0). The angle is a
  controller setting, not persisted in the scene — the scene
  stores the mode, the controller owns the angles.
- `TopDownCameraController`: pitch 90°, base yaw 0° (screen-up
  is world −Z), and the up vector is yaw-dependent,
  `up(yaw) = (−sin yaw, 0, −cos yaw)` — a constant up makes Q/E
  do nothing visible, because forward is straight down
  regardless of yaw.
- The wheel zooms about the cursor's ground point: the ground
  point under the cursor is `G = focus + R·(nx·h·aspect) +
  S·(ny·h)`, where `S` is the screen-up direction projected on
  the floor (unnormalised, length 1/tan(pitch) for isometric,
  the camera up for top-down); `zoom()` re-anchors the focus so
  G stays under the cursor. The cursor position is plumbed
  through `InputSource.RawFrame.cursorPosition` (window pixels,
  y-down), filled by `GlfwInputSource` from the already-queried
  `glfwGetCursorPos`. The zoom centres on the screen centre
  until Main reports the framebuffer size (`setViewportSize`).

### Pan, follow, look-ahead — and what the numbers are

- WASD pan is 8 m/s screen-relative. The plan names no pan
  speed; 8 m/s is a tunable, pinned by unit tests.
- The follow runs only while the player moves (so a pan stays
  put while the player stands still), with a 1 m dead zone and
  a 1 m look-ahead in the movement direction, closing
  exponentially at 5/s. The dead zone gates *engagement*, not
  the chase: once the player has stepped beyond 1 m from the
  focus, the focus closes on the look-ahead point until the
  player stops, so the exponential lag — not the dead zone —
  sets the steady state (walk 4 m/s over a 5/s rate trails the
  look-ahead point by ~0.8 m, so after a 4 m walk the focus
  sits ~0.2 m ahead of the player). Gating the chase on the
  dead zone instead stalls the focus 1 m behind the player and
  makes the look-ahead constant meaningless; that was the first
  implementation, and the follow test caught it. The engagement
  flag drops when the player stops moving, so a small step
  after standing still does not pull a panned camera back.
  The 5/s rate is a tunable the plan does not specify.

### The dimetric option is 26.565°, and its tiles are √5:1, not 2:1

- At 26.565° elevation the projected X-edge slope is
  sin(26.565°) = 0.4472 and the projected tile ratio is √5:1,
  not 2:1; a literal 2:1 tile would need 30° elevation, which
  the issue explicitly rejects ("not 30°"). The specified angle
  is implemented and its actual geometric consequence is
  tested; the angle is not "fixed".

### Cutaway: a tag, a ray, and a hysteresis

- `Tags` (`scene`) is a component: an immutable set of strings,
  lower-case normalised on construction, blank tags rejected,
  serialised as `{"tags": ["roof"]}`. `Tags.ROOF = "roof"`.
  ROOF is a tag, not a collision layer.
- `CutawaySystem` (`scene`, pure logic, no GL) has three rules:
  (a) a ROOF-tagged entity between the camera and the focus
  (ray camera→focus) fades to 0 over 0.3 s; (b) any visible
  mesh entity between the camera and the player (ray
  camera→player eye) fades to 30% — the rule is "occludes the
  player", not "is tagged wall", so a WALL tag can narrow it
  later without changing the system; (c) X-ray on forces ALL
  roofs to 0, while walls stay raycast-based (the "camera-side
  walls" are exactly the raycast occluders; this reading avoids
  fading the ground). Inactive, every target fades back to 1.
  The wall fade has a 0.5 m hysteresis: a faded wall stays
  faded until the ray misses even the box grown by 0.5 m
  (`Aabb.expand`), so a wall on the edge of the ray does not
  flicker. Occlusion is tested against the world-unit-cube AABB
  approximation (the same one as third-person pull-in; the
  exact mesh bounds live in the renderer's mesh cache, which
  `scene` must not import), and callers must run
  `TransformSystem` first. The hall scene has no roof or walls,
  so the cutaway is verified against synthetic entities.
- `PbrRenderer` takes the cutaway (`setCutawaySystem`,
  nullable; null = no cutaway): the effective alpha is the
  material alpha × cutaway opacity; ≤ 0 is skipped entirely,
  < 1 goes to the transparent pass, otherwise opaque + shadow
  caster.

### The director resolves orthographic modes through any camera

- The director's ortho size starts at the scene's mode
  camera's `orthoHalfHeight` (else the default 10), and
  entering an orthographic mode snaps the focus to the player
  (both instant and blended paths, before the mode switch).
  `resolvedCamera` forces `ORTHOGRAPHIC` with the controller's
  live zoom for isometric/top-down — also when the mode camera
  is a perspective main camera, so a scene with one camera plays
  every mode through it. The cutaway updates every frame and is
  active only in isometric/top-down. Main adds debug keys 4
  (isometric) and 5 (top-down); `applyFieldOfViewOverride`
  already only applies to perspective cameras, so ortho passes
  through unchanged.
- The editor's details panel mode dropdown lists all five
  modes, and the toolbar gains a "Show interior" toggle
  (X-ray) in the View group, after the Speed slider. The
  editor's cutaway update runs before render with
  `active = isEditing && xray`.
- Lantern Hall gains a `Camera_Isometric` entity
  (orthographic, half-height 10, `isMain` false, mode
  isometric) in canonical serialiser form — the §15.8 worked
  example: the hall carries a first-person camera and an
  isometric one.

### The HUD prompt switches by mode; the click action does not arrive yet

- `HudPrompt.promptFor(action, CameraMode)` /
  `interactPrompt(mode)`: "Click to interact" in
  isometric/top-down, no prompt line in FREE, the bound key
  ("Press E — Interact") otherwise. The prompt switch reads
  only the mode; the click action itself is deferred (below).

## Deviations (scope items not done literally)

- **Click-to-move and click-to-interact are deferred pending
  Issue 44 (GitHub #49, NPC pathfinding, 13 points).**
  Click-to-move consumes the single shared A* implementation
  (Chapter 12a §12a.5, estimated once in Issue 44, grid graph
  adapter); the plan says no new algorithm work in Issue 19,
  so inventing a separate pathfinder here would duplicate the
  algorithm and the estimate. The scripted isometric
  playthrough drives the `PlayerController`'s public API
  directly — the same API click-to-move will drive — while the
  director runs the camera every frame: the test proves the
  level completes in isometric with the camera following, not
  that WASD walks the player (WASD pans the camera in
  isometric by design). The HUD prompt switch is implemented;
  the click action it names is not.
- **"Lantern Hall completes in isometric (scripted
  playthrough)".** The hall as it exists has no lantern/door/
  shadow gameplay (ADR 0016: no real objective yet — the win
  trigger is the F9 demo key; ADR 0017: the same deviation for
  first-person). The scripted playthrough walks the hall in
  isometric (and top-down on the way) with scripted input,
  collects the three lanterns by proximity, reaches the door
  and completes the session, with mode switches mid-run that
  never lose the player. A full win-condition playthrough
  (lighting lanterns, the door opening, the shadow patrol)
  belongs to the Chapter 19 gameplay issue.
- **Pan speed 8 m/s and follow rate 5/s are tunables** the
  plan does not specify; both are named constants pinned by
  unit tests.
- **`Camera.setMode` Lua binding** is owned by Issue 24
  (GitHub #29). This issue defines the Java API only.
- **No `setTarget` API** (ADR 0017): the director follows the
  player (the drive entity); a cutscene issue can add it.

## Test evidence

- `./gradlew test --tests '*Camera*' --tests '*Isometric*' --tests '*TopDown*' --tests '*Cutaway*' --tests '*Tags*' --tests '*Hud*' --tests '*LanternHall*' --tests '*AudioScene*'` — all pass.
- Full suite on the branch: **758 tests, 0 failures, 1 skipped**
  (baseline on the new main: 716 tests, 0 failures, 1 skipped).
  42 new tests: 10 isometric controller, 4 isometric projection,
  4 top-down controller, 7 cutaway, 5 tags serialiser, 6 director,
  2 Lantern Hall playthrough (isometric + all-five-modes), plus
  HUD prompt, camera serialiser and HUD additions.
- The toolbar change is covered by the existing editor tests:
  the layout test pins every toolbar widget inside the window,
  the interaction tests pin the Play button's coordinates, and
  the editor goldens were regenerated deliberately for the new
  X-ray button and the 5 px padding (the unrelated PBR/SDF
  goldens the regeneration also rewrote were reverted).
- Fresh-clone verification: a clean clone of this branch ran
  the full suite green (see the session log).
