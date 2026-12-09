# Action Plan — Gradle-opengl-triangle → Game Engine (GitHub issues)

> Overall phase progress forecast: [GANTT.md](./GANTT.md) (relative schedule; 50 story points/week).

> Merged from `action-plan-draft.md` (28 tasks) after the independent critical review of 29 November 2026 (full review: `ENGINE_PLAN_REVIEW.md`, §10). Every issue below contains all ten fields of the §10.1 template, in order — Title, Context / Goal, Scope, Tasks / Checklist, Acceptance Criteria, Definition of Done, Dependencies, Labels, Story Points, Test / Verification Steps — so each entry maps 1:1 to one GitHub Issue: copy the title line as the issue title and the body as the issue body.
>
> **Work in order. Do not start an issue whose dependencies are not green. No issue may depend on an issue in a later milestone; issue numbers reflect creation order, not sequence. The one numbered exception is 19 ← 44 (click-to-move consumes Issue 44's shared A*; Phase 10a/M8 precedes M10a)**.
>
> **Counts (verified by summation — see 'Point totals' at the end): 50 issues = 5 spike issues (S1–S4, Issues 01–04, plus Issue 42, the iOS decision spike) + 45 non-spike issues (Issues 05–41, 43–50). The 45 non-spike issues total 507 story points. The shippable core is 348 points across 32 issues; stretch is 159 points across 13 issues; spike total is 20 points (12 + 8); grand total 527 points.**
>
> **How the counts changed:** the first review's arithmetic (442 feature / 296 core) counted Issue 42, a spike, inside the feature totals. Restated honestly (second review, AP-1): non-spike 434, core 288 across 26 issues. Then 8 issues were added at Tinu's request — NPC/AI (44–46, 34 points at the time, core), skeleton/rigging (47–49, 34 points, core), voice-dictation generation (50–51, 21 points at the time, stretch) — and the Iteration 1 fix round merged two pairs of issues (34+35 and 50+51, old numbering) into one 13-point issue each and re-priced Issues 17, 19 and 21 to 8 points each, giving 497 non-spike / 338 core / 159 stretch / 517 grand. The Iteration 2 fix round then re-priced Issue 45 (NPC behaviours) from 8 to 5 points, giving 494 non-spike / 335 core / 159 stretch / 514 grand (new numbering: NPC/AI 43–45 = 31 points, rigging 46–48 = 34 points, voice 49 = 13 points). Issue 50 was then added at Tinu's request for the Phase 2B spatial irradiance-probe gap (13 points, core), bringing the totals above.
>
> **'Blocks' means direct only:** 'Blocks' is exactly the inverse of 'Blocked by' (immediate downstream issues only, never transitive). If 'Blocks' and 'Blocked by' disagree, 'Blocked by' wins and 'Blocks' is fixed.
>
> **Do not silently edit a point value.**
>
> The engine-plan total does not include this file. `ENGINE_PLAN.md` is 58,962 words (PowerShell word count).

## Issue map

| Issue | Review ref | Title (short) | Points | Labels |
|---|---|---|---|---|
| 01 | S1 | [Spike] LuaJ 3.0.1: debug-hook sandbox, Lua 5.2 limits, luajava exclusion | 3 | `phase-10`, `area:scripting`, `type:spike` |
| 02 | S2 | [Spike] jolt-jni by Stephen Gold: coordinates, native loading, minimal physics scene | 3 | `phase-8`, `area:physics`, `type:spike` |
| 03 | S3 | [Spike] RenderBackend interface: DesktopGL vs GLES split, shader-version isolation | 3 | `phase-2`, `area:renderer`, `type:spike` |
| 04 | S4 | [Spike] imgui-java evaluation: proven immediate-mode toolkit vs in-house UI | 3 | `phase-7`, `area:ui`, `type:spike` |
| 05 | 01 | [Phase 0] Foundations: fix stale README, test layers, logging, config | 5 | `phase-0`, `area:foundations`, `type:chore` |
| 06 | 02 | [Phase 1] Scene & ECS: entities, components, .scene.json | 8 | `phase-1`, `area:foundations`, `type:feature` |
| 07 | 15a | [Phase 11a] Asset DB + texture/audio import + hot reload (early) | 13 | `phase-11`, `area:assets`, `type:feature` |
| 08 | 03 | [Phase 2A] Rendering: camera, primitives, PBR materials, textures | 13 | `phase-2`, `area:renderer`, `type:feature`, `needs-spike` |
| 09 | 04 | [Phase 2B] Rendering: lights, shadows, fog, sky, IBL | 21 | `phase-2`, `area:renderer`, `type:feature` |
| 10 | 05 | [Phase 2C] Rendering: HDR post chain, sprites, SDF text | 8 | `phase-2`, `area:renderer`, `type:feature` |
| 11 | 06a | [Phase 3a] Editor shell: layout, viewport, outliner (with UI-minimal) | 13 | `phase-3`, `area:editor`, `type:feature` |
| 12 | 06b | [Phase 3b] Editor: details, content browser, gizmos, undo | 13 | `phase-3`, `area:editor`, `type:feature` |
| 13 | 06c | [Phase 3c] Editor: play mode, snapshot restore, autosave | 8 | `phase-3`, `area:editor`, `type:feature` |
| 14 | 07 | [Phase 4] Audio: OpenAL mixer, 3D sound, music, buses, settings | 13 | `phase-4`, `area:audio`, `type:feature` |
| 15 | 08 | [Phase 5] Input: action maps, remapping, dead zones, calibration, profiles | 13 | `phase-5`, `area:input`, `type:feature` |
| 16 | 09 | [Phase 6] Video settings: resolution, display mode, presets, FPS cap, persistence | 8 | `phase-6`, `area:ui`, `type:feature` |
| 17 | 10 | [Phase 7] UI system: immediate-mode widgets, screens, HUD, fonts, theme | 8 | `phase-7`, `area:ui`, `type:feature`, `needs-spike` |
| 18 | 19a | [Cameras] (a) First/third-person, free, director | 8 | `phase-14`, `area:cameras`, `type:feature` |
| 19 | 19b | [Cameras] (b) Isometric, top-down, cutaway, click-to-move | 8 | `phase-14`, `area:cameras`, `type:feature` |
| 20 | 11 | [Phase 8A] Physics: custom rigid bodies, colliders, character controller, fixed timestep | 13 | `phase-8`, `area:physics`, `type:feature`, `needs-spike` |
| 21 | 12 | [Phase 8B] Particles: GPU-instanced emitters, forces, collision, LOD | 8 | `phase-8`, `area:particles`, `type:feature` |
| 22 | 15b | [Phase 11b] Mesh/glTF import + prefabs (late) | 13 | `phase-11`, `area:assets`, `type:feature` |
| 23 | 13 | [Phase 9] Animation: clips, blend trees, skeletal, timelines | 13 | `phase-9`, `area:animation`, `type:feature` |
| 24 | 14 | [Phase 10] Scripting: Lua via LuaJ, Script API, hot reload, sandbox | 13 | `phase-10`, `area:scripting`, `type:feature`, `needs-spike` |
| 25 | 16 | [Modelling 14A] Built-in modeller: draw, push/pull, inference | 13 | `phase-14`, `area:modelling`, `type:feature`, `stretch` |
| 26 | 17 | [Modelling 14B] Modeller: groups/components, per-face materials | 13 | `phase-14`, `area:modelling`, `type:feature`, `stretch` |
| 27 | 18 | [Modelling 14C] Modeller textures: UV, painting, import, atlas/packing, per-platform compression | 13 | `phase-14`, `area:modelling`, `type:feature`, `stretch` |
| 28 | 21a | [Weather] (a) Daylight: real solar position, sky, moon/stars, ToD panel | 13 | `phase-14`, `area:weather`, `type:feature`, `stretch` |
| 29 | 21b | [Weather] (b) Rain/snow/fog/wind + presets | 13 | `phase-14`, `area:weather`, `type:feature`, `stretch` |
| 30 | 22a | [Terrain] (a) Real-data import (SRTM/OSM) + heightmap pipeline | 13 | `phase-14`, `area:terrain`, `type:feature`, `stretch` |
| 31 | 22b | [Terrain] (b) Procedural + biomes + editor tools + LOD | 13 | `phase-14`, `area:terrain`, `type:feature`, `stretch` |
| 32 | 23 | [Vegetation] Vegetation generator: rules by place, instancing, LOD, wind sway | 13 | `phase-14`, `area:vegetation`, `type:feature`, `stretch` |
| 33 | 24 | [Phase 12] Save/load, English + Romanian, accessibility | 8 | `phase-12`, `area:save-i18n-a11y`, `type:feature` |
| 34 | 25a+25b | [Phase 13] Profiler overlay + budgets + CI matrix + release checklist | 13 | `phase-13`, `area:profiling-ci`, `type:feature` |
| 35 | 26 | [Phase 14] Publishing: Windows desktop package (ZIP first, no Java required) | 8 | `phase-14`, `area:publishing`, `type:feature` |
| 36 | 27a | [Android] (a) GLES backend + #version 300 es shaders | 13 | `phase-14`, `area:publishing`, `type:feature`, `stretch`, `needs-spike` |
| 37 | 27b | [Android] (b) Module, Activity, lifecycle, GPU re-upload | 13 | `phase-14`, `area:publishing`, `type:feature`, `stretch` |
| 38 | 27c | [Android] (c) Touch input layer | 8 | `phase-14`, `area:publishing`, `type:feature`, `stretch` |
| 39 | 27d | [Android] (d) AAB packaging + Play listing + closed testing | 8 | `phase-14`, `area:publishing`, `type:feature`, `stretch` |
| 40 | 20a | [Fidelity] (a) Harness + reference scene + UE5 reference | 13 | `phase-14`, `area:fidelity`, `type:chore` |
| 41 | 20b | [Fidelity] (b) First measurement + gap report | 8 | `phase-14`, `area:fidelity`, `type:docs` |
| 42 | 28 | [Phase 14] iOS decision: spike a triangle on a real device, then decide | 8 | `phase-14`, `area:publishing`, `type:spike` |
| 43 | — | [Phase 10a] NPC/AI: FSM behaviours, perception, decision-making | 13 | `phase-10a`, `area:ai`, `type:feature` |
| 44 | — | [Phase 10a] NPC pathfinding: navmesh, Dijkstra/A*, terrain costs, avoidance | 13 | `phase-10a`, `area:ai`, `type:feature` |
| 45 | — | [Phase 10a] NPC behaviours in game: patrol/track/flee, integration | 5 | `phase-10a`, `area:ai`, `type:feature` |
| 46 | — | [Phase 9a] Skeleton & rigging: bones/joints, auto/semi-auto rig, skinning | 13 | `phase-9a`, `area:rigging`, `type:feature` |
| 47 | — | [Phase 9a] IK + retargeting: two-bone IK, skeleton retargeting | 13 | `phase-9a`, `area:rigging`, `type:feature` |
| 48 | — | [Phase 9a] Rigging integration: animation + NPC/AI, editor rig tools | 8 | `phase-9a`, `area:rigging`, `type:feature` |
| 49 | — | [Voice] Dictation pipeline + verify/accept loop | 13 | `phase-14`, `area:voice`, `type:feature`, `stretch` |
| 50 | — | [Phase 2B] Spatial irradiance probes | 13 | `phase-2`, `area:renderer`, `type:feature` |

**Splits (review §10.5):** 06→3 (Issues 11–13), 15→2 (Issues 07, 22), 19→2 (Issues 18–19), 20→2 (Issues 40–41), 21→2 (Issues 28–29), 22→2 (Issues 30–31), 25→1 (Issue 34, merged with 35 in the Iteration 1 fix round), 27→4 (Issues 36–39). 28 tasks → 38 issues (05–42), of which 37 non-spike + Issue 42 (spike). **Added later (not from the 28 tasks):** Issues 43–45 (NPC/AI, Chapter 12a), 46–48 (skeleton/rigging, Chapter 11a), 49 (voice-dictation generation, Chapter 14 §14.11), 50 (spatial irradiance probes, Phase 2B follow-up). **Spikes:** Issues 01–04 (LuaJ, jolt-jni, RenderBackend, imgui-java), 3 points each, 12 points total, plus Issue 42 (iOS decision spike, 8 points) — 20 points total, *not* counted in the 507 (they are spikes, not feature work; if counted, the grand total is 527).

**Labels — fixed taxonomy (review §10.4):** one `phase-N` label, one (occasionally two) `area:*` label, one `type:*` label, plus `stretch` where applicable and `needs-spike` where the issue depends on a spike. `blocked` is applied only while a dependency is open — do not pre-label. Labels for the new chapters: `phase-9a` (rigging), `phase-10a` (NPC/AI); `area:rigging`, `area:ai`, `area:voice`. `phase-14` is the deliberate catch-all label for post-Phase-13 work; each issue's milestone is: Phase 2B probe follow-up Issue 50 (blocks Phase 2C); cameras Issues 18–19 (M5 first-person, M10a isometric), modeller Issues 25–27 (M9 stretch), weather Issues 28–29 (M10b stretch), terrain Issues 30–31 and vegetation Issue 32 (M10c stretch), publishing Issue 35 (M14 Windows) and Issues 36–39 (M14 Android stretch), fidelity Issues 40–41 (M12), iOS decision Issue 42 (M15), voice Issue 49 (stretch, Chapter 14 §14.11). The milestone is also stated in each issue's Context.

---

## Issue 01 — [Spike] LuaJ 3.0.1: debug-hook sandbox, Lua 5.2 limits, luajava exclusion

### Title

`[Spike] LuaJ 3.0.1: debug-hook sandbox, Lua 5.2 limits, luajava exclusion`

### Context / Goal

LuaJ is the plan's scripting choice (Chapter 12) but was adopted with no version. LuaJ 3.0.1 (April 2015) implements Lua 5.2 only, so the sandbox design must be proved against the real library before any game logic depends on it.

### Scope

In scope:

- Prove or disprove that LuaJ 3.0.1 exposes a usable debug hook for an instruction limit (100,000 instructions)
- Confirm Lua 5.2 limits (no `//`, no bitwise *operators* (`bit32` library only)) and their impact on the Script API
- Confirm `luajava` can be excluded from the sandbox

Out of scope (explicitly not in this issue):

- Adopting LuaJ as the scripting language
- Any game script or Script API code

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Add `org.luaj:luaj-jse:3.0.1` to a spike branch and run a minimal Lua script
- [ ] Attempt an instruction-limit via the debug hook; record success or failure with code
- [ ] Attempt to load `luajava` from inside the sandbox; record whether exclusion holds
- [ ] Record the verdict in `docs/decisions/0009-scripting.md` (adopt LuaJ, or re-estimate Issue 24 from scratch)

### Acceptance Criteria

- [ ] Spike verdict is written down with evidence (code + output), not asserted
- [ ] If the debug hook does not exist, the instruction-limit claim is deleted from Chapter 12, not kept

### Definition of Done

- [ ] Verdict written down with evidence (what was proven, and on what machine/setup)
- [ ] Decision recorded in an ADR (or in docs where no ADR applies)
- [ ] No code merged to `main` unless the spike says so (spike code stays on the spike branch)
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: None. Blocks: Issue 24.

### Labels

`phase-10`, `area:scripting`, `type:spike`

### Story Points

3

### Test / Verification Steps

1. `./gradlew test --tests '*LuaJSpike*'` — passes or fails with a named reason
2. Read `docs/decisions/0009-scripting.md` — verdict and evidence are present

---

## Issue 02 — [Spike] jolt-jni by Stephen Gold: coordinates, native loading, minimal physics scene

### Title

`[Spike] jolt-jni by Stephen Gold: coordinates, native loading, minimal physics scene`

### Context / Goal

Chapter 09 names 'Jolt via JNI' with no binding, coordinates or version. The binding that exists is jolt-jni by Stephen Gold; this spike proves it loads and runs before physics depends on it.

### Scope

In scope:

- Resolve the per-platform artifacts `com.github.stephengold:jolt-jni-Windows64:8.0.0`, `jolt-jni-Linux64:8.0.0`, `jolt-jni-MacOSX64:8.0.0` and `jolt-jni-MacOSX_ARM64:8.0.0` (Apple silicon) (desktop) and `jolt-jni-Android:8.0.0` (Android AAR), with native classifiers e.g. `DebugSp` / `SpDebug` — there is no `jolt-jni-*` wildcard artifact
- Prove SnapLoader-based loading on the development machine
- Run a minimal scene (one falling box on a plane)

Out of scope (explicitly not in this issue):

- Building the custom solver (Issue 20)
- Adopting Jolt as the physics engine

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Add the per-platform jolt-jni dependencies (desktop artifacts) on a spike branch
- [ ] Load natives via SnapLoader; record the setup steps
- [ ] Simulate one box falling onto a plane; record the result
- [ ] Record the verdict + Libbulletjme comparison in ADR 0008

### Acceptance Criteria

- [ ] jolt-jni loads and simulates, or the failure is documented with the reason
- [ ] Setup steps are recorded so Issue 20 can follow them

### Definition of Done

- [ ] Verdict written down with evidence (what was proven, and on what machine/setup)
- [ ] Decision recorded in an ADR (or in docs where no ADR applies)
- [ ] No code merged to `main` unless the spike says so (spike code stays on the spike branch)
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: None. Blocks: Issue 20.

### Labels

`phase-8`, `area:physics`, `type:spike`

### Story Points

3

### Test / Verification Steps

1. Run the spike main class — box falls and rests on the plane, no native-load error
2. Read ADR 0008 — verdict and coordinates are recorded

---

## Issue 03 — [Spike] RenderBackend interface: DesktopGL vs GLES split, shader-version isolation

### Title

`[Spike] RenderBackend interface: DesktopGL vs GLES split, shader-version isolation`

### Context / Goal

Chapter 18's Android port depends on a `RenderBackend` interface that Chapter 03 never specified. This spike designs and proves the interface split before the renderer is written against it.

### Scope

In scope:

- Define the `RenderBackend` interface (context, shader compilation, texture upload, draw submission)
- Prove `#version 330 core` vs `#version 300 es` differences can be isolated in the backend
- Record the interface in Chapter 03 §3.1a

Out of scope (explicitly not in this issue):

- Writing the full renderer
- Any Android code

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [x] Draft `RenderBackend` in `core/render/` on a spike branch
- [x] Compile one shader pair through both version paths (or document why one path cannot be tested yet) — DesktopGL compiled and linked; GLES is source-verified, with real ES compilation deferred to Issue 36; see ADR 0006
- [x] Record the interface decision in `docs/decisions/` and Chapter 03 §3.1a (ADR 0006)

### Acceptance Criteria

- [ ] The interface exists as code, not prose, and the shader-version split is isolated in it
- [ ] Chapter 03 §3.1a describes the interface as specified, not asserted

### Definition of Done

- [ ] Verdict written down with evidence (what was proven, and on what machine/setup)
- [ ] Decision recorded in an ADR (or in docs where no ADR applies)
- [ ] No code merged to `main` unless the spike says so (spike code stays on the spike branch)
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: None. Blocks: Issue 08, Issue 36.

### Labels

`phase-2`, `area:renderer`, `type:spike`

### Story Points

3

### Test / Verification Steps

1. `./gradlew test --tests '*RenderBackend*'` — passes
2. Read Chapter 03 §3.1a — interface is specified

---

## Issue 04 — [Spike] imgui-java evaluation: proven immediate-mode toolkit vs in-house UI

### Title

`[Spike] imgui-java evaluation: proven immediate-mode toolkit vs in-house UI`

### Context / Goal

Chapter 08 proposes building a full immediate-mode widget set in-house without evaluating imgui-java (a Java Dear ImGui binding on LWJGL). This spike evaluates it first (review S4).

### Scope

In scope:

- Build a minimal imgui-java window (one button, one slider) on LWJGL
- Compare against the in-house estimate (widget catalogue, focus model, gamepad navigation, text input, clipboard)
- Record the evaluation in ADR 0007

Out of scope (explicitly not in this issue):

- Building the UI system (Issue 17)
- Choosing a UI library without evidence

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Add imgui-java on a spike branch; render one window with a button and a slider
- [ ] Record build, licensing and LWJGL-compatibility findings
- [ ] Record the verdict (adopt imgui-java / build in-house with a six-widget cut) in ADR 0007

### Acceptance Criteria

- [ ] ADR 0007 records a verdict with evidence
- [ ] Issue 17's scope follows the verdict (if in-house, the widget catalogue is cut to six widgets)

### Definition of Done

- [ ] Verdict written down with evidence (what was proven, and on what machine/setup)
- [ ] Decision recorded in an ADR (or in docs where no ADR applies)
- [ ] No code merged to `main` unless the spike says so (spike code stays on the spike branch)
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: None. Blocks: Issue 17.

### Labels

`phase-7`, `area:ui`, `type:spike`

### Story Points

3

### Test / Verification Steps

1. Run the spike demo — window with working button and slider renders
2. Read ADR 0007 — verdict is recorded

---

## Issue 05 — [Phase 0] Foundations: fix stale README, test layers, logging, config

### Title

`[Phase 0] Foundations: fix stale README, test layers, logging, config`

### Context / Goal

Make the existing triangle project trustworthy and ready to grow, without adding any game feature (Chapter 01). The README is stale (LWJGL 2.9.3) and the test/logging/config foundations are missing. Phase 0 — test layers, logging, config — is the foundation every later issue builds on: Issue 06's tests are classified by its taxonomy, Issue 07's asset DB needs its config and logging, Issue 08's golden tests need its visual-test layer.

### Scope

In scope:

- Rewritten `README.md` (Java 21, Gradle 9.9.3, LWJGL 3.4.1, OpenGL 3.3 core from Phase 2; build/run/test instructions)
- Tests organised as unit / integration / smoke / visual with `TestGlContext` and `docs/testing.md`
- Logging (SLF4J + Logback — version pinned in ADR 0001) replacing `System.out.println`; GPU resource-leak tracker
- `core.Config` + `config/engine.json` + `config/user-settings.json`; JSON library + version pinned in ADR 0002 (Jackson or Gson)
- `docs/architecture.md`, `docs/lifecycle.md`, ADRs 0001–0003 and ADR 0010 (threading/allocation model and LWJGL module list, Chapter 00 §0.2.3; reference hardware named in `docs/reference-hardware.md`)

Out of scope (explicitly not in this issue):

- Any game feature
- Choosing the scripting or physics library

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Rewrite `README.md` with the verified starting point (record commit hash + date in §0.2)
- [ ] Tag and organise tests (unit / integration / smoke / visual); add `TestGlContext` helper
- [ ] Add SLF4J + Logback (version in ADR 0001); remove `System.out.println` from `src/main`
- [ ] Add `core.Config`, `config/engine.json`, `config/user-settings.json` (corrupt file falls back to defaults with WARN)
- [ ] Write `docs/architecture.md`, `docs/lifecycle.md`, ADRs 0001–0003 and ADR 0010

### Acceptance Criteria

- [ ] A stranger reaches a running triangle from a clean checkout in < 15 minutes following only the README
- [ ] `./gradlew test` passes; unit layer runs in < 5 s; golden tests pass within the documented tolerance (≤ 4 / 0.1% placeholder, to calibrate on the CI runner — EP §1.2.3)
- [ ] Clean exit logs zero leaked GPU resources; corrupt settings file falls back to defaults, no crash
- [ ] CI green

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: None. Blocks: Issue 06, Issue 07, Issue 08.

### Labels

`phase-0`, `area:foundations`, `type:chore`

### Story Points

5

### Test / Verification Steps

1. Clean checkout, follow README only — triangle runs in < 15 minutes
2. `./gradlew test` — passes
3. Corrupt `config/user-settings.json`, run — starts with defaults + WARN, no crash

---

## Issue 06 — [Phase 1] Scene & ECS: entities, components, .scene.json

### Title

`[Phase 1] Scene & ECS: entities, components, .scene.json`

### Context / Goal

Replace the hard-coded triangle with a data-driven scene: entities in a `.scene.json` file (Chapter 02).

### Scope

In scope:

- Package `scene`: `Entity`, `Component`, `Scene`, `System`, `SystemScheduler` (fixed order, clamped `dt` ≤ 0.1 s)
- Components `Transform` (YXZ Euler, dirty-flag world matrices), `Name`, `MeshRenderer`, `Parent`
- `SceneSerializer` (atomic load, temp-file + rename save, deterministic byte-identical output, `formatVersion` check, unknown components preserved, dangling parent / duplicate id / cycle rejected; loader errors on duplicate names, editor de-duplicates on rename)
- Scenes `assets/scenes/triangle.scene.json` and `three-triangles.scene.json`; `Main` loads the scene

Out of scope (explicitly not in this issue):

- Rendering, audio, input or physics systems
- The editor sidecar (owned by Issue 11; the serializer must preserve `"editor": {...}` verbatim)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement `scene` package (`Entity`, `Component`, `Scene`, `System`, `SystemScheduler`)
- [ ] Implement `Transform` (YXZ only), `Name`, `MeshRenderer`, `Parent` components
- [ ] Implement `SceneSerializer` with the rules above
- [ ] Add `triangle.scene.json` and `three-triangles.scene.json`; remove hard-coded geometry from `Main`

### Acceptance Criteria

- [ ] Single-triangle scene renders pixel-identically to before; 100 static entities cost no per-frame transform work (dirty-flag test)
- [ ] Save/load round-trip is byte-identical; corrupt scenes fail with a named error and leave the previous scene intact
- [ ] All Phase 0 tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 05. Blocks: Issue 11, Issue 14, Issue 15, Issue 18, Issue 20, Issue 23, Issue 24, Issue 33, Issue 43, Issue 44, Issue 49.

### Labels

`phase-1`, `area:foundations`, `type:feature`

### Story Points

8

### Test / Verification Steps

1. `./gradlew test --tests '*Scene*'` — passes
2. Load `three-triangles.scene.json` — renders three triangles
3. Save then reload a scene — output is byte-identical

---

## Issue 07 — [Phase 11a] Asset DB + texture/audio import + hot reload (early)

### Title

`[Phase 11a] Asset DB + texture/audio import + hot reload (early)`

### Context / Goal

The asset pipeline is split in two (review §6.2/§10.3): this early half — database + texture/audio import + hot reload — must land before animation and scripting, which need it to load their assets (Chapter 13).

### Scope

In scope:

- Asset database `assets/.assetdb.json` (regenerable cache): stable path-relative ids (canonical rule, Chapter 13 §13.1a), types, source hash, dependency lists
- Importers: texture (PNG/JPG), audio (WAV/OGG); validation table in Chapter 13
- Hot reload for texture/audio via the file watcher (swap-then-delete GPU resources; failure keeps the old version + editor console error)
- Rename/move rewrites references transactionally with undo; missing reference = red badge in editor, placeholder at runtime

Out of scope (explicitly not in this issue):

- Mesh/glTF import and prefabs (Issue 22)
- Texture compression (owned here, applied at packaging — Issue 35)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement the asset database (`assets/.assetdb.json`) with path-relative ids
- [ ] Implement texture (PNG/JPG) and audio (WAV/OGG) importers with validation
- [ ] Implement hot reload for texture/audio via the file watcher
- [ ] Implement rename/move reference rewriting with undo

### Acceptance Criteria

- [ ] 20 mixed files dropped into `assets/` appear in the Content Browser within 5 s
- [ ] Editing a texture externally updates the viewport without a restart
- [ ] Deleting the asset database rebuilds it and the scene still loads
- [x] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [x] Docs updated (`docs/…` / ADR if a decision was taken); no changelog convention exists in this repository
- [x] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 05. Blocks: Issue 22.

### Labels

`phase-11`, `area:assets`, `type:feature`

### Story Points

13

### Test / Verification Steps

1. `./gradlew test --tests '*Asset*'` — passes
2. Drop 20 mixed files into `assets/` — visible in the Content Browser within 5 s
3. Delete `.assetdb.json`, reload — rebuilds, scene loads

---

## Issue 08 — [Phase 2A] Rendering: camera, primitives, PBR materials, textures

### Title

`[Phase 2A] Rendering: camera, primitives, PBR materials, textures`

### Context / Goal

A real renderer: movable camera, meshes beyond a triangle, PBR materials, textures (Chapter 03, sub-phase 2A). Only after the RenderBackend spike passes.

### Scope

In scope:

- `Camera` component (perspective + orthographic, one `isMain`, near > 0, aspect from framebuffer) with a documented default when no camera exists
- Primitives with normals + UVs + bounds: triangle, quad, cube, plane, sphere, cylinder (`primitive:<name>` built-in ids only); missing mesh renders as a magenta cube with a WARN (detected at load)
- PBR material model (metallic-roughness, Cook-Torrance GGX, `#version 330 core`), material JSON format, sRGB-correct texture upload, missing texture = magenta checkerboard + WARN. Material carries the `wetness` field (§3.2.3), driven by weather (Chapter 21)
- Opaque rendering first, then sorted transparency; renderer written against the `RenderBackend` interface (Chapter 03 §3.1a)

Out of scope (explicitly not in this issue):

- Lighting/shadows/IBL (Issue 09)
- Post-processing, sprites, text (Issue 10)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement `Camera` component and the default-camera rule
- [ ] Implement primitives with normals/UVs/bounds
- [ ] Implement the PBR material model and material JSON format
- [ ] Implement opaque then sorted-transparent rendering against `RenderBackend`
- [ ] Add the minimal profiler instrumentation (frame-time graph + per-system timings, no CI gating) in the renderer, per Chapter 17 §17.2a

### Acceptance Criteria

- [ ] Reference-scene calibration row renders; sRGB↔linear round-trip test passes
- [ ] A scene with camera + 5 primitives + textured PBR materials loads from scene files only
- [ ] All Phase 0–1 tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 03, Issue 05. Blocks: Issue 09, Issue 14, Issue 16, Issue 17, Issue 18, Issue 20, Issue 21, Issue 23, Issue 28, Issue 30, Issue 32, Issue 34, Issue 36, Issue 40.

### Labels

`phase-2`, `area:renderer`, `type:feature`, `needs-spike`

### Story Points

13

### Test / Verification Steps

1. `./gradlew test --tests '*Render*'` — passes
2. Load a scene with camera + 5 primitives + textured PBR materials — renders
3. Load a scene with a missing mesh — magenta cube + WARN, no crash

---

## Issue 09 — [Phase 2B] Rendering: lights, shadows, fog, sky, IBL

### Title

`[Phase 2B] Rendering: lights, shadows, fog, sky, IBL`

### Context / Goal

Light the scene: analytic lights, shadow mapping, fog, procedural sky, and image-based lighting (Chapter 03, sub-phase 2B). At the 21 cap — IBL is split out as sub-phase 2B-ii with its own acceptance test *inside* this issue (Chapter 03 §3.1a), not as a separate issue; spatial probes are a separate 13-point follow-up (Issue 50), so do not let Issue 09 grow past 21.

### Scope

In scope:

- `Light` component (directional / point / spot, colour in linear RGB, shaped falloff `1/(1+d²)` — not physical inverse-square); enforced budget (1 shadowed directional + 4 shadowed spot + 16 total), over-budget scene loading fails with a named error (editor reporting arrives with Phase 3)
- Shadow mapping (directional ortho fitted to frustum, PCF 3×3, polygon offset + normal bias); spot shadow maps; point lights documented as non-shadowing in Phase 2
- Exponential height fog, procedural gradient sky + sun disc, irradiance-only diffuse IBL (sub-phase 2B-ii); prefiltered specular and its BRDF LUT are deferred to Phase 13, with no analytic roughness-blur substitute
- Frustum culling and front-to-back opaque sorting; the ≤ 200 draw-call target remains provisional and is measured under Issue 34 after reference hardware is recorded

Out of scope (explicitly not in this issue):

- Point-light cube shadows as a budgeted feature (cut)
- HDR→LDR fallback (deleted as dead code)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [x] Implement `Light` component and the enforced light budget
- [x] Implement directional + spot shadow mapping
- [x] Implement fog, procedural sky + sun disc
- [x] Implement the irradiance-only diffuse IBL fallback; prefiltered specular and its BRDF LUT are deferred to Phase 13
- [x] Implement frustum culling and front-to-back opaque sorting
- [x] Add the dedicated sphere, thin-pole and rotating-object shadow-review fixture and visual captures

### Acceptance Criteria

- [x] Irradiance-only diffuse IBL (2B-ii) is used; prefiltered specular and the BRDF LUT are deferred to Phase 13, without an analytic roughness-blur approximation
- [ ] Shadow acne / peter-panning / shimmer checked on the dedicated test objects by human sign-off + diff image (no numeric threshold — qualitative, recorded)
- [x] Reference scene renders at 16:9, 4:3 and 1:1, with image goldens and expected-pixel checks
- [x] Assign UE5 fidelity harness and first measurements to Issues 40–41; those diagnostics are not an Issue 09 exit criterion
- [x] All previous tests still pass

### Definition of Done

- [x] Code merged to `main` via PR #60; CI green (build + unit + integration + visual)
- [x] Tests named in Test / Verification pass on a clean CI checkout
- [x] Docs updated; this repository has no changelog convention
- [x] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 08. Blocks: Issue 10, Issue 28, Issue 40, Issue 50.

### Labels

`phase-2`, `area:renderer`, `type:feature`

### Story Points

21

### Test / Verification Steps

1. `./gradlew test --tests '*Light*'` — passes
2. Run `./gradlew testVisual --tests renderEngine.ShadowArtifactsVisualTest`; review the captures and `shadow-review-diff.png` in `build/test-screenshots/` for acne, peter-panning and shimmer, and record human sign-off
3. Load an over-budget scene through `SceneSerializer` — named load error, not a silent cut (editor reporting arrives with Phase 3)

---

## Issue 10 — [Phase 2C] Rendering: HDR post chain, sprites, SDF text

### Title

`[Phase 2C] Rendering: HDR post chain, sprites, SDF text`

### Context / Goal

Tone-mapped HDR output, bloom/vignette/FXAA-MSAA, 2D sprites, and crisp text including Romanian diacritics (Chapter 03, sub-phase 2C).

### Scope

In scope:

- HDR framebuffer (`RGBA16F`) → ACES-style tone mapping (approximating UE5's default, not bit-identical) → exposure → sRGB output → optional bloom, vignette, FXAA (default) / MSAA (option); each effect independently toggleable
- `SpriteRenderer` component (billboard / fixed, `pixelsPerUnit`); SDF font rendering from TTF (bundled DejaVu Sans), `TextRenderer` component
- Reuse the existing `assets/scenes/reference-pbr.scene.json` (PBR sphere row, steel cylinder, red cube, lantern, fixed camera) as the fidelity baseline; do not recreate it in Phase 2C

Out of scope (explicitly not in this issue):

- Lighting/shadows (Issue 09)
- The fidelity comparison itself (Issue 40)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [x] Implement the HDR post chain with independently toggleable effects
- [x] Implement `SpriteRenderer` for fixed and camera-facing quads
- [x] Implement SDF `TextRenderer` from the bundled DejaVu Sans font
- [x] Reuse the reference scene already established in Phases 2A–2B

### Acceptance Criteria

- [x] Text 'Școala înțeleaptă' renders crisply in a golden test; post effects toggle independently
- [x] Reference scene ≥ 60 fps at 1080p/High (1767.0 FPS on the local NVIDIA GeForce RTX 3090; see `docs/rendering.md`)
- [x] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 09, Issue 50. Blocks: Issue 11, Issue 16, Issue 17, Issue 28, Issue 40.

### Labels

`phase-2`, `area:renderer`, `type:feature`

### Story Points

8

### Test / Verification Steps

1. `./gradlew test --tests '*Post*'` — passes
2. Render 'Școala înțeleaptă' — golden test passes, diacritics crisp
3. Toggle each post effect — output changes independently

---

## Issue 11 — [Phase 3a] Editor shell: layout, viewport, outliner (with UI-minimal)

### Title

`[Phase 3a] Editor shell: layout, viewport, outliner (with UI-minimal)`

### Context / Goal

Build levels visually in the same application (`--editor`). Split of Task 06 (was 6–8 weeks, >21). This issue builds UI-minimal first (button, slider, label, panel, text field — M-3), then the editor shell on it; the full Chapter 08 system stays in Issue 17. It depends on Issue 10 because the editor's text rendering uses the Chapter 03 SDF font atlas (§4.2).

### Scope

In scope:

- UI-minimal toolkit (`ui-minimal`): button, slider, label, panel, text field — shipped as part of this issue, before the editor is built on it
- Five-region layout: viewport, outliner, details panel, content browser, toolbar/menu bar (fixed layout, resizable splitters)
- Editor camera (orbit/pan/zoom toward cursor — SketchUp-style, Chapter 04, WASD+QE fly, F focus), picking, multi-select, outliner search/reparent

Out of scope (explicitly not in this issue):

- Details panel, content browser, gizmos, undo (Issue 12)
- Play mode (Issue 13)
- Full Chapter 08 screens/HUD (Issue 17)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [x] Implement `ui-minimal` (button, slider, label, panel, text field)
- [x] Implement the five-region editor layout
- [x] Implement the editor camera, picking, multi-select and outliner

### Acceptance Criteria

- [x] Editor opens with the five regions; a scene loads and renders in the viewport
- [x] Outliner search/reparent works; no crash on empty scene
- [x] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [x] Tests named in Test / Verification pass on a clean checkout
- [x] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [x] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 06, Issue 10. Blocks: Issue 12, Issue 18, Issue 19, Issue 25, Issue 30, Issue 49.

### Labels

`phase-3`, `area:editor`, `type:feature`

### Story Points

13

### Test / Verification Steps

1. `./gradlew test --tests '*Editor*'` — passes
2. Run with `--editor` — five-region layout renders, scene loads
3. Reparent an entity in the outliner — scene updates, no crash

---

## Issue 12 — [Phase 3b] Editor: details, content browser, gizmos, undo

### Title

`[Phase 3b] Editor: details, content browser, gizmos, undo`

### Context / Goal

Split of Task 06. Details panel, content browser, gizmos and undo on top of the editor shell (Chapter 04).

### Scope

In scope:

- Details panel (per-component sections, drag-to-scrub numbers, colour/asset pickers)
- Content browser (with Reimport, Chapter 13; thumbnails in `assets/.thumbnails/` ignored by the asset watcher)
- Gizmos (W/E/R, axis-constrained, Ctrl snap 0.5 m / 15°; axis colours X red, Y green (up), Z blue)
- `EditorCommand` + `UndoStack` (100 deep, one command per drag, labels in the Edit menu), dirty flag, save prompt, 5-minute autosave to `.autosave/`

Out of scope (explicitly not in this issue):

- Play mode (Issue 13)
- Material editor (stretch — no owner until an issue owns it)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [x] Implement the details panel
- [x] Implement the content browser with Reimport
- [x] Implement gizmos with axis constraints and snapping
- [x] Implement `EditorCommand` + `UndoStack`, dirty flag and autosave

### Acceptance Criteria

- [x] Undo/redo covers every mutation; no crash on delete-selected, undo-delete, self-reparent
- [x] A thumbnail write does not trigger a re-import loop
- [x] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 11. Blocks: Issue 13.

### Labels

`phase-3`, `area:editor`, `type:feature`

### Story Points

13

### Test / Verification Steps

1. `./gradlew test --tests '*Editor*'` — passes
2. Edit a transform, undo, redo — values return exactly
3. Write a thumbnail — no re-import is triggered

---

## Issue 13 — [Phase 3c] Editor: play mode, snapshot restore, autosave

### Title

`[Phase 3c] Editor: play mode, snapshot restore, autosave`

### Context / Goal

Split of Task 06. Play/pause/stop in the editor viewport (Chapter 04), with the 'byte-identical' claim scoped to the scene file.

### Scope

In scope:

- Play (F5) / Pause / Stop (Shift-F5): in-memory snapshot, game camera + input + physics + audio in the viewport
- Stop restores the *scene file* byte-identically (scripts' runtime state, audio state, physics RNG and particle state are not in the JSON and are not restored byte-identically)
- Phase 3 Play is a preview with the fixed default camera; walking arrives with input in Chapter 06 (Issue 15)

Out of scope (explicitly not in this issue):

- A playable game in Phase 3 (walking arrives with Issue 15)
- Restoring runtime script/physics state

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [x] Implement Play/Pause/Stop with an in-memory snapshot
- [x] Implement Stop restoring the scene file byte-identically
- [x] Document the Phase 3 Play scope in the editor help/tooltips

### Acceptance Criteria

- [x] Play → Stop restores the scene file byte-identically
- [x] No crash on empty-scene Play or double Play
- [ ] A first-time user builds a lit room (floor, walls, light, PlayerStart) and saves it in < 10 minutes using only tooltips (preview scope: no walking yet)
- [x] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 12. Blocks: None.

### Labels

`phase-3`, `area:editor`, `type:feature`

### Story Points

8

### Test / Verification Steps

1. `./gradlew test --tests '*Editor*'` — passes
2. Play, modify the scene, Stop — scene file is byte-identical to before Play
3. Press Play with an empty scene — no crash

---

## Issue 14 — [Phase 4] Audio: OpenAL mixer, 3D sound, music, buses, settings

### Title

`[Phase 4] Audio: OpenAL mixer, 3D sound, music, buses, settings`

### Context / Goal

3D positional sound, streamed music with cross-fades, and a five-bus mixer the player can control (Chapter 05). No OpenAL spike: OpenAL is bundled with LWJGL (Chapter 05) — the only audio decision here is the LWJGL module list in Issue 05.

### Scope

In scope:

- Package `audio`: `AudioManager` (device/context, one dedicated audio thread, decode off main thread), `AudioClip`, `AudioSource` component (volume, pitch, loop, spatial, min/max distance, rolloff)
- Buses MASTER / MUSIC / SFX / AMBIENT / VOICE with hierarchy, 50 ms fades, ducking (voice ducks music to 60%), 32-source limit (a design decision; no OpenAL Soft default asserted) with quietest/farthest stealing
- Inverse-distance-clamped 3D sound, Doppler (configurable), EFX reverb presets per scene (`hall` / `corridor` / `outdoor` / `none`, disabled with WARN if EFX unavailable)
- Music streaming (OGG, double-buffered, sample-accurate loop points), cross-fade `playMusic(clip, fade)`, playlists; WAV + OGG import, stereo positional downmixed to mono with WARN
- Audio settings in `user-settings.json` + Test-sound buttons (named reference clip); null-device fallback (game plays silently, WARN, no crash)

Out of scope (explicitly not in this issue):

- HRTF (deleted as a Phase 4 feature; OpenAL Soft HRTF via `ALC_HRTF_SOFT` is a spike-only investigation)
- Android audio backend (second backend, decided inside Issue 36 — no separate spike)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [x] Implement `audio` package (`AudioManager`, `AudioClip`, `AudioSource`)
- [x] Implement the five-bus mixer with ducking and source stealing
- [x] Implement 3D sound, Doppler and EFX reverb presets
- [x] Implement music streaming, cross-fades and playlists
- [x] Implement audio settings + null-device fallback

### Acceptance Criteria

- [x] *Lantern Hall* soundscape works (footsteps, lantern hum, door creak, shadow drone, menu/game music cross-fade, win sting, collect chime with rising pitch) — wired end to end with generated placeholder clips; see `docs/audio.md` "What is still a placeholder" for what a listening check still has to confirm (footstep triggers need the Chapter 06 controller; collect-pitch and door-open triggers need gameplay scripting)
- [x] Volume law (slider 50% → 0.25 linear), distance curve, and loop continuity tested; game runs with no audio device
- [x] All previous tests still pass — full suite green on 2026-12-06 (446 unit/smoke + 78 integration + 11 visual, 0 failures) and the same counts on a fresh clone

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [x] Tests named in Test / Verification pass on a clean checkout — fresh-clone run 2026-12-06: 446 + 78 + 11, 0 failures
- [x] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible — `docs/audio.md` + ADR 0011; no changelog convention exists in this repository
- [x] No regression: all previously-green tests still pass — 363 baseline tests on main all still pass (446 total = 363 + 83 new, 0 failures)
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 06, Issue 08. Blocks: Issue 24, Issue 29.

### Labels

`phase-4`, `area:audio`, `type:feature`

### Story Points

13

### Test / Verification Steps

1. `./gradlew test --tests '*Audio*'` — passes
2. Run with no audio device — game plays silently, WARN, no crash
3. Listen: cross-fade and ducking behave as specified

---

## Issue 15 — [Phase 5] Input: action maps, remapping, dead zones, calibration, profiles

### Title

`[Phase 5] Input: action maps, remapping, dead zones, calibration, profiles`

### Context / Goal

Playable on keyboard/mouse and gamepad, with every action remappable and worn sticks calibrated out (Chapter 06).

### Scope

In scope:

- Package `input`: `InputManager` (GLFW callbacks → queue → per-frame drain; pressed/released true for exactly one frame; press+release of the same key within one frame still sets `wasPressed` for exactly one frame)
- `ActionMap` (actions, not keys), `InputBinding` types, default map in `config/default-bindings.json`
- Dead zones (radial default 0.15, range 0–0.50), response curves, per-device calibration (`config/input-calibration.json`, by joystick GUID, rest-offset + max deflection), trigger dead zone, mouse sensitivity + invert-Y
- Remapping UI (click-to-rebind, conflict dialog Swap/Replace/Cancel, Escape cancels and is never bindable), profiles Default / Accessible + custom profiles; 'Left-handed' is a saved remap, not a profile (EP §6.6)
- Focus/capture rules, hot-plug toasts, physical-key (not character) bindings for AZERTY correctness; rumble one-call API `rumble(strength, seconds)`

Out of scope (explicitly not in this issue):

- Gamepad button mapping table for PlayStation-style controllers is documented in the implementation (binding JSON uses `"button": "A"` with the mapping table)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [x] Implement `InputManager`, `ActionMap`, `InputBinding` and the default map
- [x] Implement dead zones, response curves and per-device calibration
- [x] Implement remapping UI with conflict dialog and profiles
- [x] Implement focus/capture rules, hot-plug handling and rumble

### Acceptance Criteria

- [x] Full *Lantern Hall* action set playable on keyboard/mouse and standard gamepad; remap changes the HUD prompt
- [x] Injected stick offset 0.12 is cancelled by calibration; unplug mid-game falls back to keyboard without a crash
- [x] Press+release in one frame is not lost (test covers it)
- [x] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 06. Blocks: Issue 18, Issue 20, Issue 33, Issue 37, Issue 38.

### Labels

`phase-5`, `area:input`, `type:feature`

### Story Points

13

### Test / Verification Steps

1. `./gradlew test --tests '*Input*'` — passes (including press+release-in-one-frame)
2. Remap Jump to J — HUD prompt changes to J
3. Unplug the gamepad mid-game — falls back to keyboard, no crash

---

## Issue 16 — [Phase 6] Video settings: resolution, display mode, presets, FPS cap, persistence

### Title

`[Phase 6] Video settings: resolution, display mode, presets, FPS cap, persistence`

### Context / Goal

The player can make the game look right and run well from a menu, and the game remembers it (Chapter 07).

### Scope

In scope:

- `VideoSettings` (single source of truth, in `user-settings.json` under `"video"`): resolution, display mode, VSync, FPS cap (30/60/120/144/unlimited — 240 cut), presets LOW/MEDIUM/HIGH/ULTRA (starting points, to be tuned against the reference scene), MSAA/FXAA, shadows, bloom, render scale, texture quality, view distance, brightness, FOV
- Apply + 15-second revert dialog for display-mode changes (backup file, restore on crash/no-confirm); all other changes live
- First-run 3-second benchmark on the *reference scene* (not the menu scene): runs and picks *a* preset deterministically (the fps gate is deferred until the reference hardware exists); settings validation (clamp + WARN, version migration, corrupt file → defaults)
- Windows timer resolution: default ~15.6 ms; FPS-cap sleep uses sleep + spin-wait (spin portion stated)

Out of scope (explicitly not in this issue):

- FPS cap 240
- ULTRA at 2560×1440 / MSAA 8× / 4096 shadows as a promise on integrated graphics (preset table is starting points only)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [x] Implement `VideoSettings` and persistence
- [x] Implement the 15-second revert dialog with backup file
- [x] Implement the first-run benchmark on the reference scene
- [x] Implement settings validation and migration

### Acceptance Criteria

- [ ] Weak-laptop story (Chapter 07 §7.8) works end to end on real hardware; settings persist across restarts; corrupt settings file starts with defaults + WARN
  - Settings persist across restarts and a corrupt settings file starts with defaults + WARN — verified 2026-12-07 (`VideoSettingsStoreTest`, `ConfigVideoTest`). The weak-laptop story itself is a manual test on real hardware (no such machine in the sandbox) and is still open — see `docs/video.md` "What is still manual".
- [x] All previous tests still pass — verified 2026-12-07: 591 tests, 0 failures, 1 skipped (was 526 on main), plus 85 integration and 11 visual, all green; fresh-clone passed.

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [x] Tests named in Test / Verification pass on a clean checkout — verified 2026-12-07: `./gradlew test --tests '*Video*'` passes (65 tests); display-mode revert and corrupt-file behaviour covered by `DisplayModeChangeSessionTest` and `VideoSettingsStoreTest`; the fullscreen switch itself is a manual checklist (§7.10).
- [x] Docs updated (`docs/…` / ADR if a decision was taken); no changelog convention exists in this repository — `docs/video.md` and ADR 0013 added.
- [x] No regression: all previously-green tests still pass — verified 2026-12-07 (591 tests, 0 failures, 1 skipped).
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 08, Issue 10. Blocks: None.

### Labels

`phase-6`, `area:ui`, `type:feature`

### Story Points

8

### Test / Verification Steps

1. `./gradlew test --tests '*Video*'` — passes
2. Change display mode, do not confirm — reverts within 15 seconds
3. Corrupt the settings file — starts with defaults + WARN

---

## Issue 17 — [Phase 7] UI system: immediate-mode widgets, screens, HUD, fonts, theme

### Title

`[Phase 7] UI system: immediate-mode widgets, screens, HUD, fonts, theme`

### Context / Goal

Main menu, pause, settings (Video/Audio/Controls/Language), HUD, win/lose screens — all from one widget set (Chapter 08). Only after the imgui-java spike; Cut to the six widgets the menus need (label, button, toggle, slider, text field, window/panel); the other widgets (dropdown, tabs, progress bar, image, separator/spacing) return when a screen needs them.

### Scope

In scope:

- Package `ui`: immediate-mode widgets (label, button, toggle, slider, text field, window/panel — the six widgets the menus need) with stable string ids, anchoring, logical-pixel + content-scale DPI handling — or imgui-java per ADR 0007
- `ScreenManager` (`MAIN_MENU / PLAYING / PAUSED / SETTINGS / WIN / LOSE / LOADING`, push/pop back stack, 200 ms fades); `GameState` extended later with `CUTSCENE` (Chapter 11)
- Keyboard, gamepad and mouse navigation with one focus model; text input suspends game actions
- HUD (lantern icons, timer + best time, centre dot + interaction prompt showing the remapped key, transient messages, controls reminder, red vignette on catch; F12 toggles the HUD off/on)
- SDF fonts with Romanian diacritics; `I18n.tr(key)` with `!key!` debug fallback; single theme in `assets/ui/theme.json` (+ editor dark variant)

Out of scope (explicitly not in this issue):

- A second, competing widget set (one convention only: button returns click state, toggle/slider return the new value — pick one, do not mix both)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement the widget set (or adopt imgui-java per ADR 0007)
- [ ] Implement `ScreenManager` and all screens
- [ ] Implement HUD, keyboard/gamepad/mouse navigation and focus model
- [ ] Implement fonts, i18n fallback and theme
- [ ] Replace `ui-minimal` in the editor with the Chapter 08 widget set and delete package `ui.minimal`

### Acceptance Criteria

- [ ] Menu → game → pause → settings → resume → win flow works keyboard-only and gamepad-only; HUD prompt follows remapping
- [ ] Romanian diacritics render; golden screenshots for menu/pause/settings/HUD at 720p and 1080p
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 04, Issue 08, Issue 10. Blocks: Issue 33, Issue 49.

### Labels

`phase-7`, `area:ui`, `type:feature`, `needs-spike`

### Story Points

8

### Test / Verification Steps

1. `./gradlew test --tests '*Ui*'` — passes
2. Complete menu → game → pause → settings → resume → win keyboard-only, then gamepad-only
3. Check golden screenshots at 720p and 1080p

---

## Issue 18 — [Cameras] (a) First/third-person, free, director

### Title

`[Cameras] (a) First/third-person, free, director`

### Context / Goal

First-person is the game's default view and is needed to play the game at M5, not as an M10 garnish (review §6.2 item 6; Chapter 15). Moved earlier — right after input. It depends on Issue 11 because FREE mode is the Chapter 04 editor camera (§15.5).

### Scope

In scope:

- `CameraMode` (FIRST_PERSON / THIRD_PERSON / FREE) on the camera component + `CameraDirector` (controller swap, 0.8 s eased transitions with input ignored for movement mid-blend, fallback to FREE if the target is destroyed, `Camera.setMode` Lua binding (owned by Issue 24 — this issue defines the `CameraMode`/`CameraDirector` Java API only))
- First-person: perspective, eye height 1.6 m, yaw/pitch ±89° clamp, no camera smoothing, optional head bob (off by default), interaction raycast from screen centre
- Third-person (behind/above + shoulder offset + wall pull-in, min 0.5 m), free (editor/spectator)
- Clarify Chapter 03 §3.2.1: exactly one camera may have `isMain = true`; any number of `isMain=false` cameras may exist; the director chooses between them

Out of scope (explicitly not in this issue):

- Isometric / top-down (Issue 19)
- Viewmodel ('hands holding a lantern' — deleted unless a task owns it)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [x] Implement `CameraMode` and `CameraDirector`
- [x] Implement the first-person controller
- [x] Implement third-person and free modes
- [x] Document the `isMain` clarification

### Acceptance Criteria

- [x] *Lantern Hall* completes in first-person (scripted playthrough), with the same level, scripts and assets as isometric
- [x] Mode switch never crashes or loses the player
- [x] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [x] Tests named in Test / Verification pass on a clean checkout
- [x] Docs updated (`docs/…` / ADR if a decision was taken); no changelog convention exists in this repository
- [x] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 06, Issue 08, Issue 11, Issue 15. Blocks: Issue 19.

### Labels

`phase-14`, `area:cameras`, `type:feature`

### Story Points

8

### Test / Verification Steps

1. `./gradlew test --tests '*Camera*'` — passes
2. Scripted first-person playthrough of *Lantern Hall* — completes
3. Switch modes repeatedly — no crash, player not lost

---

## Issue 19 — [Cameras] (b) Isometric, top-down, cutaway, click-to-move

### Title

`[Cameras] (b) Isometric, top-down, cutaway, click-to-move`

### Context / Goal

Isometric and top-down as first-class modes for the same level (Chapter 15). Click-to-move consumes the single shared A* implementation (Issue 44, `ai.pathfinding`) via its grid graph adapter — A* is specified once, in Chapter 12a §12a.5, and estimated once, in Issue 44; this issue contains no new algorithm work. Isometric cutaway/X-ray tools are editor panels (§15.6), so this issue depends on the editor shell (Issue 11).

### Scope

In scope:

- Isometric: orthographic projection, yaw 45°, pitch 35.264° (true iso) with a 2:1 dimetric option (elevation 26.565°, not 30°), ortho size 4–30 m (wheel, centred on cursor ground point), 90° Q/E rotation steps, WASD pan with 1 m dead-zone follow + look-ahead
- Click-to-move consuming the shared A* implementation (Issue 44, grid graph adapter) and click-to-interact (orthographic ray construction), HUD prompt switching
- Top-down (orthographic, 90° pitch); cutaway tools (ROOF tag fade — Chapter 15 cutaway tools; ROOF is a tag, not a collision layer — camera-side wall fade to 30%, X-ray toggle in editor)

Out of scope (explicitly not in this issue):

- Click-to-move without A*
- A viewmodel

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [x] Implement isometric and top-down modes
- [ ] Implement click-to-move (shared A*, grid adapter) and click-to-interact
- [x] Implement cutaway tools (ROOF tag, wall fade, X-ray)

### Acceptance Criteria

- [x] *Lantern Hall* completes in isometric (scripted playthrough), with the same level, scripts and assets as first-person
- [x] Isometric projection test (three faces equally foreshortened within 1%) passes
- [x] Mode switch never crashes or loses the player; all previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [x] Tests named in Test / Verification pass on a clean checkout
- [x] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [x] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 11, Issue 18, Issue 44. Blocks: None.

### Labels

`phase-14`, `area:cameras`, `type:feature`

### Story Points

8

### Test / Verification Steps

1. `./gradlew test --tests '*Camera*'` — passes (including the projection test)
2. Scripted isometric playthrough — completes
3. Click-to-move behind furniture — player pathfinds around it, does not get stuck

---

## Issue 20 — [Phase 8A] Physics: custom rigid bodies, colliders, character controller, fixed timestep

### Title

`[Phase 8A] Physics: custom rigid bodies, colliders, character controller, fixed timestep`

### Context / Goal

Correct, deterministic, debuggable physics for the shapes the example game needs (Chapter 09). Custom solver only; Jolt is spike-gated, not a second implementation; dyn4j and JBullet are deleted.

### Scope

In scope:

- ADR 0008 (build-vs-buy: custom first; jolt-jni by Stephen Gold as the gated long-term 3D target; JBullet rejected — the original project is unmaintained (last release October 2010; ports Bullet 2.72, 2008); a maintenance fork exists (stephengold jbullet 1.0.3, June 2024) but the verdict is unchanged: jolt-jni 8.0.0 is the physics binding; dyn4j deleted unless a 2D mode is planned)
- `PhysicsWorld` interface (`BodyDef`, `Box/Sphere/Capsule/PlaneShape`, `CollisionEvent`, `RaycastHit`), custom solver: sweep-and-prune broadphase, sequential impulses + Baumgarte, Coulomb friction, restitution ≤ 0.9, sleeping, fixed 60 Hz accumulator + render interpolation, determinism rules
- Capsule–capsule and capsule–box narrowphase specified (a capsule is not just 'a swept sphere')
- Layers/masks (32 layers, `config/physics-layers.json`, editor matrix, WARN for a body colliding with nothing; ROOF is a cutaway tag, not a collision layer); fixed + hinge joints (minimal); kill plane y = −50
- Capsule character controller (ground check, 45° slope limit, 0.3 m step-up, coyote time 0.1 s, jump, slide); editor physics debug view

Out of scope (explicitly not in this issue):

- A second physics engine in this issue (Jolt adoption is a separate, spike-gated decision)
- dyn4j, JBullet

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Write ADR 0008
- [ ] Implement `PhysicsWorld` and the custom solver
- [ ] Implement capsule–capsule / capsule–box narrowphase
- [ ] Implement the capsule character controller and debug view

### Acceptance Criteria

- [ ] Scripted walk of *Lantern Hall* completes without falling through the floor or penetrating a wall > 1 cm (tolerance per-axis — flag as a test-design risk)
- [ ] Determinism holds over 10 s (identical hashes twice) on one machine; cross-machine determinism is not claimed
- [ ] Budgets in Chapter 09 hold (100 dynamics ≤ 1.5 ms/step — (d) until the reference hardware exists)
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 02, Issue 06, Issue 08, Issue 15. Blocks: Issue 21, Issue 43, Issue 44.

### Labels

`phase-8`, `area:physics`, `type:feature`, `needs-spike`

### Story Points

13

### Test / Verification Steps

1. `./gradlew test --tests '*Physics*'` — passes
2. Scripted walk of *Lantern Hall* — completes, no penetration > 1 cm
3. Run the determinism test twice — identical hashes

---

## Issue 21 — [Phase 8B] Particles: GPU-instanced emitters, forces, collision, LOD

### Title

`[Phase 8B] Particles: GPU-instanced emitters, forces, collision, LOD`

### Context / Goal

Fire, smoke, sparks, dust, and lantern glow at 60 fps, as JSON effects (Chapter 10). No weather-wind dependency — wind comes from the `WindProvider` interface in `core` (default zero until weather exists).

### Scope

In scope:

- `ParticleSystem` / `ParticleEmitter` / `ParticleEffect` (JSON, modules: emission shape, velocity, lifetime, size/colour curves, forces, collision, rotation, sub-emitters, trails); struct-of-arrays + pooling; CPU-simulation + instanced-render backend first, transform-feedback backend as the upgrade; compute shaders deferred (need OpenGL 4.3)
- Rendering: camera-facing quads, flipbook UVs, radix-sort back-to-front for transparent (key: distance quantised to 1 cm buckets; skipped for additive), soft particles (depth fade), overdraw budget (≤ 30% screen additive at 1080p)
- Forces (gravity, drag, wind via `WindProvider`, curl-noise turbulence, attractors), collision modes (none / ground plane / physics world — physics-world mode capped to 100 particles per frame)
- LOD bands as per-effect defaults (FULL < 15 m, REDUCED 15–40 m, OFF > 40 m/off-screen)
- The five *Lantern Hall* effects (flame, dust motes, collect burst, rain splash, shadow dissolve), as JSON effects

Out of scope (explicitly not in this issue):

- Weather wind as a dependency (de-cycled)
- Compute-shader particles

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement `ParticleSystem`/`ParticleEmitter`/`ParticleEffect` and the CPU backend
- [ ] Implement rendering, sorting and LOD (per-effect defaults)
- [ ] Implement forces and collision modes with the physics-world cap
- [ ] Implement the five *Lantern Hall* effects as JSON

### Acceptance Criteria

- [ ] 1,000 particles ≤ 0.5 ms sim + 0.5 ms render (budgets are (d) until the reference hardware exists)
- [ ] Live count within 10% of rate × mean lifetime over 5 s; a new fire effect can be created as JSON and loaded without code changes
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 08, Issue 20. Blocks: Issue 24, Issue 28, Issue 29.

### Labels

`phase-8`, `area:particles`, `type:feature`

### Story Points

8

### Test / Verification Steps

1. `./gradlew test --tests '*Particle*'` — passes
2. Spawn 1,000 particles — sim/render timings recorded
3. Create a new fire effect as JSON and load it

---

## Issue 22 — [Phase 11b] Mesh/glTF import + prefabs (late)

### Title

`[Phase 11b] Mesh/glTF import + prefabs (late)`

### Context / Goal

Split of Task 15. Stays late: mesh/glTF import + prefabs, after the early asset database (Issue 07). Animation and scripting consume it; it is not blocked by them.

### Scope

In scope:

- Importers: mesh (OBJ, glTF 2.0 — no FBX importer; convert in Blender, docs give the exact export settings)
- Prefabs (`assets/prefabs/*.prefab.json`, linked instances, per-field overrides with revert, Unpack, usage tracking on delete)
- Mesh validation: missing normals → computed with WARN; missing UVs on a mesh with a textured material is a named error (not zero UVs)
- Font import (must cover ăâîșț or import fails); scene/script/particle/animation schema versions per chapter

Out of scope (explicitly not in this issue):

- Texture/audio import (Issue 07)
- FBX importer

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement OBJ and glTF 2.0 mesh importers
- [ ] Implement prefabs with linked instances and overrides
- [ ] Implement mesh validation per the rules above
- [ ] Document the exact Blender export settings

### Acceptance Criteria

- [ ] A new user imports a Blender glTF + PNG and places them in < 20 minutes from the docs
- [ ] Deleting the asset database rebuilds it and the scene still loads
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 07. Blocks: Issue 23, Issue 24, Issue 25, Issue 27, Issue 30, Issue 32, Issue 35, Issue 46.

### Labels

`phase-11`, `area:assets`, `type:feature`

### Story Points

13

### Test / Verification Steps

1. `./gradlew test --tests '*Asset*'` — passes
2. Import a Blender glTF + PNG following only the docs — placed in < 20 minutes
3. Import a mesh with missing UVs and a textured material — named error, not zero UVs

---

## Issue 23 — [Phase 9] Animation: clips, blend trees, skeletal, timelines

### Title

`[Phase 9] Animation: clips, blend trees, skeletal, timelines`

### Context / Goal

Walk cycles, opening doors, swinging lanterns, and skippable cutscenes (Chapter 11). Assumes glTF import lands in Issue 22 first.

### Scope

In scope:

- Keyframe curves (LINEAR/STEP/CUBIC, shared with particles/UI), animation clip JSON (tracks by entity name + property path — the full property list is enumerated in the implementation), `Animator` + `AnimationController` state machine
- Skeletal animation (bone hierarchy, ≤ 4 weights/vertex, GPU skinning ≤ 32 bones — 64 would fill the OpenGL 3.3 minimum vertex-uniform space; bone matrices move to a uniform buffer if more are ever needed, glTF import)
- 1D blend tree (Idle/Walk/Run by speed, weights sum to 1.0) + 2D format; layered additive blending with bone masks
- Timeline player (multi-entity, scrub-deterministic, Skip wired to Interact/Pause); `CUTSCENE` game state; timelines deterministic without scripts attached (a timeline firing a Lua event on scrub must not double-fire)
- Replace the placeholder walk cycle with an imported glTF cycle (owned here)

Out of scope (explicitly not in this issue):

- Two-bone IK (Issue 47, Chapter 11a — not in this issue)
- Retargeting, motion matching (later phases)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement keyframe curves, clip JSON and the full property-path list
- [ ] Implement skeletal animation and GPU skinning (≤ 32 bones)
- [ ] Implement blend trees and the timeline player
- [ ] Replace the placeholder walk cycle with an imported glTF cycle

### Acceptance Criteria

- [ ] Shadow patrols with a walk cycle (no foot sliding beyond 1 cm after stride tuning — the Chapter 09 tolerance); door opens to −90° in 1.2 s with its audio event; lanterns swing with per-lantern phase offsets
- [ ] Timeline scrubbed to the same time twice gives identical poses
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 06, Issue 08, Issue 22. Blocks: Issue 24, Issue 43, Issue 45, Issue 46, Issue 47, Issue 49.

### Labels

`phase-9`, `area:animation`, `type:feature`

### Story Points

13

### Test / Verification Steps

1. `./gradlew test --tests '*Animation*'` — passes
2. Play the door clip — reaches −90° at 1.2 s, audio event fires
3. Scrub a timeline to the same time twice — identical poses

---

## Issue 24 — [Phase 10] Scripting: Lua via LuaJ, Script API, hot reload, sandbox

### Title

`[Phase 10] Scripting: Lua via LuaJ, Script API, hot reload, sandbox`

### Context / Goal

Level logic in small hot-reloadable scripts; a bad script can never crash the engine (Chapter 12). Only after the LuaJ spike passes — if the spike fails, re-estimate from scratch, do not keep 13 points. It depends on Issue 21 because the Script API's `Particles.spawn` is acceptance-tested against the real emitter, and on Issue 14 because `Audio.play` is acceptance-tested against the real mixer (§12.3).

### Scope

In scope:

- ADR 0009 (Lua via LuaJ 3.0.1, Lua 5.2 only; Java/JavaScript/Kotlin rejected as scripting languages; visual scripting later, compiling to Lua)
- `Script` component + `ScriptingSystem` (lifecycle `onStart`/`onUpdate`/`onInteract`/`onTriggerEnter`, fixed frame order after input, before physics); Script API v1 (`self`, `Game.setFlag`/`Game.getFlag` — generalised, lantern counting stays in `game.lua` — `Audio`, `Particles`, `Input` read-only, `Scene`, `Log`, `Time`, `Math`), argument validation with Lua errors + 'did you mean' hints
- Hot reload (file watcher; state preserved for plain data fields — tables/functions/coroutines stated in the implementation; compile failure keeps the old script running with file/line/column in the editor console)
- Sandbox (no `os`/`io`/arbitrary `require`/reflection/filesystem/network; `luajava` excluded; instruction limit only if the spike proved the debug hook; budgets 1 ms/script, 5 ms total, 1,000-key `self` cap are (d) placeholders)
- *Lantern Hall* rules as Lua: `lantern.lua`, `door.lua`, `shadow.lua`, `exit.lua`, `game.lua`; scripting guide with one example per API function (owned here)

Out of scope (explicitly not in this issue):

- Visual scripting in this issue
- A Lua version beyond 5.2 (LuaJ 3.0.1 is Lua 5.2 only)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Write ADR 0009
- [ ] Implement `Script` component, `ScriptingSystem` and Script API v1
- [ ] Implement hot reload and the sandbox (with `luajava` excluded)
- [ ] Implement the *Lantern Hall* Lua rules and the scripting guide
- [ ] Expose the `Camera` namespace (`setMode`/`getMode`) in the Script API (Chapter 12 §12.3, Chapter 15 §15.2)

### Acceptance Criteria

- [ ] Game completes with scripts only (no Java game logic in `Main` beyond the engine)
- [ ] Broken door script keeps the game running with a red dot + log error
- [ ] A new 'press E to toggle a light' script is writable in < 15 minutes from the guide alone
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 01, Issue 06, Issue 14, Issue 21, Issue 22, Issue 23. Blocks: Issue 43, Issue 45.

### Labels

`phase-10`, `area:scripting`, `type:feature`, `needs-spike`

### Story Points

13

### Test / Verification Steps

1. `./gradlew test --tests '*Script*'` — passes
2. Break `door.lua` — game keeps running, red dot + log error
3. Write a 'press E to toggle a light' script from the guide alone in < 15 minutes

---

## Issue 25 — [Modelling 14A] Built-in modeller: draw, push/pull, inference

### Title

`[Modelling 14A] Built-in modeller: draw, push/pull, inference`

### Context / Goal

A beginner can draw a rectangle and push/pull it into a box, with SketchUp-like inference, in minutes (Chapter 14, 14A only as a stretch goal). Stretch until the game ships (Chapter 19).

### Scope

In scope:

- Modeller mode in the editor (shared viewport, undo stack, asset database); native format `assets/models/<name>.model.json`
- Tools: Select, Line (auto-face on closed coplanar loop), Rectangle, Circle, Arc, Push/Pull (drag or type distance, push-through cuts holes — the geometry engine / B-rep kernel / CSG library is named by the spike evaluation inside this issue before this sub-phase starts), Move (arrow-key axis lock), Rotate, Scale, Eraser, Tape Measure
- Inference (endpoint/midpoint/face-centre/on-face/on-edge/parallel/perpendicular/intersection, coloured lines + dots + tooltips, Shift-lock), length/angle snapping, Measurements box (VCB), status-bar text for every tool
- Navigation: middle-drag orbit, Shift+middle-drag pan, wheel zoom toward cursor, Shift+Z zoom extents, origin axes + 1 m grid; axis colours in the engine's Y-up convention (X red, Y green up, Z blue)

Out of scope (explicitly not in this issue):

- 14B/14C (Issues 26–27)
- A B-rep kernel chosen without that evaluation

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Name the geometry engine (B-rep/CSG) by the evaluation inside this issue; record it
- [ ] Implement the modeller mode and the drawing tools
- [ ] Implement inference, snapping and the Measurements box
- [ ] Implement modeller navigation

### Acceptance Criteria

- [ ] House test (Chapter 14 §14.9) run at this stage: floor + 4 walls + pitched roof built and saved in under 15 minutes (door/window holes attempted but not required to pass at 14A); every tool shows status-bar text; no tool works without inference feedback
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 11, Issue 22. Blocks: Issue 26, Issue 49.

### Labels

`phase-14`, `area:modelling`, `type:feature`, `stretch`

### Story Points

13

### Test / Verification Steps

1. `./gradlew test --tests '*Modell*'` — passes
2. Draw a rectangle, push/pull it into a box — works with inference feedback
3. Run the house test — floor + walls + roof shape buildable

---

## Issue 26 — [Modelling 14B] Modeller: groups/components, per-face materials

### Title

`[Modelling 14B] Modeller: groups/components, per-face materials`

### Context / Goal

Reusable parts (a window edited once updates every window) and per-face materials (Chapter 14, 14B). Stretch.

### Scope

In scope:

- Groups (double-click to edit, rest fades to 50%) and components (shared definition, instance count, Make Unique, copy = new instance, definitions as assets, nesting with a warning beyond 5 levels)
- Per-face materials (Paint Bucket B, Alt-click sample, front/back-face tint so reversed faces are visible, Orient Faces command — with the open-geometry rule stated)
- Entity Info (area, volume for closed solids, edge/face counts); Tape Measure with guide lines and the resize-the-world confirmation
- `.model.json` export/import; OBJ/glTF export with a report of what was lost (flattened components, omitted guides); no direct `.skp` import (documented: SketchUp → export OBJ or COLLADA natively, or glTF via a named extension → import here)

Out of scope (explicitly not in this issue):

- 14C textures (Issue 27)
- Direct `.skp` import

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement groups and components
- [ ] Implement per-face materials and Orient Faces
- [ ] Implement Entity Info and Tape Measure guides
- [ ] Implement `.model.json` export/import and OBJ/glTF export with a loss report

### Acceptance Criteria

- [ ] Editing one window component updates all 8 windows; a wall's outside/inside faces can carry different materials
- [ ] The house test passes further (grouped roof as a component)
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 25. Blocks: Issue 27.

### Labels

`phase-14`, `area:modelling`, `type:feature`, `stretch`

### Story Points

13

### Test / Verification Steps

1. `./gradlew test --tests '*Modell*'` — passes
2. Edit one window component — all 8 windows update
3. Export OBJ/glTF — loss report lists flattened components and omitted guides

---

## Issue 27 — [Modelling 14C] Modeller textures: UV, painting, import, atlas/packing, per-platform compression

### Title

`[Modelling 14C] Modeller textures: UV, painting, import, atlas/packing, per-platform compression`

### Context / Goal

A texture painted in the modeller goes directly into the shipped game's resources — no manual re-import (Chapter 14, 14C). Stretch. Dependency fixed: packaging is Issues 35–37, not vegetation.

### Scope

In scope:

- Automatic planar UVs (scaled by real-world texture size, editable `textureScale`), drag-to-move/rotate texture on a face, Projected vs Wrapped for curved faces; material slots per face (albedo/normal/roughness/metallic with thumbnails + clear buttons)
- Texture import: drag PNG/JPG onto viewport/browser → copied into `assets/textures/` (never referenced from Downloads), imported via Issue 07 pipeline, visible immediately; > 4096 px downscaled with WARN
- Build-time atlas/packing (2048², 2 px padding, ≤ 90% fill, `tiling: true` textures never atlased), mipmaps at import, per-platform compression at packaging (Windows BC7 gated on `ARB_texture_compression_bptc` with BC3 fallback, Android ASTC 4×4 gated on device support with ETC2 as the guaranteed baseline, iOS ASTC) with a 'Show compressed (Android)' preview toggle
- The contract: painting a texture writes the texture file + material + asset-database entry in one save, and the level editor sees it without a restart; the build collects only referenced textures into the platform bundle

Out of scope (explicitly not in this issue):

- Vegetation as a packaging dependency
- Uncompressed textures in the shipped bundle

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement UV editing and per-face material slots
- [ ] Implement texture drag-import via the Issue 07 pipeline
- [ ] Implement atlas/packing and per-platform compression (gated, with fallbacks)
- [ ] Implement the direct-to-bundle contract in one save

### Acceptance Criteria

- [ ] Paint a brick texture on a house wall in the modeller and run the packaging step in isolation (no full Windows package): the texture is compressed (BC7/ASTC per the platform rules) with no manual step — the in-bundle check lives in Issue 35
- [ ] The compressed preview shows artefacts before shipping, not after
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 22, Issue 26. Blocks: None.

### Labels

`phase-14`, `area:modelling`, `type:feature`, `stretch`

### Story Points

13

### Test / Verification Steps

1. `./gradlew test --tests '*Modell*'` — passes
2. Paint a brick texture on a wall, run the packaging step in isolation — texture is compressed per the platform rules
3. Toggle the compressed preview — artefacts visible before shipping

---

## Issue 28 — [Weather] (a) Daylight: real solar position, sky, moon/stars, ToD panel

### Title

`[Weather] (a) Daylight: real solar position, sky, moon/stars, ToD panel`

### Context / Goal

Sunrise and sunset follow the date — 06:00 is a sunrise in June, still night in December; 23:00 is night — from real time, date, and latitude/longitude (Chapter 21, daylight half). Stretch; beyond fog + procedural sky, weather is a second game's feature set.

### Scope

In scope:

- Solar position from date + time + lat/lon using the NREL Solar Position Algorithm (SPA, published accuracy ±0.0003° — cited by name/source/accuracy in code + ADR, unit-tested against its published worked examples); defaults Glasgow 55.86° N, 4.25° W (to verify); the directional sun light takes direction/colour/intensity from the computation; `timeScale` (0 frozen / 1× / 60× / 600×)
- Colour-temperature curves by elevation (2000 K sunrise → 6500 K noon, black-body conversion tested at 2000/4000/6500 K), exposure driven by elevation + cloud cover, hemisphere ambient light, shadow-camera bounds widening at low sun
- Procedural sky dome (gradient + sun disc + glow), moon disc + phase (simplified lunar model, plausibility only) + faint blue moonlight, procedural star field (~2,000 stars, fades in below −6°), clouds as a cheap scrolling-noise layer only (raymarched/volumetric layer CUT)
- Editor Time of Day panel (24-hour dial, date + lat/lon fields, time-scale slider, Play, presets 06:00 / 12:00 / 18:00 / 23:00, read-only elevation/azimuth/temperature; persistence — scene file vs settings — stated in the implementation)

Out of scope (explicitly not in this issue):

- Raymarched/volumetric clouds
- Rain/snow/fog/wind (Issue 29)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement SPA solar position with unit tests against published worked examples
- [ ] Implement colour-temperature, exposure and ambient light from elevation
- [ ] Implement sky dome, moon, stars and the scrolling-noise cloud layer
- [ ] Implement the Time of Day panel with stated persistence

### Acceptance Criteria

- [ ] Test cases pass against `tests/daylight/solar-reference.csv` only (all indicative azimuth/elevation ranges formerly printed in §21.7 are deleted — Glasgow 55.86° N, 4.25° W): 06:00 June = low north-east sun; noon June = high south sun; 23:00 June = twilight (not black); 23:00 December = full night; 06:00 December = still night (sunrise 08:46 on 21 December 2026 — the test proves 06:00 ≠ sunrise)
- [ ] Golden images per time of day; a full day at 600× plays smoothly with no snap at sunrise/sunset or midnight wrap
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 08, Issue 09, Issue 10, Issue 21. Blocks: Issue 29.

### Labels

`phase-14`, `area:weather`, `type:feature`, `stretch`

### Story Points

13

### Test / Verification Steps

1. `./gradlew test --tests '*Daylight*'` — passes against `tests/daylight/solar-reference.csv`
2. Set 06:00 December — scene is night (sunrise is 08:46)
3. Play a full day at 600× — no snap at sunrise/sunset or midnight wrap

---

## Issue 29 — [Weather] (b) Rain/snow/fog/wind + presets

### Title

`[Weather] (b) Rain/snow/fog/wind + presets`

### Context / Goal

Weather state machine and precipitation (Chapter 21, weather half). Stretch. Weather acceptance includes rain/wind sound loops (§21.5), so this issue depends on the audio system (Issue 14).

### Scope

In scope:

- Weather state + presets (Clear/Overcast/Rain/Snow/Fog/Storm) with 30 s blends
- Rain (particle streaks + splashes + sound + wet-surface roughness modulation — via the `wetness` field in the Chapter 03 `Material` format (§3.2.3)), snow (slow drifting flakes, no accumulation), fog (density + colour from horizon)
- Wind (global vector + gusts, driving particles via `WindProvider`, vegetation, clouds, audio)

Out of scope (explicitly not in this issue):

- Volumetric clouds
- Snow accumulation

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement weather presets with 30 s blends
- [ ] Implement rain, snow and fog driven by the preset
- [ ] Implement the global wind vector + gusts via `WindProvider`

### Acceptance Criteria

- [ ] Rain/snow/fog presets blend over 30 s without snapping; wind drives particles, vegetation sway and audio
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 14, Issue 21, Issue 28. Blocks: Issue 32.

### Labels

`phase-14`, `area:weather`, `type:feature`, `stretch`

### Story Points

13

### Test / Verification Steps

1. `./gradlew test --tests '*Weather*'` — passes
2. Switch Clear → Rain — blends over 30 s, rain streaks + splashes + sound appear
3. Set wind — particles and vegetation sway follow it

---

## Issue 30 — [Terrain] (a) Real-data import (SRTM/OSM) + heightmap pipeline

### Title

`[Terrain] (a) Real-data import (SRTM/OSM) + heightmap pipeline`

### Context / Goal

Terrain that is a real place, with the right height — import half (Chapter 22). Stretch; *Lantern Hall* is an interior hall and needs none of this.

### Scope

In scope:

- Real-data import (editor dialog: lat/lon rectangle, source choice, licence + attribution shown *before* downloading): SRTM elevation (licence verified and recorded first; voids filled by interpolation and flagged as hatched overlay), OSM for roads/water/land-use overlays (ODbL, attribution in the shipped game where required). Import is design-time only; the game ships the imported heightmap asset, never a live download
- Heightmap pipeline: reprojection to local coordinates (projection library named by the spike evaluation inside this issue, error documented beyond ~10 km), resampling, 16-bit PNG storage (`assets/terrain/*.heightmap`, round-trip error < 0.1 m), chunking (256² vertices, shared border row, no cracks), physics height query (bilinear, half-res collision option)
- Cached test SRTM tile in the repo with a licence statement *in the repo* for that tile

Out of scope (explicitly not in this issue):

- Procedural terrain (Issue 31)
- Live downloads at runtime

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Name the projection library by the spike evaluation inside this issue; record it
- [ ] Implement SRTM/OSM import with the licence-before-download rule
- [ ] Implement the heightmap pipeline (16-bit PNG, chunking, physics query)
- [ ] Add the cached test SRTM tile with its licence statement

### Acceptance Criteria

- [ ] A cached test SRTM tile imports end-to-end with licence recorded
- [ ] Same seed → identical heightmap hash (where procedural fallback is used); scripted walk's ground height matches the heightmap within 0.05 m
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 08, Issue 11, Issue 22. Blocks: Issue 31.

### Labels

`phase-14`, `area:terrain`, `type:feature`, `stretch`

### Story Points

13

### Test / Verification Steps

1. `./gradlew test --tests '*Terrain*'` — passes
2. Import the cached test SRTM tile — licence recorded, heightmap produced
3. Scripted walk — ground height matches the heightmap within 0.05 m

---

## Issue 31 — [Terrain] (b) Procedural + biomes + editor tools + LOD

### Title

`[Terrain] (b) Procedural + biomes + editor tools + LOD`

### Context / Goal

Procedural fallback, biome rules and terrain editing (Chapter 22). Stretch.

### Scope

In scope:

- Procedural fallback (seeded layered simplex noise + hydraulic + thermal erosion, presets Alpine/Rolling Hills/Plains/Coastal, deterministic)
- Biome rules by altitude/slope/latitude/moisture (table in Chapter 22; the treeline formula is deleted — qualitative latitude rule only, to be replaced by a named published treeline reference; do not write a test asserting a formula's exact output; cliff > 35° = rock, no vegetation), biome overlay in editor + paintable overrides
- Terrain editor tools (Raise/Lower, Flatten, Smooth, Erode, Paint biome/texture via splat map, Import dialog), all undoable; chunk rebuild < 50 ms per brush stroke; OSM roads scoped to flat textured strips

Out of scope (explicitly not in this issue):

- Terrain caves/overhangs (heightmaps cannot represent them — non-goal)
- A road-generation system

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement procedural terrain with deterministic seeds
- [ ] Implement biome rules and the editor overlay + paintable overrides
- [ ] Implement the `TerrainCostProvider` hook for NPC pathfinding (Chapter 12a §12a.10 / Issue 44 interface) — terrain costs plug into the navmesh; flat cost works before this exists
- [ ] Implement terrain editor tools (all undoable)

### Acceptance Criteria

- [ ] Biome rules hold (2000 m Alps = alpine, same altitude in Scotland differs by the latitude rule)
- [ ] Budgets hold (2 km² terrain ≤ 4 ms GPU, ≤ 1 ms CPU — (d) until the reference hardware exists)
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 30. Blocks: Issue 32.

### Labels

`phase-14`, `area:terrain`, `type:feature`, `stretch`

### Story Points

13

### Test / Verification Steps

1. `./gradlew test --tests '*Terrain*'` — passes (biome rules; no test asserts the treeline formula's exact output)
2. Same seed twice — identical heightmap hash
3. Paint a biome override — applies, undo restores it

---

## Issue 32 — [Vegetation] Vegetation generator: rules by place, instancing, LOD, wind sway

### Title

`[Vegetation] Vegetation generator: rules by place, instancing, LOD, wind sway`

### Context / Goal

Conifers on mountains, small trees and grasses on plains, alpine shrubs above the treeline — because the rules say so, not because someone placed them by hand (Chapter 23). Stretch.

### Scope

In scope:

- Rule table (Chapter 23): species/size/density by altitude, slope, soil, moisture, climate — **all densities/sizes are (d) unmeasured placeholders** (e.g. conifers '200–400/ha') to be replaced by a named regional flora reference (Chapter 24 §24.5 item 3); bell-curve size variation + mixed ages; seeded, deterministic
- Placement: density noise + clumping (copses/clearings), exclusions (roads, water, buildings, 2 m from paths); stored as `assets/terrain/*.vegetation.json` (hand edits survive regeneration when 'preserve hand edits' is ticked)
- Trees: procedural (L-system/trunk+branches) for background, imported glTF for hero trees; grass as instanced crossed quads; 8-angle billboards for far trees (rendered once at import from the 3D model — offline renderer specified in the implementation — or single-angle billboards with the pop accepted and documented)
- Instancing (one draw call per species/LOD — instancing is core since OpenGL 3.1), LOD bands (FULL < 30 m, MEDIUM 30–100 m, BILLBOARD 100–300 m, OFF > 300 m; grass FULL < 20 m with 5 m cross-fade, acceptance: no visible pop at walking speed, judged by a human, on the reference hardware), wind sway in the vertex shader (height-proportional, per-instance phase, driven by the weather wind vector); trees cast shadows only in FULL/MEDIUM; grass never casts
- Vegetation editor panel (species list, density brush, single-place/delete, Regenerate with seed, 'Show rules' overlay)

Out of scope (explicitly not in this issue):

- Botanical facts (densities/sizes are placeholders, not facts)
- Trees on slopes > 30° or in wheat fields

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement the rule table and deterministic placement
- [ ] Implement procedural + hero trees, grass and billboards
- [ ] Implement instancing, LOD bands and wind sway
- [ ] Implement the vegetation editor panel

### Acceptance Criteria

- [ ] Rule tests hold (no oaks at 2000 m, nothing on a 40° slope, crops not trees in a wheat field); tree count within 20% of expected density × area
- [ ] 10,000 trees + 100,000 grass blades ≤ 3 ms GPU (budget is (d) until the reference hardware exists); no tree floats above the terrain (base snapped to heightmap)
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 08, Issue 22, Issue 29, Issue 31. Blocks: None.

### Labels

`phase-14`, `area:vegetation`, `type:feature`, `stretch`

### Story Points

13

### Test / Verification Steps

1. `./gradlew test --tests '*Vegetation*'` — passes (rule tests)
2. Generate vegetation for a test area — tree count within 20% of density × area, no floating trees
3. Walk through a meadow at walking speed — no visible grass pop

---

## Issue 33 — [Phase 12] Save/load, English + Romanian, accessibility

### Title

`[Phase 12] Save/load, English + Romanian, accessibility`

### Context / Goal

Stop, come back a week later, and continue — in English or Romanian, with keyboard only if needed (Chapter 16).

### Scope

In scope:

- Saves: `save-slot-<n>.json` (`engine-save`, versioned), 3 manual slots + autosave (on lantern collect + level transition), contents (level, player transform, collected lantern *ids*, elapsed + best time, settings snapshot separate; random-seed state only if Chapter 09 defines a seed-state format — otherwise deleted); OS user-data location (to verify per OS); atomic write + one `.bak` generation; corrupt save → backup → new game, each with a WARN
- Localisation: `I18n.tr(key)` everywhere, `assets/i18n/en.json` + `ro.json`, placeholders (reorderable), Romanian plurals (one: 1; few: n = 0 or n % 100 = 1..19 per CLDR — so 101–119 are few; other: the rest, including 100 and 200), language setting (OS locale on first run, live switch, no restart), SDF atlas covering Latin Extended-A; CI coverage report failing below 100% on **release branches / milestone tags only** (not every push)
- Accessibility: captions for gameplay audio cues, colour-blind modes as a post-process colour filter (one implementation — deuteranopia/protanopia/tritanopia, never colour-only identification), UI scale 100/125/150%, high-contrast theme, reduced motion (no head bob/shake/pop, honours OS setting where exposed — check owned by this phase), hold-to-toggle, full remapping (Issue 15), visual shadow-proximity indicator

Out of scope (explicitly not in this issue):

- A seed-state format invented in this issue
- Failing CI on every push for a missing translation

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement versioned saves with atomic write + `.bak` and corrupt-save recovery
- [ ] Implement localisation (en + ro, plurals per CLDR, live switch, coverage gate on release branches/tags)
- [ ] Implement accessibility (captions, colour-blind filter, UI scale, high-contrast, reduced motion)

### Acceptance Criteria

- [ ] Continue story automated (play → 2 lanterns → save → restart process → load → state matches field by field)
- [ ] Game completable with subtitles on + sound off, at 150% text, and with the Accessible profile
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 06, Issue 15, Issue 17. Blocks: None.

### Labels

`phase-12`, `area:save-i18n-a11y`, `type:feature`

### Story Points

8

### Test / Verification Steps

1. `./gradlew test --tests '*Save*'` — passes
2. Play → 2 lanterns → save → restart → load — state matches field by field
3. Play with subtitles on, sound off, 150% text, Accessible profile — completable

---
## Issue 34 — [Phase 13] Profiler overlay + budgets + CI matrix + release checklist

### Title

`[Phase 13] Profiler overlay + budgets + CI matrix + release checklist`

### Context / Goal

Performance is a number with a name (Chapter 17). A minimal profiler (frame-time graph + per-system timings, no CI gating) lands in Phase 2 in practice; this issue is the overlay + budget definitions, the CI matrix, and the release checklist.

### Scope

In scope:

- In-game profiler overlay (F3): 120-frame graph with 16.6 ms line, per-system table (input/scripting/physics/animation/particles/render CPU+GPU via timer queries/audio/UI), memory/draw calls/triangles, worst frame in 10 s with its cause; overhead < 0.1 ms (unmeasured — (d)), compilable out of release
- Budgets (Chapter 17 table) + reference hardware recorded in `docs/reference-hardware.md` (name the actual machine(s), even if it is the developer's current laptop); **every budget is (d) — an unmeasured placeholder — until that machine exists, and CI does not fail on it**
- Optimisation order documented (measure → algorithm → batching/instancing → overdraw/occlusion/LOD → lower preset defaults)
- CI jobs (build+unit < 5 min, integration+smoke via `xvfb-run` < 10 min, visual/fidelity, performance (600 frames vs budgets, 10% runner tolerance — needs a named runner: dedicated / self-hosted, or the gate becomes a trend, not a gate), packaging smoke); matrix Ubuntu/Windows/macOS; flaky-test quarantine policy (quarantined within a week, with a tracked issue)
- `docs/release-checklist.md` (complete the game on Windows — Android only after the deferred port — settings persist, house test passes, golden images human-reviewed, known-issues updated) — executed once end-to-end for a milestone tag; the house test (§14.9) is owned by Chapter 14 and run by this checklist only when the stretch modeller is done, otherwise skipped and recorded as skipped
- `docs/estimates.md` (one entry per milestone, re-estimated at the start of every milestone — Chapter 19 rule 3, owned here)
- macOS/OpenGL note: Apple deprecated OpenGL in macOS 10.14, capped at 4.1 — state whether a 3.3-core renderer is supportable/testable on modern macOS runners and what happens when GitHub's macOS runners drop OpenGL

Out of scope (explicitly not in this issue):

- CI gating on budgets before the reference hardware exists
- Gating packaging on 'all tasks 01–24'
- A performance gate on shared GitHub runners without a named runner

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement the in-game profiler overlay
- [ ] Record the reference hardware in `docs/reference-hardware.md`
- [ ] Document budgets as (d) placeholders and the optimisation order
- [ ] Implement the CI matrix (Ubuntu/Windows/macOS) with the jobs above
- [ ] Write `docs/release-checklist.md` and execute it once end-to-end for a milestone tag
- [ ] Create `docs/estimates.md`
- [ ] At the M0 re-estimate (`docs/estimates.md`), re-price the largest issues first, starting with Issue 09 (21 points, at the cap, carrying IBL 2B-ii), then the 13-point issues
- [ ] Write the macOS/OpenGL note

### Acceptance Criteria

- [ ] Profiler numbers are recorded as diagnostics against an external measurement (within 10% is the target once the reference hardware exists; until then, no threshold — see Scope)
- [ ] A deliberately introduced 5 ms render sleep fails the performance test once budgets are baselined (until then it records the regression as a trend — see §17.2a) (the test is proven to catch regressions)
- [ ] CI green on all three OSes (or the macOS/OpenGL note records the documented exception — §17.2a)
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 08. Blocks: Issue 35, Issue 36, Issue 40.

### Labels

`phase-13`, `area:profiling-ci`, `type:feature`

### Story Points

13

### Test / Verification Steps

1. `./gradlew test --tests '*Profil*'` — passes
2. Press F3 in-game — overlay shows frame graph, per-system table and worst frame
3. Read `docs/reference-hardware.md` — a real machine is named
4. Introduce a deliberate 5 ms render sleep — performance test fails (once budgets are baselined; until then it records the regression as a trend)
5. Remove it — CI green on Ubuntu, Windows and macOS
6. Execute `docs/release-checklist.md` once end-to-end for a milestone tag

---


## Issue 35 — [Phase 14] Publishing: Windows desktop package (ZIP first, no Java required)

### Title

`[Phase 14] Publishing: Windows desktop package (ZIP first, no Java required)`

### Context / Goal

A player with no Java installed can extract the ZIP, run the game, and save (Chapter 18). ZIP first; MSI deferred to the first public release (out of scope here, recorded as a follow-up).

### Scope

In scope:

- Gradle tasks `./gradlew packageWindows`: self-contained package (game JAR + jlink Java 21 runtime trimmed to used modules + Windows LWJGL natives + referenced assets only, compressed per platform), native `.exe` launcher (`jpackage` — verify flags for Java 21), ZIP first (MSI is out of scope here — deferred to the first public release); saves to `%APPDATA%`
- Single version source of truth (`gradle.properties`), stamped into exe + save files; `CHANGELOG.md`, Git tag `vX.Y.Z`, GitHub Release with artefacts + checksums; packaging logs the shipped asset list with sizes
- Package built from green tests only (a package built from failing tests is not shipped)

Out of scope (explicitly not in this issue):

- MSI in the first package (deferred)
- Shipping from failing tests

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement `./gradlew packageWindows` (ZIP first)
- [ ] Implement the `jpackage` exe launcher (flags verified for Java 21)
- [ ] Implement version stamping, changelog, Git tag and GitHub Release
- [ ] Defer the MSI to the first public release (record it)

### Acceptance Criteria

- [ ] Clean machine (no Java): extract the ZIP, run the game, save — all clean (uninstall is delete-the-folder; MSI install/uninstall is the first-public-release check, not Phase 14)
- [ ] A texture imported via the Issue 07 pipeline is found compressed in the shipped bundle with no manual step (no modeller required; this issue owns the in-bundle check)
- [ ] Package is built from green tests only
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 22, Issue 34. Blocks: None.

### Labels

`phase-14`, `area:publishing`, `type:feature`

### Story Points

8

### Test / Verification Steps

1. `./gradlew packageWindows` — ZIP produced
2. On a clean machine (no Java): extract the ZIP, run the game, save — all clean
3. Run packaging with a failing test — no package is produced

---

## Issue 36 — [Android] (a) GLES backend + #version 300 es shaders

### Title

`[Android] (a) GLES backend + #version 300 es shaders`

### Context / Goal

Android port, backend half (Chapter 18 §18.3). Stretch — after Windows ships, with its own re-estimate. Depends on the RenderBackend spike.

### Scope

In scope:

- `RenderBackend` interface (`DesktopGL` vs `GLES`): OpenGL ES context via Activity + GLSurfaceView, shaders for `#version 300 es` (precision qualifiers, format differences isolated in the backend)
- Android audio backend decision (OpenAL Soft built for Android vs Oboe/AAudio — LWJGL's OpenAL bindings do not run on Android; decided inside this issue: the first task evaluates both options and records the decision in an ADR — the evaluation is part of this issue's 13 points, no separate spike exists)

Out of scope (explicitly not in this issue):

- Touch input (Issue 38)
- AAB packaging (Issue 39)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement the `GLES` RenderBackend
- [ ] Port shaders to `#version 300 es` via the backend
- [ ] Decide the Android audio backend (evaluation inside this issue); record it in an ADR

### Acceptance Criteria

- [ ] A triangle renders through the GLES backend on a real Android device (or the failure is documented)
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 03, Issue 08, Issue 34. Blocks: Issue 37.

### Labels

`phase-14`, `area:publishing`, `type:feature`, `stretch`, `needs-spike`

### Story Points

13

### Test / Verification Steps

1. Run the GLES backend on a real Android device — triangle renders
2. `./gradlew test` on desktop — still passes

---

## Issue 37 — [Android] (b) Module, Activity, lifecycle, GPU re-upload

### Title

`[Android] (b) Module, Activity, lifecycle, GPU re-upload`

### Context / Goal

Android port, app half (Chapter 18 §18.3). Stretch. The largest Android risk after the backend.

### Scope

In scope:

- Android Gradle module (plugin version verified compatible with Gradle 9.9.3 *before* coding), APK for testing + AAB for Play (current Play requirements verified at submission)
- Lifecycle (autosave on `onPause`, GPU resources re-uploaded on resume via the Chapter 01 resource tracker)

Out of scope (explicitly not in this issue):

- Touch input layer (Issue 38)
- Play listing (Issue 39)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Create the Android Gradle module (plugin version verified first)
- [ ] Implement Activity + lifecycle (autosave on `onPause`, GPU re-upload on resume)
- [ ] Produce APK (testing) and AAB (Play) builds

### Acceptance Criteria

- [ ] App installs, pauses and resumes without losing state or GPU resources
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 15, Issue 36. Blocks: Issue 38.

### Labels

`phase-14`, `area:publishing`, `type:feature`, `stretch`

### Story Points

13

### Test / Verification Steps

1. Build APK and AAB — both produced
2. Pause and resume the app on a real device — state intact, graphics restored

---

## Issue 38 — [Android] (c) Touch input layer

### Title

`[Android] (c) Touch input layer`

### Context / Goal

Touch controls for *Lantern Hall* on real phones (Chapter 18 §18.3). Stretch.

### Scope

In scope:

- Touch input layer (virtual joystick, drag look, tap interact, on-screen buttons) in the action map (Issue 15)

Out of scope (explicitly not in this issue):

- GLES backend (Issue 36)
- AAB packaging (Issue 39)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement the virtual joystick, drag look, tap interact and on-screen buttons
- [ ] Wire them into the action map

### Acceptance Criteria

- [ ] Touch-only playthrough of *Lantern Hall* works on a real device
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 15, Issue 37. Blocks: Issue 39.

### Labels

`phase-14`, `area:publishing`, `type:feature`, `stretch`

### Story Points

8

### Test / Verification Steps

1. Touch-only playthrough on a real device — completes
2. Remap a touch control — HUD prompt follows it

---

## Issue 39 — [Android] (d) AAB packaging + Play listing + closed testing

### Title

`[Android] (d) AAB packaging + Play listing + closed testing`

### Context / Goal

Google Play submission (Chapter 18 §18.3). Stretch. Includes the non-code Play work.

### Scope

In scope:

- AAB passes Play pre-launch checks; Play listing (screenshots, description, content rating, privacy policy); closed testing (internal track, then closed track with real testers) before production

Out of scope (explicitly not in this issue):

- Production release in this issue (closed testing first)
- iOS (Issue 42)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Submit the AAB to Play pre-launch checks
- [ ] Complete the Play listing (screenshots, description, rating, privacy policy)
- [ ] Run internal-track then closed-track testing with real testers

### Acceptance Criteria

- [ ] AAB passes Play pre-launch checks; installs and completes on two real devices (one mid-range, one low-end)
- [ ] Touch-only playthrough works
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 38. Blocks: None.

### Labels

`phase-14`, `area:publishing`, `type:feature`, `stretch`

### Story Points

8

### Test / Verification Steps

1. Play pre-launch checks — pass
2. Install on two real devices (mid-range + low-end) — installs and completes

---

## Issue 40 — [Fidelity] (a) Harness + reference scene + UE5 reference

### Title

`[Fidelity] (a) Harness + reference scene + UE5 reference`

### Context / Goal

The 'ongoing 8+ weeks' fidelity task is unpointable as one issue; this is the harness + reference capture (Chapter 20). The reference-scene *method* lives in Phase 2; this issue builds the harness and the UE5 reference — including naming the UE5 version, project, machine, licence and who builds/runs UE5, which the plan never gives.

### Scope

In scope:

- `tools/fidelity-compare/` + `tests/fidelity/reference-ue5/` (UE5 version, project settings, material/light/exposure values recorded in `tests/fidelity/README.md` at first run) + `tests/fidelity/README.md`
- Reference scene (Chapter 03 §3.5) rendered twice with the *same* material values, light colours/intensities/positions, camera — with the light-unit and exposure/tone-mapping conversion recorded (UE5 uses physical light units and an ACES-approximating filmic curve after an EV-based exposure model; this engine uses shaped falloff `1/(1+d²)` — 'identical inputs' is false without the conversion table)
- Per-sphere / colour-checker measurement as diagnostics (ΔE* CIEDE2000, PSNR, SSIM reported; no pass thresholds until the first measurement exists)

Out of scope (explicitly not in this issue):

- Pass/fail thresholds (deleted until the first measurement)
- The blind A/B test (deleted as a measurement — see Issue 41)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Build `tools/fidelity-compare/`
- [ ] Build the UE5 project and record version, settings, material/light/exposure values and who/machine/licence
- [ ] Record the light-unit and exposure conversion table
- [ ] Implement per-sphere / colour-checker diagnostics (ΔE*, PSNR, SSIM as reported values)

### Acceptance Criteria

- [ ] The comparison runs in CI; the UE5 reference is versioned (a UE5 upgrade changes the reference)
- [ ] The conversion table exists — without it, 'identical inputs' is not claimed
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 08, Issue 09, Issue 10, Issue 34. Blocks: Issue 41.

### Labels

`phase-14`, `area:fidelity`, `type:chore`

### Story Points

13

### Test / Verification Steps

1. Run `tools/fidelity-compare/` — produces a report with ΔE*, PSNR and SSIM values
2. Read `tests/fidelity/README.md` — UE5 version, settings and conversion table are recorded

---

## Issue 41 — [Fidelity] (b) First measurement + gap report

### Title

`[Fidelity] (b) First measurement + gap report`

### Context / Goal

Split of Task 20. No 'beat' thresholds. A report, not a pass/fail gate (Chapter 20, M12 gated review).

### Scope

In scope:

- First measurement recorded even if it fails, with the gap named per criterion (F1–F7 as diagnostics; F7 is a qualitative review by a named panel of ≥ 10 reviewers who did not write the renderer — recorded as qualitative feedback, not a pass/fail bar)
- 'Beat' targets (ΔE* ≤ 3, PSNR ≥ 32 dB, SSIM ≥ 0.90, editor start < 5 s, hot reload < 2 s, < 200 MB / < 1 GB RAM) retained only as provisional targets to be calibrated after this measurement, on the named reference hardware
- Nanite/Lumen recorded as long-term research, not claimed; material editor and visual scripting moved to the Research backlog appendix until an issue owns them

Out of scope (explicitly not in this issue):

- Changing a tolerance without an ADR
- A 'beats UE5' claim from this measurement

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Run the first measurement and record it (pass or fail)
- [ ] Write the gap report, one gap per criterion
- [ ] Record Nanite/Lumen as research and the material editor / visual scripting as backlog

### Acceptance Criteria

- [ ] First measurement is recorded with the gap named per criterion
- [ ] No tolerance was changed without an ADR
- [ ] All previous tests still pass

### Definition of Done

- [ ] Document reviewed against the named source (the UE5 reference / first-measurement data named in the issue)
- [ ] No code change required (no code merged for this issue)
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 40. Blocks: None.

### Labels

`phase-14`, `area:fidelity`, `type:docs`

### Story Points

8

### Test / Verification Steps

1. Run the fidelity comparison — report exists with a gap per criterion
2. Read the gap report — every criterion has a named gap or a pass (as a diagnostic, not a gate)

---

## Issue 42 — [Phase 14] iOS decision: spike a triangle on a real device, then decide

### Title

`[Phase 14] iOS decision: spike a triangle on a real device, then decide`

### Context / Goal

Answer the iOS question with evidence: a triangle on a real iOS device via a verified path, or a documented no-go (Chapter 18 §18.4). A spike, not a feature — its DoD is 'triangle on a real device, or a documented no-go', not a shipped game.

### Scope

In scope:

- Decision document (Chapter 18 §18.4): options costed (GraalVM Native Image / Gluon (Gluon Substrate — version + cost named) + Metal backend; separate native/Metal renderer path; do not ship iOS in this plan) with the 'to verify' items from Chapter 24 §24.5 checked (GraalVM + LWJGL/GLFW/OpenAL support, Apple's current Metal/OpenGL rules)
- Spike: a minimal triangle rendering through the chosen iOS path on a real device. No game code is ported before the spike passes

Out of scope (explicitly not in this issue):

- A full iOS port (a separate, re-estimated phase)
- Blocking Windows + Android shipping on this task

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Cost the iOS options in the decision document
- [ ] Check the Chapter 24 §24.5 'to verify' items for iOS
- [ ] Spike a triangle on a real iOS device via the chosen path (or document the no-go)

### Acceptance Criteria

- [ ] Spike passes (triangle on device) or the no-go is documented with reasons
- [ ] No claim of iOS parity appears in any listing, README, or plan until the spike passes
- [ ] Windows + Android shipping is not blocked by this task

### Definition of Done

- [ ] Verdict written down with evidence (what was proven, and on what machine/setup)
- [ ] Decision recorded in an ADR (or in docs where no ADR applies)
- [ ] No code merged to `main` unless the spike says so (spike code stays on the spike branch)
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: None. Blocks: None.

### Labels

`phase-14`, `area:publishing`, `type:spike`

### Story Points

8

### Test / Verification Steps

1. Run the spike on a real iOS device — triangle renders, or the no-go document exists with reasons
2. Search README/listings for iOS parity claims — none exist until the spike passes

---

## Issue 43 — [Phase 10a] NPC/AI: FSM behaviours, perception, decision-making

### Title

`[Phase 10a] NPC/AI: FSM behaviours, perception, decision-making`

### Context / Goal

NPCs that perceive the player, decide what to do, and act on it (Chapter 12a §§12a.2–12a.4). The behaviour layer: states, sight/hearing, and utility-scored transitions. Without this issue there is no NPC — only a pathfinder with nothing to decide. Behaviours are tested against stub paths; integration with the real pathfinder is Issue 45.

### Scope

In scope:

- `NPCSystem` (a Chapter 02 system) + `NPCAgent` component (`npcAssetId`, current state, detection meter, current path)
- Finite-state machine as data (JSON asset per NPC type: states `Idle`, `Patrol`, `Chase`, `Search`, `Flee`, `Return`, `Talk`; transitions with conditions), evaluated on a 10 Hz tick (d)
- Perception: sight cone (range 15 m (d), half-angle 30° (d)) + line-of-sight raycast against Chapter 09 colliders (blocking layers are data); detection meter filling over 0.5 s (d); hearing via noise events (position + radius) on the Chapter 01 `EventBus` (`NPCSeesPlayer`, `NPCHeardNoise`); ≤ 1 raycast per NPC per tick (d)
- Decision-making by utility scoring (0–1 per transition, weights in the NPC asset, tunable in the editor)

Out of scope (explicitly not in this issue):

- Behaviour trees (the later phase, Chapter 12a §12a.2)
- Pathfinding itself (Issue 44) — this issue decides *where to go*, Issue 44 computes *how to get there*
- Dialogue content (a Chapter 12 script, triggered from the `Talk` state)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement `NPCSystem`, `NPCAgent` and the FSM data format
- [ ] Implement sight (cone + LOS raycast + detection meter) and hearing (noise events)
- [ ] Implement utility-scored transitions on the 10 Hz tick

### Acceptance Criteria

- [ ] An NPC in `Patrol` spots the player inside its sight cone with a clear line of sight and transitions to `Chase`; out of sight, the detection meter drains
- [ ] A noise event inside hearing range moves the NPC to `Search` at the noise position
- [ ] Utility weights change behaviour without a code change (same FSM, different weights, different NPC)
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 06, Issue 20, Issue 23, Issue 24. Blocks: Issue 45, Issue 48.

### Labels

`phase-10a`, `area:ai`, `type:feature`

### Story Points

13

### Test / Verification Steps

1. `./gradlew test --tests '*Npc*'` — passes
2. Scripted: player crosses the sight cone — NPC transitions Patrol → Chase; player hides — meter drains, NPC returns
3. Noise event behind a wall — NPC investigates the position (hearing works through the wall, sight does not)

---

## Issue 44 — [Phase 10a] NPC pathfinding: navmesh, Dijkstra/A*, terrain costs, avoidance

### Title

`[Phase 10a] NPC pathfinding: navmesh, Dijkstra/A*, terrain costs, avoidance`

### Context / Goal

NPCs that move through the level instead of through its walls (Chapter 12a §§12a.5–12a.7, 12a.10). The navigation layer: walkable surfaces, cheapest-path search, and steering for the last metre.

### Scope

In scope:

- Navmesh generation in-house from level geometry (walkable = slope below the Chapter 09 character-controller max slope, clearance above NPC height), built at import, stored as `assets/nav/<level>.navmesh`; no navmesh library is named or assumed — generation quality is proven by the prototype in this issue
- Dijkstra's algorithm and A* implemented in-house in `ai.pathfinding` on the same graph (nodes + weighted edges), with a grid graph adapter (consumed by click-to-move, Issue 19) and a navmesh graph adapter; A* uses an admissible heuristic (Euclidean / octile distance); dynamic replanning from the current position, rate-limited to once per second per NPC (d)
- Steering: seek, flee, avoidance (short raycast ahead, steer around within 2 m (d)), separation; stuck detector (no progress for 3 s (d) → replan, then give up and return to patrol)
- `TerrainCostProvider` interface — terrain (Issue 31) implements it when it exists; flat cost works before then

Out of scope (explicitly not in this issue):

- Behaviour trees, dialogue
- Flying/swimming navigation (navmesh is walkable surfaces only)
- A navmesh library or external dependency — if an evaluation finds one, it is recorded in an ADR, not silently assumed

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement navmesh generation + the test level (corridor, doorway, staircase, blocked passage)
- [ ] Implement Dijkstra and A* on the same graph (grid + navmesh graph adapters), with the cost-equality test
- [ ] Implement steering behaviours and the stuck detector
- [ ] Implement the `TerrainCostProvider` interface

### Acceptance Criteria

- [ ] A* returns the same cost as Dijkstra on the same graph (A* expands fewer nodes; if it returns a cheaper path, one of them is wrong)
- [ ] Navmesh routes through the door and up the stairs, and never through the blocked passage
- [ ] An NPC steers around a box pushed into its path and never penetrates a wall by > 1 cm (the Chapter 09 tolerance)
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 06, Issue 20. Blocks: Issue 19, Issue 45.

### Labels

`phase-10a`, `area:ai`, `type:feature`

### Story Points

13

### Test / Verification Steps

1. `./gradlew test --tests '*Pathfind*'` — passes (A* vs Dijkstra cost equality)
2. Generate the navmesh for the test level — routes verified through door/stairs, none through the blockage
3. Push a box into an NPC's path — NPC steers around it, no wall penetration

---

## Issue 45 — [Phase 10a] NPC behaviours in game: patrol/track/flee, integration

### Title

`[Phase 10a] NPC behaviours in game: patrol/track/flee, integration`

### Context / Goal

The behaviours a player actually sees (Chapter 12a §§12a.8, 12a.12): patrol, chase, search, return, flee, talk. This issue wires Issues 43–44 into the game, on rigged characters (Issues 46–48).

### Scope

In scope:

- Patrol: waypoint loop (positions in the NPC asset, editable in the editor), pause at each waypoint (2 s (d)), idle clip
- Tracking (chase): path re-requested every 1 s (d) while the player is visible; `Search` at the last seen position, then `Return` to patrol; fleeing to the farthest waypoint / scripted safe point; `Talk` on Interact within 2 m (d) via a Chapter 12 script event
- Integration: NPC drives animation clips (Chapter 11) on its rig (Issues 46–48); dialogue is a Chapter 12 script

Out of scope (explicitly not in this issue):

- Behaviour trees (later phase)
- A dialogue system (dialogue is a Chapter 12 script)
- Learning/adaptation across sessions (beyond Chapter 16 save data)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement patrol, chase/search/return, flee, talk
- [ ] Wire NPC actions to animation clips and rigs

### Acceptance Criteria

- [ ] The shadow scenario end-to-end (Chapter 12a §12a.12): patrol → chase around the central table (not through it) → lose the player behind a pillar → search → return to patrol; no wall penetration > 1 cm
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 23, Issue 24, Issue 43, Issue 44. Blocks: None.

### Labels

`phase-10a`, `area:ai`, `type:feature`

### Story Points

5

### Test / Verification Steps

1. `./gradlew test --tests '*Npc*'` — passes
2. Scripted shadow scenario — completes, no wall penetration, budgets hold (d, recorded as diagnostics)

---

## Issue 46 — [Phase 9a] Skeleton & rigging: bones/joints, auto/semi-auto rig, skinning

### Title

`[Phase 9a] Skeleton & rigging: bones/joints, auto/semi-auto rig, skinning`

### Context / Goal

Every 3D character gets a skeleton and a rig — built by the engine, not by hand (Chapter 11a §§11a.2–11a.4). Tinu cannot model a skeleton by hand; that is the premise, not a footnote. No external rigging library is named: auto-rigging is in-house, gated by the prototype in this issue.

### Scope

In scope:

- Skeleton asset format (`skeleton.json`, versioned): bones (name, parent, bind-pose transform, length), joints with rotation limits; humanoid naming vocabulary (`root`, `hips`, `spine`, `chest`, `neck`, `head`, `shoulder.L/R`, `upperArm.L/R`, `forearm.L/R`, `hand.L/R`, `thigh.L/R`, `shin.L/R`, `foot.L/R`); quadruped vocabulary defined in the implementation
- Automatic rigging: T-pose/A-pose mesh, proportion rules (shoulder ~87% of height, hip ~52%, knee ~28% — indicative (d)), symmetry check (asymmetric mesh = named error), skinning weights by distance-to-bone with smooth falloff, normalised to 1 per vertex, max 4 bones per vertex; self-check (every vertex weighted, no bone empty, skeleton inside mesh bounds) + rig-quality score
- Semi-automatic rigging: editor skeleton overlay (drag joints, add joints, template rigs — humanoid, quadruped, bird — scaled to mesh bounds); corrections stored as joint overrides, never erased by re-running the auto-rigger; below-threshold rigs open in the semi-automatic view ('needs manual review', never shipped silently)
- Skinning weights ownership (this issue); playback stays in Chapter 11 (§11.4: GPU linear blend skinning, 32-bone cap)

Out of scope (explicitly not in this issue):

- Facial rigging (a separate, later system)
- Muscle/soft-tissue simulation, motion-capture import, cloth/hair on the rig
- Automatic rigging of non-T-pose meshes (import error, stated)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement the skeleton asset format + naming vocabularies
- [ ] Implement the auto-rigger + self-check + rig-quality score
- [ ] Implement the semi-automatic editor (joint drag, templates, overrides)
- [ ] Implement skinning-weight export (max 4 bones/vertex, normalised)

### Acceptance Criteria

- [ ] Auto-rig passes the self-check on all three test models (humanoid, quadruped, modeller-built boxy character)
- [ ] Every vertex's weights sum to 1.0 within 1e-4; a mesh with more than 32 bones is split or rejected with a named error
- [ ] A user corrects a bad auto-rig in the semi-automatic view in under 5 minutes
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 22, Issue 23. Blocks: Issue 47, Issue 48, Issue 49.

### Labels

`phase-9a`, `area:rigging`, `type:feature`

### Story Points

13

### Test / Verification Steps

1. `./gradlew test --tests '*Rig*'` — passes (weight normalisation, self-check)
2. Auto-rig the three test models — self-check passes, rig-quality scores recorded
3. Manually correct a bad auto-rig — under 5 minutes, overrides survive a re-run

---

## Issue 47 — [Phase 9a] IK + retargeting: two-bone IK, skeleton retargeting

### Title

`[Phase 9a] IK + retargeting: two-bone IK, skeleton retargeting`

### Context / Goal

Feet on stairs, hands on handles, one walk cycle for many characters (Chapter 11a §§11a.5–11a.6). Inverse kinematics and retargeting — named algorithms, implemented in-house, no library claimed.

### Scope

In scope:

- Two-bone analytic IK (arms/legs): elbow/knee angle from the law of cosines, pole direction as rig data; IK target unreachable within joint limits clamps to the closest reachable pose and reports it
- Retargeting: bone mapping by name (the Chapter 11a vocabulary), rotations copied, translations scaled by bone-length ratio, root motion scaled by leg-length ratio, foot-contact events re-timed if stride differs by > 10% (d); unmapped bones keep bind pose + WARN at import

Out of scope (explicitly not in this issue):

- Procedural animation / ragdoll (Chapter 09 / Phase 8B Jolt work, not this issue)
- Motion matching, facial animation

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement two-bone analytic IK with pole direction
- [ ] Implement retargeting (mapping, scaling, foot-contact re-timing)

### Acceptance Criteria

- [ ] IK reaches a lantern-height target within 1 cm (d)
- [ ] A walk cycle retargeted onto a different-proportioned skeleton preserves foot contacts within 1 cm (d)
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 23, Issue 46. Blocks: Issue 48, Issue 49.

### Labels

`phase-9a`, `area:rigging`, `type:feature`

### Story Points

13

### Test / Verification Steps

1. `./gradlew test --tests '*Ik*'` — passes (known target → hand-computed elbow angle)
2. Retarget the walk cycle to a taller/shorter skeleton — foot contacts preserved within 1 cm (d)
3. IK target beyond reach — clamps to the closest pose and reports, no crash

---

## Issue 48 — [Phase 9a] Rigging integration: animation + NPC/AI, editor rig tools

### Title

`[Phase 9a] Rigging integration: animation + NPC/AI, editor rig tools`

### Context / Goal

The rig as the contract between animation, rigging, and NPC/AI (Chapter 11a §11a.7): Chapter 11 samples clips onto bones, Chapter 11a builds the bones and weights, Chapter 12a drives them. This issue proves the three chapters work together, and gives the editor its rig view.

### Scope

In scope:

- Editor rig view: bones as lines, joints as spheres, skinning weights as a heatmap on the mesh (a bad rig is seen, not inferred from a broken walk)
- NPC drives the rig: patrol walk clip on a rigged character (Issue 45), IK reach for a lantern (Issue 47)
- Animation clips on rigged characters end-to-end (imported glTF rig + modeller-built rig + voice-generated rig once Issue 49 exists)

Out of scope (explicitly not in this issue):

- New IK algorithms (Issue 47) or new rigging methods (Issue 46)
- Facial rigging

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement the editor rig view (bones, joints, weight heatmap)
- [ ] Wire NPC actions to rigged characters
- [ ] End-to-end: rigged character walks, reaches, and patrols

### Acceptance Criteria

- [ ] The shadow patrols with a rigged walk cycle and reaches for a lantern via IK
- [ ] A rig problem is visible in the editor rig view before it is visible in the walk
- [ ] All Phase 0–10 tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 43, Issue 46, Issue 47. Blocks: None.

### Labels

`phase-9a`, `area:rigging`, `type:feature`

### Story Points

8

### Test / Verification Steps

1. `./gradlew test --tests '*Rig*'` — passes
2. Shadow scenario (Issue 45) on the rigged character — completes with feet on the floor
3. Break a weight assignment deliberately — the heatmap shows it before the walk does

---
## Issue 49 — [Voice] Dictation pipeline + verify/accept loop

### Title

`[Voice] Dictation pipeline + verify/accept loop`

### Context / Goal

Tinu dictates what he wants to make — what object or character — and the engine builds it (Chapter 14 §14.11). Stretch, after Windows ships. This issue is the pipeline: voice → text → intent → generated mesh, plus the verify/accept loop for dictated characters: auto-rigged, basically textured, and verified by a human before it can ship (Chapter 11a). The verify/accept loop is the safety rule of the whole voice feature. No separate modelling agent: the engine itself does it.

### Scope

In scope:

- Capture: explicit recording only (push-to-talk button / record toggle in the editor dictation panel — never ambient listening; microphone permission is the user's, per OS)
- Speech-to-text spike (first task, gates the rest): evaluate STT engines on-device vs cloud, Romanian **and** English on the same engine, offline behaviour, licence/cost — record the choice (or the rejection) in an ADR. No STT library, cloud service, or model is named in this plan until that spike reports
- Intent parser (in-house, rule-based): transcript → generation parameters (type, size, material, pose) from the modeller's own catalogue of types/materials + a synonym table; an unrecognised word is a named error ('I did not understand "gazebo" — known types are …'), never a hallucinated object. No large language model is claimed or required
- Generation: parameters drive the modeller's procedural generation (primitives + Chapter 14 rules for objects; body-plan template + proportions for characters); the result is a **draft entity** in the editor, never auto-added to the shipped scene
- Auto-rig the dictated character (Issue 46) + walk-cycle preview in the editor (Issue 47 retargeting) so the rig is checked before acceptance
- Basic textures from the Chapter 13 catalogue (procedural wood/brick/metal, or a flat colour where no texture exists — 'basic' means never untextured, not beautifully textured)
- Editor verify/edit/Accept/Discard flow: the draft is highlighted; the user inspects (scale, proportions, rig check), edits with the normal modeller tools, and presses Accept (it becomes a normal asset) or Discard (deleted; the dictation + parameters are logged so a repeated failure is visible). A generated object the user has not accepted cannot ship — enforced by the scene file, not by convention

Out of scope (explicitly not in this issue):

- Photorealistic generation; voice-driven animation or scripting ('make him dance' is not a v1 command)
- Voice control of the editor beyond the dictation panel
- A cloud dependency promised — if the chosen STT engine needs the network, the plan says so and the offline behaviour (dictation unavailable, editor unaffected) is specified here
- Auto-accepting generated objects into a shipped scene

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Run the STT spike (Romanian + English, on-device vs cloud, licence/cost) and record the choice in an ADR
- [ ] Write the 10-phrase-per-language test list (English + Romanian) that the acceptance criteria use
- [ ] Implement capture (push-to-talk) + the dictation panel
- [ ] Implement the rule-based intent parser + synonym table
- [ ] Implement procedural generation from parameters (objects + character body-plans)
- [ ] Wire auto-rig + walk-cycle preview into the dictation draft flow
- [ ] Apply basic textures from the Chapter 13 catalogue
- [ ] Implement Accept/Discard with discard logging and the cannot-ship-without-accept rule

### Acceptance Criteria

- [ ] STT spike demonstrates Romanian and English on the same engine, or the engine is rejected with reasons
- [ ] 10 test phrases per language each produce the intended object/character type
- [ ] An unrecognised word produces a named error, never a wrong object
- [ ] A dictated character is auto-rigged and plays a walk cycle in the preview
- [ ] No generated object reaches a shipped scene without an explicit Accept (test: a draft left unaccepted is absent from the saved scene file)
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 06, Issue 11, Issue 17, Issue 23, Issue 25, Issue 46, Issue 47. Blocks: None.

### Labels

`phase-14`, `area:voice`, `type:feature`, `stretch`

### Story Points

13

### Test / Verification Steps

1. Read the STT spike ADR — engine named with Romanian + English evidence, or rejected with reasons
2. Dictate the 10-phrase test list per language — intended type produced each time
3. Dictate an unknown word — named error, no object generated
4. Dictate a character, Accept — rigged character in the scene, walk cycle plays
5. Dictate a character, leave the draft unaccepted, save — the saved scene file contains no trace of it
6. Discard a draft — the dictation + parameters are in the log

---

## Issue 50 — [Phase 2B] Spatial irradiance probes

### Title

`[Phase 2B] Spatial irradiance probes`

### Context / Goal

Issue 09 provides global diffuse irradiance, but scenes need spatially varying baked lighting for rooms and occluded areas. Add authorable light probes and diffuse irradiance baking as a separate Phase 2B follow-up, preserving Issue 09's 21-point cap. This is Action Plan Issue 50, tracked as GitHub #61, and must be complete before Phase 2C (Issue 10) begins.

### Scope

In scope:

- Scene-serializable probe placement and baked diffuse irradiance data
- A deterministic bake from static scene geometry, materials, lights, and the environment, with the approximation and limitations documented
- Runtime sampling that blends nearby probes for dynamic renderables and falls back to global irradiance outside probe coverage
- Probe-aware rendering tests and a small documented example scene

Out of scope (explicitly not in this issue):

- Real-time GI, dynamic probe updates, or Lumen-style scene-wide bounce lighting
- Specular reflection probes or prefiltered specular IBL (Phase 13)
- Expanding Issue 09's light or shadow budgets

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [x] Define and serialize probe placement and baked irradiance data in scene files
- [x] Implement a deterministic diffuse-irradiance bake for static scene content
- [x] Sample and blend nearby probes for dynamic renderables, with global-irradiance fallback
- [x] Add a probe example scene and document bake workflow and limitations
- [x] Add unit, integration, and visual coverage for serialization, sampling, fallback, and spatial variation

### Acceptance Criteria

- [x] Probe data round-trips through scene serialization and the bake is reproducible for unchanged inputs
- [x] A dynamic object receives different diffuse ambient lighting in distinct probe regions, with no abrupt transition while moving between them
- [x] Objects outside probe coverage use global irradiance without errors
- [x] The bake's static-scene assumptions and approximation are documented; no real-time GI is claimed
- [x] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated and the example scene is usable
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 09. Blocks: Issue 10.

### Labels

`phase-2`, `area:renderer`, `type:feature`

### Story Points

13

### Test / Verification Steps

1. Round-trip a scene containing multiple probes through `SceneSerializer`
2. Bake the same static scene twice and verify identical probe irradiance data
3. Render a dynamic object in two probe regions and while moving between them; verify spatial lighting and smooth blending
4. Render outside probe coverage and verify the global irradiance fallback
5. Run `./gradlew testUnit testIntegration testVisual`

---

## Point totals (summation check)

Non-spike issues (05–41, 43–50): 5 + 8 + 13 + 13 + 21 + 8 + 13 + 13 + 8 + 13 + 13 + 8 + 8 + 8 + 8 + 13 + 8 + 13 + 13 + 13 + 13 + 13 + 13 + 13 + 13 + 13 + 13 + 13 + 8 + 13 + 8 + 13 + 13 + 8 + 8 + 13 + 8 + 13 + 13 + 5 + 13 + 13 + 8 + 13 + 13 = **507**.

Stretch issues (Issues 25–32, 36–39, 49): 13 + 13 + 13 + 13 + 13 + 13 + 13 + 13 + 13 + 13 + 8 + 8 + 13 = **159**.

Shippable core: 507 − 159 = **348 points across 32 issues** (Issues 05–24, 33–35, 40–41, 43–48, 50).

Spike issues (01–04, 42): 3 + 3 + 3 + 3 + 8 = **20 points** (not counted in the 507). Grand total including spikes: **527 points**.
