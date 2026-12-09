# ADR 0017: Camera modes and director — first/third-person, free (Issue 18)

- **Status:** Accepted (implemented on `feature/issue-18-cameras`, unmerged)
- **Date:** 2026-12-09
- **Context:** Issue 18 (GitHub #23, Phase 14, 8 points) — first-person is
  the game's default view and is needed to play at M5, not as an M10
  garnish. It depends on Issue 11 (FREE is the Chapter 04 editor camera)
  and Issue 15 (the player controller). Blockers (Issues 06, 08, 11, 15)
  are all merged. This issue blocks Issue 19 (isometric / top-down).

## Decisions

### The mode lives on the camera component; the director lives in `input`

- `CameraMode` (`FIRST_PERSON`, `THIRD_PERSON`, `FREE`) is a top-level
  enum in the `scene` package, and `Camera` carries a `mode` field
  (default `FIRST_PERSON`, serialised as `"mode"` in scene files, unknown
  values a load error like an unknown projection). The mode is a property
  of the camera entity in the scene (Chapter 15 §15.2), so a level can
  start in any mode: the director's initial mode is the main camera's
  mode.
- `CameraDirector` lives in the `input` package, not `scene`: it drives
  the `PlayerController`, and `scene` may only depend on `core` (the
  architecture's dependency rule — lower modules never import upper
  ones). The director is the runtime that owns the active controller
  and the transitions; `CameraSystem.resolve` is unchanged and stays
  the single-camera rule for callers that do not use a director.
- `ISOMETRIC` / `TOP_DOWN` are **not** in the enum yet. They arrive
  with Issue 19 (GitHub #24), which owns them; a scene file naming
  `"isometric"` today is a load error, never a silent first-person.

### One player controller, three views of it

- First- and third-person share the `PlayerController` movement model:
  the character turns with the camera (mouse look turns the player,
  WASD moves relative to that facing). The difference between the
  modes is camera placement, not movement. A decoupled
  character/camera yaw model is a later refinement if a game needs it.
- `PlayerController.update` is split into `updateLook` and
  `updateMovement` (behaviour-identical composition) so the director
  can honour the transition rule: look stays live while blending,
  movement does not (Chapter 15 §15.4a). The split is pinned by
  unit tests.
- Head bob lives on the eye, never on the feet: `eyePosition()` is
  the physics position plus an optional ±0.02 m sinusoid tied to
  distance walked, off by default, easing in/out over ~1/6 s so
  stopping mid-stride settles the eye back to eye height. The
  physics position is the ground truth, so bob can never move the
  player or accumulate error.
- The interaction ray is the first-person controller's
  `interactionRay()`: eye position plus forward, i.e. through the
  screen centre (the HUD's centre dot). The hit test against the
  physics world arrives with Chapter 09; the ray is the API the
  interaction system consumes.

### Third-person placement and pull-in

- Behind 4 m (wheel 2–8 m), 0.8 m above the head, 0.5 m shoulder
  offset to the right, looking at the head; minimum player distance
  0.5 m. The numbers are the Chapter 15 §15.5/§15.7 contract, named
  as constants.
- Wall pull-in tests the ray from the head to the desired camera
  position against occluder boxes, pulling in to hit − 0.1 m.
  The occluders are the scene's mesh entities approximated as
  their transform's unit cube through the world matrix. The exact
  mesh bounds live in the renderer's mesh cache, which `input`
  must not import; the physics raycast of Chapter 09 replaces
  this approximation. The approximation is honest for the hall as
  it stands (no walls exist in `lantern-hall-audio.scene.json`),
  and the pull-in itself is verified against synthetic occluders.

### Free is the game's spectator camera, not the editor's

- `FreeCameraController` (WASD + QE fly at 3 m/s, mouse-look with
  the ±89° clamp, wheel changes fly speed) re-implements the fly
  semantics of `EditorCamera`. The editor keeps its own camera
  (viewport- and panel-aware, orbit/pan/focus, scene sidecar);
  unifying the two is a cleanup, not part of this issue.

### The director resolves the frame; the scene keeps the player

- The director does not write entity transforms for third-person
  or free views. The player controller keeps writing the player
  pose to the drive entity (so the scene, the audio listener and
  the editor's Play mode all keep seeing the player where the
  player is), and the rendered camera comes from
  `director.resolvedCamera(aspect)`, which Main passes to the
  renderer's camera overload. `PbrRenderer` gained
  `applyFieldOfViewOverride` so the video FOV setting moves the
  director's camera exactly as it moves the scene-resolved one;
  the 2-arg render path refactored onto it, behaviour unchanged.
- Main wires the director in: it attaches where the player
  controller attached, drives `PLAYING` updates through it, renders
  every screen through it when attached, resets to the scene's
  authored mode on (re)start, and offers debug mode switches on
  keys 1/2/3 (Chapter 15 §15.7). The editor's Play mode still uses
  the first-person controller directly; director integration there
  is a follow-up.
- The `isMain` clarification (Chapter 03 §3.2.1, now in the plan):
  exactly one camera may have `isMain = true`; any number of
  `isMain = false` cameras may exist, each with a mode, and the
  director chooses between them by mode. The editor's details
  panel gained a Mode dropdown and preserves the mode across
  every camera edit (previously every edit would have reset it
  to first-person via the 6-argument constructor, which now
  delegates to `FIRST_PERSON`).

### Fallback

- If the target (the player entity) is destroyed, the director
  falls back to FREE before any controller runs — the player
  controller must never be asked to write a destroyed entity —
  and the spectator camera spawns at the current pose, so the
  fall is a freeze of the view, not a jump to a default.

## Deviations (scope items not done literally)

- **"Lantern Hall completes in first-person (scripted
  playthrough)".** The hall as it exists has no lantern/door/
  shadow gameplay (ADR 0016: no real objective yet — the win
  trigger is the F9 demo key). The scripted playthrough
  (`LanternHallPlaythroughTest`, integration layer) walks the
  hall in first-person with scripted input, collects the three
  lanterns by proximity, reaches the door (the exit) and
  completes the session, with mode switches mid-run that never
  lose the player. A full win-condition playthrough (lighting
  lanterns, the door opening, the shadow patrol) belongs to the
  Chapter 19 gameplay issue, not to the camera issue.
- **`Camera.setMode` Lua binding** is owned by Issue 24 (GitHub
  #29). This issue defines the `CameraMode`/`CameraDirector`
  Java API only.
- **No `setTarget` API.** The Chapter 15 sketch lists one, for
  cutscenes; the director follows the player (the drive entity)
  and nothing in this issue needs to retarget it. A cutscene
  issue can add it.
- **Gravity pauses mid-blend.** "Input ignored for movement"
  is implemented as skipping the whole movement step, which
  includes gravity — a player who switches modes mid-jump hangs
  for at most 0.8 s, then resumes falling. Accepted as a
  limitation; splitting gravity out of the movement step is a
  refinement if it ever matters.
- **Menu background follows the director.** Every screen renders
  through the director when attached, so pausing in
  third-person keeps the third-person view behind the pause
  menu instead of snapping to first-person.

## Test evidence

- `./gradlew test --tests '*Camera*'` plus the new controller,
  director and playthrough tests: all pass.
- Full suite on the branch: **716 tests, 0 failures, 1 skipped**
  (baseline on main was 681 tests, 0 failures, 1 skipped, with
  one flaky SmokeTest GPU-leak failure observed once in two
  baseline runs — it did not recur on the branch). 35 new tests:
  12 director, 6 third-person, 5 free, 5 first-person/head-bob,
  2 player-controller split, 1 camera component, 3 camera
  serializer, 1 Lantern Hall playthrough (integration).
- Fresh-clone verification: a clean clone of this branch ran
  the full suite green (see the session log).
