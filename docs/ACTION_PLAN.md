# Action Plan — Gradle-opengl-triangle → Game Engine (GitHub issues)

> Merged from `action-plan-draft.md` (28 tasks) after the independent critical review of 29 November 2026 (full review: `ENGINE_PLAN_REVIEW.md`, §10). Every issue below contains all ten fields of the §10.1 template, in order — Title, Context / Goal, Scope, Tasks / Checklist, Acceptance Criteria, Definition of Done, Dependencies, Labels, Story Points, Test / Verification Steps — so each entry maps 1:1 to one GitHub Issue: copy the title line as the issue title and the body as the issue body.
>
> **Work in order. Do not start an issue whose dependencies are not green. No issue may depend on a later-numbered issue** (checked below).
>
> **Counts (verified by summation — see 'Point totals' at the end): 43 issues = 4 spike issues (S1–S4, Issues 01–04) + 39 feature/chore issues (Issues 05–43). The 39 feature issues total 442 story points. The shippable core is 296 points across 27 issues; stretch is 146 points across 12 issues.**
>
> **Correction to the review's arithmetic (flagged, not silently edited):** review §10.5 states the shippable core as '301 points' and stretch as '141 points'. Recomputing from the review's own per-issue table gives stretch 13×3 (modeller 16–18) + 13×2 (weather 21a–b) + 13×2 (terrain 22a–b) + 13 (vegetation 23) + 13+13+8+8 (Android 27a–d) = **146**, so the core is 442 − 146 = **296**, not 301. The per-issue points below are the review's, unchanged; only the derived core/stretch totals are corrected. Do not silently edit a point value (review §10.5).
>
> The engine-plan total (45,000–55,000 words) does not include this file. `ENGINE_PLAN.md` is 54,619 words (wc -w).

## Issue map

| Issue | Review ref | Title (short) | Points | Labels |
|---|---|---|---|---|
| 01 | S1 | [Spike] LuaJ 3.0.2: debug-hook sandbox, Lua 5.2 limits, luajava exclusion | 3 | `phase-10`, `area:scripting`, `type:spike` |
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
| 17 | 10 | [Phase 7] UI system: immediate-mode widgets, screens, HUD, fonts, theme | 13 | `phase-7`, `area:ui`, `type:feature`, `needs-spike` |
| 18 | 19a | [Cameras] (a) First/third-person, free, director | 8 | `phase-14`, `area:cameras`, `type:feature` |
| 19 | 19b | [Cameras] (b) Isometric, top-down, cutaway, click-to-move | 13 | `phase-14`, `area:cameras`, `type:feature` |
| 20 | 11 | [Phase 8A] Physics: custom rigid bodies, colliders, character controller, fixed timestep | 13 | `phase-8`, `area:physics`, `type:feature`, `needs-spike` |
| 21 | 12 | [Phase 8B] Particles: GPU-instanced emitters, forces, collision, LOD, visual editor | 13 | `phase-8`, `area:particles`, `type:feature` |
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
| 34 | 25a | [Phase 13a] Profiler overlay + budgets | 8 | `phase-13`, `area:profiling-ci`, `type:feature` |
| 35 | 25b | [Phase 13b] CI matrix + release checklist | 8 | `phase-13`, `area:profiling-ci`, `type:chore` |
| 36 | 26 | [Phase 14] Publishing: Windows desktop package (ZIP + MSI, no Java required) | 8 | `phase-14`, `area:publishing`, `type:feature` |
| 37 | 27a | [Android] (a) GLES backend + #version 300 es shaders | 13 | `phase-14`, `area:publishing`, `type:feature`, `stretch`, `needs-spike` |
| 38 | 27b | [Android] (b) Module, Activity, lifecycle, GPU re-upload | 13 | `phase-14`, `area:publishing`, `type:feature`, `stretch` |
| 39 | 27c | [Android] (c) Touch input layer | 8 | `phase-14`, `area:publishing`, `type:feature`, `stretch` |
| 40 | 27d | [Android] (d) AAB packaging + Play listing + closed testing | 8 | `phase-14`, `area:publishing`, `type:feature`, `stretch` |
| 41 | 20a | [Fidelity] (a) Harness + reference scene + UE5 reference | 13 | `phase-14`, `area:fidelity`, `type:chore`, `needs-spike` |
| 42 | 20b | [Fidelity] (b) First measurement + gap report | 8 | `phase-14`, `area:fidelity`, `type:docs` |
| 43 | 28 | [Phase 15] iOS decision: spike a triangle on a real device, then decide | 8 | `phase-15`, `area:publishing`, `type:spike` |

**Splits (review §10.5):** 06→3 (Issues 11–13), 15→2 (Issues 07, 22), 19→2 (Issues 18–19), 20→2 (Issues 41–42), 21→2 (Issues 28–29), 22→2 (Issues 30–31), 25→2 (Issues 34–35), 27→4 (Issues 37–40). 28 tasks → 39 feature issues. **Spikes first:** Issues 01–04 (LuaJ, jolt-jni, RenderBackend, imgui-java), 3 points each, 12 points total — *not* counted in the 442 (they are spikes, not feature work; if counted, the grand total is 454).

**Labels — fixed taxonomy (review §10.4):** one `phase-N` label, one (occasionally two) `area:*` label, one `type:*` label, plus `stretch` where applicable and `needs-spike` where the issue depends on a spike. `blocked` is applied only while a dependency is open — do not pre-label.

---

## Issue 01 — [Spike] LuaJ 3.0.2: debug-hook sandbox, Lua 5.2 limits, luajava exclusion

### Title

`[Spike] LuaJ 3.0.2: debug-hook sandbox, Lua 5.2 limits, luajava exclusion`

### Context / Goal

LuaJ is the plan's scripting choice (Chapter 12) but was adopted with no version. LuaJ 3.0.2 (March 2019) implements Lua 5.2 only, so the sandbox design must be proved against the real library before any game logic depends on it.

### Scope

In scope:

- Prove or disprove that LuaJ 3.0.2 exposes a usable debug hook for an instruction limit (100,000 instructions)
- Confirm Lua 5.2 limits (no `//`, no bitwise operators, no `goto`) and their impact on the Script API
- Confirm `luajava` can be excluded from the sandbox

Out of scope (explicitly not in this issue):

- Adopting LuaJ as the scripting language
- Any game script or Script API code

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Add `org.luaj:luaj-jse:3.0.2` to a spike branch and run a minimal Lua script
- [ ] Attempt an instruction-limit via the debug hook; record success or failure with code
- [ ] Attempt to load `luajava` from inside the sandbox; record whether exclusion holds
- [ ] Record the verdict in `docs/decisions/0009-scripting.md` (adopt LuaJ, or re-estimate Issue 24 from scratch)

### Acceptance Criteria

- [ ] Spike verdict is written down with evidence (code + output), not asserted
- [ ] If the debug hook does not exist, the instruction-limit claim is deleted from Chapter 12, not kept

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: None. Blocks: Issue 24 (Scripting).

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

- Resolve `com.github.stephengold:jolt-jni-*` (desktop e.g. 8.0.0) and its per-platform native artifacts
- Prove SnapLoader-based loading on the development machine
- Run a minimal scene (one falling box on a plane)

Out of scope (explicitly not in this issue):

- Building the custom solver (Issue 20)
- Adopting Jolt as the physics engine

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Add the jolt-jni dependency (desktop artifact) on a spike branch
- [ ] Load natives via SnapLoader; record the setup steps
- [ ] Simulate one box falling onto a plane; record the result
- [ ] Record the verdict + Libbulletjme comparison in ADR 0008

### Acceptance Criteria

- [ ] jolt-jni loads and simulates, or the failure is documented with the reason
- [ ] Setup steps are recorded so Issue 20 can follow them

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: None. Blocks: Issue 20 (Physics).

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

- [ ] Draft `RenderBackend` in `core/render/` on a spike branch
- [ ] Compile one shader pair through both version paths (or document why one path cannot be tested yet)
- [ ] Record the interface decision in `docs/decisions/` and Chapter 03 §3.1a

### Acceptance Criteria

- [ ] The interface exists as code, not prose, and the shader-version split is isolated in it
- [ ] Chapter 03 §3.1a describes the interface as specified, not asserted

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: None. Blocks: Issue 08 (Rendering 2A), Issue 37 (Android GLES backend).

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

Chapter 08 proposes building a full immediate-mode widget set in-house without evaluating imgui-java (a Java Dear ImGui binding on LWJGL). This spike evaluates it first (review S-3).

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

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: None. Blocks: Issue 17 (UI system).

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

Make the existing triangle project trustworthy and ready to grow, without adding any game feature (Chapter 01). The README is stale (LWJGL 2.9.3) and the test/logging/config foundations are missing.

### Scope

In scope:

- Rewritten `README.md` (Java 21, Gradle 9.9.3, LWJGL 3.4.1, OpenGL 3.3 core from Phase 2; build/run/test instructions)
- Tests organised as unit / integration / smoke / visual with `TestGlContext` and `docs/testing.md`
- Logging (SLF4J + Logback — version pinned in ADR 0001) replacing `System.out.println`; GPU resource-leak tracker
- `core.Config` + `config/engine.json` + `config/user-settings.json`; JSON library + version pinned in ADR 0002 (Jackson or Gson)
- `docs/architecture.md`, `docs/lifecycle.md`, ADRs 0001–0003 (including the threading/allocation model and LWJGL module list, Chapter 00 §0.2.3; reference hardware named in `docs/reference-hardware.md`)

Out of scope (explicitly not in this issue):

- Any game feature
- Choosing the scripting or physics library

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Rewrite `README.md` with the verified starting point (record commit hash + date in §0.2)
- [ ] Tag and organise tests (unit / integration / smoke / visual); add `TestGlContext` helper
- [ ] Add SLF4J + Logback (version in ADR 0001); remove `System.out.println` from `src/main`
- [ ] Add `core.Config`, `config/engine.json`, `config/user-settings.json` (corrupt file falls back to defaults with WARN)
- [ ] Write `docs/architecture.md`, `docs/lifecycle.md`, ADRs 0001–0003

### Acceptance Criteria

- [ ] A stranger reaches a running triangle from a clean checkout in < 15 minutes following only the README
- [ ] `./gradlew test` passes; unit layer runs in < 5 s; golden tests pass within the documented tolerance (tolerance is a placeholder to calibrate on the CI runner, H38)
- [ ] Clean exit logs zero leaked GPU resources; corrupt settings file falls back to defaults, no crash
- [ ] CI green

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: None. Blocks: Issue 06.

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

Blocked by: Issue 05. Blocks: Issue 07, Issue 08, Issue 14, Issue 15, Issue 20, Issue 23, Issue 24, Issue 33.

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
- Texture compression (owned here, applied at packaging — Issue 36)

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
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 06. Blocks: Issue 22, Issue 23, Issue 24, Issue 25, Issue 27, Issue 30, Issue 32, Issue 36.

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
- PBR material model (metallic-roughness, Cook-Torrance GGX, `#version 330 core`), material JSON format, sRGB-correct texture upload, missing texture = magenta checkerboard + WARN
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

Blocked by: Issue 03 (RenderBackend spike), Issue 06. Blocks: Issue 09, Issue 14, Issue 18, Issue 20, Issue 21, Issue 23, Issue 28, Issue 30, Issue 32, Issue 34, Issue 37.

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

Light the scene: analytic lights, shadow mapping, fog, procedural sky, and image-based lighting (Chapter 03, sub-phase 2B). At the 21 cap — if IBL is split out (recommended, H36), this becomes 13 and IBL becomes a new 8-point issue; do not let it grow past 21.

### Scope

In scope:

- `Light` component (directional / point / spot, colour in linear RGB, shaped falloff `1/(1+d²)` — not physical inverse-square); enforced budget (1 shadowed directional + 4 shadowed point/spot + 16 total), over-budget is a load error in the editor
- Shadow mapping (directional ortho fitted to frustum, PCF 3×3, polygon offset + normal bias); spot shadow maps; point lights documented as non-shadowing in Phase 2
- Exponential height fog, procedural gradient sky + sun disc, split-sum IBL (sub-phase 2B-ii: irradiance + prefiltered specular + BRDF LUT, own acceptance test)
- Frustum culling, front-to-back opaque sorting, draw-call budget ≤ 200 at 1080p (budget is (d) until the reference hardware exists)

Out of scope (explicitly not in this issue):

- Point-light cube shadows as a budgeted feature (cut)
- HDR→LDR fallback (deleted as dead code)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement `Light` component and the enforced light budget
- [ ] Implement directional + spot shadow mapping
- [ ] Implement fog, procedural sky + sun disc
- [ ] Implement split-sum IBL as sub-phase 2B-ii with its own acceptance test

### Acceptance Criteria

- [ ] Shadow acne / peter-panning / shimmer checked on the dedicated test objects
- [ ] Reference scene renders; fidelity numbers are first measured and recorded as diagnostics (no pass threshold until the first measurement, Chapter 20)
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 08. Blocks: Issue 10, Issue 28, Issue 41.

### Labels

`phase-2`, `area:renderer`, `type:feature`

### Story Points

21

### Test / Verification Steps

1. `./gradlew test --tests '*Light*'` — passes
2. Render the reference scene — shadows, fog and sky visible, no acne/peter-panning
3. Load an over-budget scene in the editor — load error, not a silent cut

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
- Reference scene `assets/scenes/reference-pbr.scene.json` (PBR sphere row, steel cube, red plastic sphere, emissive lantern, fixed camera) as the fidelity baseline

Out of scope (explicitly not in this issue):

- Lighting/shadows (Issue 09)
- The fidelity comparison itself (Issue 41)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement the HDR post chain with independently toggleable effects
- [ ] Implement `SpriteRenderer` and SDF `TextRenderer`
- [ ] Add `assets/scenes/reference-pbr.scene.json`

### Acceptance Criteria

- [ ] Text 'Școala înțeleaptă' renders crisply in a golden test; post effects toggle independently
- [ ] Reference scene ≥ 60 fps at 1080p/High on reference hardware (or the overrun is a named issue; the fps figure is (d) until the reference hardware exists)
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 09. Blocks: Issue 11, Issue 16, Issue 28, Issue 41.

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

Build levels visually in the same application (`--editor`). Split of Task 06 (was 6–8 weeks, >21). This issue builds UI-minimal first (button, slider, label, panel, text field — M-3), then the editor shell on it; the full Chapter 08 system stays in Issue 17.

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

- [ ] Implement `ui-minimal` (button, slider, label, panel, text field)
- [ ] Implement the five-region editor layout
- [ ] Implement the editor camera, picking, multi-select and outliner

### Acceptance Criteria

- [ ] Editor opens with the five regions; a scene loads and renders in the viewport
- [ ] Outliner search/reparent works; no crash on empty scene
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 06, Issue 10. Blocks: Issue 12, Issue 18, Issue 25, Issue 30.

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

- [ ] Implement the details panel
- [ ] Implement the content browser with Reimport
- [ ] Implement gizmos with axis constraints and snapping
- [ ] Implement `EditorCommand` + `UndoStack`, dirty flag and autosave

### Acceptance Criteria

- [ ] Undo/redo covers every mutation; no crash on delete-selected, undo-delete, self-reparent
- [ ] A thumbnail write does not trigger a re-import loop
- [ ] All previous tests still pass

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

- [ ] Implement Play/Pause/Stop with an in-memory snapshot
- [ ] Implement Stop restoring the scene file byte-identically
- [ ] Document the Phase 3 Play scope in the editor help/tooltips

### Acceptance Criteria

- [ ] Play → Stop restores the scene file byte-identically
- [ ] No crash on empty-scene Play or double Play
- [ ] A first-time user builds a lit room (floor, walls, light, PlayerStart) and saves it in < 10 minutes using only tooltips (preview scope: no walking yet)
- [ ] All previous tests still pass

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

3D positional sound, streamed music with cross-fades, and a five-bus mixer the player can control (Chapter 05). Assumes the OpenAL spike is trivial (LWJGL module list in Issue 05).

### Scope

In scope:

- Package `audio`: `AudioManager` (device/context, one dedicated audio thread, decode off main thread), `AudioClip`, `AudioSource` component (volume, pitch, loop, spatial, min/max distance, rolloff)
- Buses MASTER / MUSIC / SFX / AMBIENT / VOICE with hierarchy, 50 ms fades, ducking (voice ducks music to 60%), 32-source limit (a design decision; no OpenAL Soft default asserted) with quietest/farthest stealing
- Inverse-distance-clamped 3D sound, Doppler (configurable), EFX reverb presets per scene (`hall` / `corridor` / `outdoor` / `none`, disabled with WARN if EFX unavailable)
- Music streaming (OGG, double-buffered, sample-accurate loop points), cross-fade `playMusic(clip, fade)`, playlists; WAV + OGG import, stereo positional downmixed to mono with WARN
- Audio settings in `user-settings.json` + Test-sound buttons (named reference clip); null-device fallback (game plays silently, WARN, no crash)

Out of scope (explicitly not in this issue):

- HRTF (deleted as a Phase 4 feature; OpenAL Soft HRTF via `ALC_HRTF_SOFT` is a spike-only investigation)
- Android audio backend (second backend, decided by spike before the Android port — Issue 37)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement `audio` package (`AudioManager`, `AudioClip`, `AudioSource`)
- [ ] Implement the five-bus mixer with ducking and source stealing
- [ ] Implement 3D sound, Doppler and EFX reverb presets
- [ ] Implement music streaming, cross-fades and playlists
- [ ] Implement audio settings + null-device fallback

### Acceptance Criteria

- [ ] *Lantern Hall* soundscape works (footsteps, lantern hum, door creak, shadow drone, menu/game music cross-fade, win sting, collect chime with rising pitch)
- [ ] Volume law (slider 50% → 0.25 linear), distance curve, and loop continuity tested; game runs with no audio device
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 06, Issue 08. Blocks: Issue 17, Issue 24, Issue 28.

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
- Remapping UI (click-to-rebind, conflict dialog Swap/Replace/Cancel, Escape cancels and is never bindable), profiles Default / Left-handed (a saved remap) / Accessible + custom profiles
- Focus/capture rules, hot-plug toasts, physical-key (not character) bindings for AZERTY correctness; rumble one-call API `rumble(strength, seconds)`

Out of scope (explicitly not in this issue):

- Gamepad button mapping table for PlayStation-style controllers is documented in the implementation (binding JSON uses `"button": "A"` with the mapping table)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement `InputManager`, `ActionMap`, `InputBinding` and the default map
- [ ] Implement dead zones, response curves and per-device calibration
- [ ] Implement remapping UI with conflict dialog and profiles
- [ ] Implement focus/capture rules, hot-plug handling and rumble

### Acceptance Criteria

- [ ] Full *Lantern Hall* action set playable on keyboard/mouse and standard gamepad; remap changes the HUD prompt
- [ ] Injected stick offset 0.12 is cancelled by calibration; unplug mid-game falls back to keyboard without a crash
- [ ] Press+release in one frame is not lost (test covers it)
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 06. Blocks: Issue 17, Issue 18, Issue 20, Issue 33, Issue 38.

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

- [ ] Implement `VideoSettings` and persistence
- [ ] Implement the 15-second revert dialog with backup file
- [ ] Implement the first-run benchmark on the reference scene
- [ ] Implement settings validation and migration

### Acceptance Criteria

- [ ] Weak-laptop story (Chapter 07 §7.8) works end to end on real hardware; settings persist across restarts; corrupt settings file starts with defaults + WARN
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 08, Issue 10. Blocks: Issue 17.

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

Main menu, pause, settings (Video/Audio/Controls/Language), HUD, win/lose screens — all from one widget set (Chapter 08). Only after the imgui-java spike; if built fully in-house with the full widget catalogue this is >21 and must be split (widgets 8 + screens/HUD 8). Highest-uncertainty 13 in the list.

### Scope

In scope:

- Package `ui`: immediate-mode widgets (label, button, toggle, slider, dropdown, text field, window/panel, tabs, progress bar, image) with stable string ids, anchoring, logical-pixel + content-scale DPI handling — or imgui-java per ADR 0007, with the widget catalogue cut to the six widgets the menus need if in-house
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

Blocked by: Issue 04 (imgui-java spike), Issue 08, Issue 14, Issue 15, Issue 16. Blocks: Issue 33.

### Labels

`phase-7`, `area:ui`, `type:feature`, `needs-spike`

### Story Points

13

### Test / Verification Steps

1. `./gradlew test --tests '*Ui*'` — passes
2. Complete menu → game → pause → settings → resume → win keyboard-only, then gamepad-only
3. Check golden screenshots at 720p and 1080p

---

## Issue 18 — [Cameras] (a) First/third-person, free, director

### Title

`[Cameras] (a) First/third-person, free, director`

### Context / Goal

First-person is the game's default view and is needed to play the game at M5, not as an M10 garnish (review §6.2 item 6; Chapter 15). Moved earlier — right after input.

### Scope

In scope:

- `CameraMode` (FIRST_PERSON / THIRD_PERSON / FREE) on the camera component + `CameraDirector` (controller swap, 0.8 s eased transitions with input ignored for movement mid-blend, fallback to FREE if the target is destroyed, Lua `Camera.setMode`)
- First-person: perspective, eye height 1.6 m, yaw/pitch ±89° clamp, no camera smoothing, optional head bob (off by default), interaction raycast from screen centre
- Third-person (behind/above + shoulder offset + wall pull-in, min 0.5 m), free (editor/spectator)
- Clarify Chapter 03 §3.2.1: exactly one camera may have `isMain = true`; any number of `isMain=false` cameras may exist; the director chooses between them

Out of scope (explicitly not in this issue):

- Isometric / top-down (Issue 19)
- Viewmodel ('hands holding a lantern' — deleted unless a task owns it)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement `CameraMode` and `CameraDirector`
- [ ] Implement the first-person controller
- [ ] Implement third-person and free modes
- [ ] Document the `isMain` clarification

### Acceptance Criteria

- [ ] *Lantern Hall* completes in first-person (scripted playthrough), with the same level, scripts and assets as isometric
- [ ] Mode switch never crashes or loses the player
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 06, Issue 08, Issue 15. Blocks: Issue 19.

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

Isometric and top-down as first-class modes for the same level (Chapter 15). Includes grid A* if click-to-move is to work — if A* is deferred, this drops to 8.

### Scope

In scope:

- Isometric: orthographic projection, yaw 45°, pitch 35.264° (true iso) with a 2:1 dimetric option (elevation 26.565°, not 30°), ortho size 4–30 m (wheel, centred on cursor ground point), 90° Q/E rotation steps, WASD pan with 1 m dead-zone follow + look-ahead
- Click-to-move with grid A* (straight-line + wall-slide was cut) and click-to-interact (orthographic ray construction), HUD prompt switching
- Top-down (orthographic, 90° pitch); cutaway tools (ROOF tag fade — Chapter 09 layer 6, camera-side wall fade to 30%, X-ray toggle in editor)

Out of scope (explicitly not in this issue):

- Click-to-move without A*
- A viewmodel

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement isometric and top-down modes
- [ ] Implement click-to-move with grid A* and click-to-interact
- [ ] Implement cutaway tools (ROOF tag, wall fade, X-ray)

### Acceptance Criteria

- [ ] *Lantern Hall* completes in isometric (scripted playthrough), with the same level, scripts and assets as first-person
- [ ] Isometric projection test (three faces equally foreshortened within 1%) passes
- [ ] Mode switch never crashes or loses the player; all previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 18, Issue 11. Blocks: None.

### Labels

`phase-14`, `area:cameras`, `type:feature`

### Story Points

13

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

- ADR 0008 (build-vs-buy: custom first; jolt-jni by Stephen Gold as the gated long-term 3D target; JBullet rejected — dead since 2010; dyn4j deleted unless a 2D mode is planned)
- `PhysicsWorld` interface (`BodyDef`, `Box/Sphere/Capsule/PlaneShape`, `CollisionEvent`, `RaycastHit`), custom solver: sweep-and-prune broadphase, sequential impulses + Baumgarte, Coulomb friction, restitution ≤ 0.9, sleeping, fixed 60 Hz accumulator + render interpolation, determinism rules
- Capsule–capsule and capsule–box narrowphase specified (a capsule is not just 'a swept sphere')
- Layers/masks (32 layers, `config/physics-layers.json`, editor matrix, WARN for a body colliding with nothing; layer 6 ROOF is a cutaway tag, not a collision layer); fixed + hinge joints (minimal); kill plane y = −50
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

Blocked by: Issue 02 (jolt-jni spike), Issue 06, Issue 15. Blocks: Issue 21.

### Labels

`phase-8`, `area:physics`, `type:feature`, `needs-spike`

### Story Points

13

### Test / Verification Steps

1. `./gradlew test --tests '*Physics*'` — passes
2. Scripted walk of *Lantern Hall* — completes, no penetration > 1 cm
3. Run the determinism test twice — identical hashes

---

## Issue 21 — [Phase 8B] Particles: GPU-instanced emitters, forces, collision, LOD, visual editor

### Title

`[Phase 8B] Particles: GPU-instanced emitters, forces, collision, LOD, visual editor`

### Context / Goal

Fire, smoke, sparks, dust, and lantern glow at 60 fps, editable visually (Chapter 10). No weather-wind dependency — wind comes from the `WindProvider` interface in `core` (default zero until weather exists).

### Scope

In scope:

- `ParticleSystem` / `ParticleEmitter` / `ParticleEffect` (JSON, modules: emission shape, velocity, lifetime, size/colour curves, forces, collision, rotation, sub-emitters, trails); struct-of-arrays + pooling; CPU-simulation + instanced-render backend first, transform-feedback backend as the upgrade; compute shaders deferred (need OpenGL 4.3)
- Rendering: camera-facing quads, flipbook UVs, radix-sort back-to-front for transparent (key: distance quantised to 1 cm buckets; skipped for additive), soft particles (depth fade), overdraw budget (≤ 30% screen additive at 1080p)
- Forces (gravity, drag, wind via `WindProvider`, curl-noise turbulence, attractors), collision modes (none / ground plane / physics world — physics-world mode capped to a named particle count)
- LOD bands as per-effect defaults (FULL < 15 m, REDUCED 15–40 m, OFF > 40 m/off-screen)
- Visual particle editor; the five *Lantern Hall* effects (flame, dust motes, collect burst, rain splash, shadow dissolve)

Out of scope (explicitly not in this issue):

- Weather wind as a dependency (de-cycled)
- Compute-shader particles

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement `ParticleSystem`/`ParticleEmitter`/`ParticleEffect` and the CPU backend
- [ ] Implement rendering, sorting and LOD (per-effect defaults)
- [ ] Implement forces and collision modes with the physics-world cap
- [ ] Implement the visual particle editor and the five *Lantern Hall* effects

### Acceptance Criteria

- [ ] 1,000 particles ≤ 0.5 ms sim + 0.5 ms render (budgets are (d) until the reference hardware exists)
- [ ] Live count within 10% of rate × mean lifetime over 5 s; a new fire effect can be created in the editor in < 5 minutes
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

13

### Test / Verification Steps

1. `./gradlew test --tests '*Particle*'` — passes
2. Spawn 1,000 particles — sim/render timings recorded
3. Create a new fire effect in the editor in < 5 minutes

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

Blocked by: Issue 07. Blocks: Issue 23, Issue 25, Issue 27, Issue 30, Issue 32, Issue 36.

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

- Two-bone leg IK (CUT — it was gated on terrain, which lands after animation)
- Retargeting, motion matching (later phases)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement keyframe curves, clip JSON and the full property-path list
- [ ] Implement skeletal animation and GPU skinning (≤ 32 bones)
- [ ] Implement blend trees and the timeline player
- [ ] Replace the placeholder walk cycle with an imported glTF cycle

### Acceptance Criteria

- [ ] Shadow patrols with a walk cycle (no foot sliding after stride tuning); door opens to −90° in 1.2 s with its audio event; lanterns swing with per-lantern phase offsets
- [ ] Timeline scrubbed to the same time twice gives identical poses
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 06, Issue 08, Issue 22. Blocks: Issue 24.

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

Level logic in small hot-reloadable scripts; a bad script can never crash the engine (Chapter 12). Only after the LuaJ spike passes — if the spike fails, re-estimate from scratch, do not keep 13 points.

### Scope

In scope:

- ADR 0009 (Lua via LuaJ 3.0.2, Lua 5.2 only; Java/JavaScript/Kotlin rejected as scripting languages; visual scripting later, compiling to Lua)
- `Script` component + `ScriptingSystem` (lifecycle `onStart`/`onUpdate`/`onInteract`/`onTriggerEnter`, fixed frame order after input, before physics); Script API v1 (`self`, `Game.setFlag`/`Game.getFlag` — generalised, lantern counting stays in `game.lua` — `Audio`, `Particles`, `Input` read-only, `Scene`, `Log`, `Time`, `Math`), argument validation with Lua errors + 'did you mean' hints
- Hot reload (file watcher; state preserved for plain data fields — tables/functions/coroutines stated in the implementation; compile failure keeps the old script running with file/line/column in the editor console)
- Sandbox (no `os`/`io`/arbitrary `require`/reflection/filesystem/network; `luajava` excluded; instruction limit only if the spike proved the debug hook; budgets 1 ms/script, 5 ms total, 1,000-key `self` cap are (d) placeholders)
- *Lantern Hall* rules as Lua: `lantern.lua`, `door.lua`, `shadow.lua`, `exit.lua`, `game.lua`; scripting guide with one example per API function (owned here)

Out of scope (explicitly not in this issue):

- Visual scripting in this issue
- A Lua version beyond 5.2 (LuaJ 3.0.2 is Lua 5.2 only)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Write ADR 0009
- [ ] Implement `Script` component, `ScriptingSystem` and Script API v1
- [ ] Implement hot reload and the sandbox (with `luajava` excluded)
- [ ] Implement the *Lantern Hall* Lua rules and the scripting guide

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

Blocked by: Issue 01 (LuaJ spike), Issue 06, Issue 14, Issue 21. Blocks: Issue 22.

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

A beginner can draw a rectangle and push/pull it into a box, with SketchUp-like inference, in minutes (Chapter 14, 14A only as a stretch goal). Stretch until the game ships (§6.3).

### Scope

In scope:

- Modeller mode in the editor (shared viewport, undo stack, asset database); native format `assets/models/<name>.model.json`
- Tools: Select, Line (auto-face on closed coplanar loop), Rectangle, Circle, Arc, Push/Pull (drag or type distance, push-through cuts holes — the geometry engine / B-rep kernel / CSG library is named by spike before this sub-phase starts), Move (arrow-key axis lock), Rotate, Scale, Eraser, Tape Measure
- Inference (endpoint/midpoint/face-centre/on-face/on-edge/parallel/perpendicular/intersection, coloured lines + dots + tooltips, Shift-lock), length/angle snapping, Measurements box (VCB), status-bar text for every tool
- Navigation: middle-drag orbit, Shift+middle-drag pan, wheel zoom toward cursor, Shift+Z zoom extents, origin axes + 1 m grid; axis colours in the engine's Y-up convention (X red, Y green up, Z blue)

Out of scope (explicitly not in this issue):

- 14B/14C (Issues 26–27)
- A B-rep kernel chosen without a spike

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Name the geometry engine (B-rep/CSG) by spike; record it
- [ ] Implement the modeller mode and the drawing tools
- [ ] Implement inference, snapping and the Measurements box
- [ ] Implement modeller navigation

### Acceptance Criteria

- [ ] House test (Chapter 14 §14.9) attempted at this stage: floor + walls + roof shape buildable; every tool shows status-bar text; no tool works without inference feedback
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 11, Issue 22. Blocks: Issue 26.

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

A texture painted in the modeller goes directly into the shipped game's resources — no manual re-import (Chapter 14, 14C). Stretch. Dependency fixed: packaging is Issues 36–37, not vegetation.

### Scope

In scope:

- Automatic planar UVs (scaled by real-world texture size, editable `textureScale`), drag-to-move/rotate texture on a face, Projected vs Wrapped for curved faces; material slots per face (albedo/normal/roughness/metallic with thumbnails + clear buttons)
- Texture import: drag PNG/JPG onto viewport/browser → copied into `assets/textures/` (never referenced from Downloads), imported via Issue 07 pipeline, visible immediately; > 4096 px downscaled with WARN
- Build-time atlas/packing (2048², 2 px padding, ≤ 90% fill, `tiling: true` textures never atlased), mipmaps at import, per-platform compression at packaging (Windows BC7 gated on `ARB_texture_compression_bptc` with BC3 fallback, Android ASTC 4×4 gated on device support with ETC2 as the guaranteed baseline, iOS ASTC) with a 'Show compressed (Android)' preview toggle
- The contract: painting a texture writes the texture file + material + asset-database entry in one save, and the level editor sees it without a restart; the build collects only referenced textures into the platform bundle

Out of scope (explicitly not in this issue):

- Vegetation as a packaging dependency (fixed — see Dependencies)
- Uncompressed textures in the shipped bundle

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement UV editing and per-face material slots
- [ ] Implement texture drag-import via the Issue 07 pipeline
- [ ] Implement atlas/packing and per-platform compression (gated, with fallbacks)
- [ ] Implement the direct-to-bundle contract in one save

### Acceptance Criteria

- [ ] Paint a brick texture on a house wall in the modeller, build the Windows package, and find the compressed texture in the shipped bundle with no manual step
- [ ] The compressed preview shows artefacts before shipping, not after
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 26, Issue 22. Blocks: Issue 36.

### Labels

`phase-14`, `area:modelling`, `type:feature`, `stretch`

### Story Points

13

### Test / Verification Steps

1. `./gradlew test --tests '*Modell*'` — passes
2. Paint a brick texture on a wall, build the Windows package — compressed texture is in the bundle
3. Toggle the compressed preview — artefacts visible before shipping

---

## Issue 28 — [Weather] (a) Daylight: real solar position, sky, moon/stars, ToD panel

### Title

`[Weather] (a) Daylight: real solar position, sky, moon/stars, ToD panel`

### Context / Goal

06:00 is a sunrise, 23:00 is night — from real time, date, and latitude/longitude (Chapter 21, daylight half). Stretch; beyond fog + procedural sky, weather is a second game's feature set.

### Scope

In scope:

- Solar position from date + time + lat/lon using the NREL Solar Position Algorithm (SPA, published accuracy ±0.0027° — cited by name/source/accuracy in code + ADR, unit-tested against its published worked examples); defaults Glasgow 55.86° N, 4.25° W (to verify); the directional sun light takes direction/colour/intensity from the computation; `timeScale` (0 frozen / 1× / 60× / 600×)
- Colour-temperature curves by elevation (2000 K sunrise → 6500 K noon, black-body conversion tested at 2000/4000/6500 K), exposure driven by elevation + cloud cover, hemisphere ambient light, shadow-camera bounds widening at low sun
- Procedural sky dome (gradient + sun disc + glow), moon disc + phase (simplified lunar model, plausibility only) + faint blue moonlight, procedural star field (~2,000 stars, fades in below −6°), clouds as a cheap scrolling-noise layer only (raymarched/volumetric layer CUT)
- Editor Time of Day panel (24-hour dial, date + lat/lon fields, time-scale slider, Play, presets Sunrise 06:00 / Noon / Sunset / Midnight 23:00, read-only elevation/azimuth/temperature; persistence — scene file vs settings — stated in the implementation)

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

- [ ] Test cases pass against `tests/daylight/solar-reference.csv` only (the indicative azimuth/elevation ranges formerly printed in §21.7 are deleted): 06:00 June = low north-east sun; noon June = high south sun; 23:00 June = twilight (not black); 23:00 December = full night; 06:00 December = still night (sunrise 08:46 on 21 December 2026 — the test proves 06:00 ≠ sunrise)
- [ ] Golden images per time of day; a full day at 600× plays smoothly with no snap at sunrise/sunset or midnight wrap
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 08, Issue 10, Issue 21. Blocks: Issue 29.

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

Weather state machine and precipitation (Chapter 21, weather half). Stretch.

### Scope

In scope:

- Weather state + presets (Clear/Overcast/Rain/Snow/Fog/Storm) with 30 s blends
- Rain (particle streaks + splashes + sound + wet-surface roughness modulation — via the `wetness` field added to the Chapter 03 `Material` format, or the feature is deleted), snow (slow drifting flakes, no accumulation), fog (density + colour from horizon)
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

Blocked by: Issue 28, Issue 21. Blocks: Issue 32.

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
- Heightmap pipeline: reprojection to local coordinates (projection library named by spike, error documented beyond ~10 km), resampling, 16-bit PNG storage (`assets/terrain/*.heightmap`, round-trip error < 0.1 m), chunking (256² vertices, shared border row, no cracks), physics height query (bilinear, half-res collision option)
- Cached test SRTM tile in the repo with a licence statement *in the repo* for that tile

Out of scope (explicitly not in this issue):

- Procedural terrain (Issue 31)
- Live downloads at runtime

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Name the projection library by spike; record it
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
- Biome rules by altitude/slope/latitude/moisture (table in Chapter 22; treeline formula is a (d) placeholder — do not write a test asserting its exact output — to be replaced by a named published treeline/lapse-rate reference; cliff > 35° = rock, no vegetation), biome overlay in editor + paintable overrides
- Terrain editor tools (Raise/Lower, Flatten, Smooth, Erode, Paint biome/texture via splat map, Import dialog), all undoable; chunk rebuild < 50 ms per brush stroke; OSM roads scoped to flat textured strips

Out of scope (explicitly not in this issue):

- Terrain caves/overhangs (heightmaps cannot represent them — non-goal)
- A road-generation system

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement procedural terrain with deterministic seeds
- [ ] Implement biome rules and the editor overlay + paintable overrides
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
- Localisation: `I18n.tr(key)` everywhere, `assets/i18n/en.json` + `ro.json`, placeholders (reorderable), Romanian plurals (one: 1; few: 0 and 2–19 per CLDR — 0 takes the *few* form; other: the rest), language setting (OS locale on first run, live switch, no restart), SDF atlas covering Latin Extended-A; CI coverage report failing below 100% on **release branches / milestone tags only** (not every push)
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

Blocked by: Issue 06, Issue 17, Issue 15. Blocks: None.

### Labels

`phase-12`, `area:save-i18n-a11y`, `type:feature`

### Story Points

8

### Test / Verification Steps

1. `./gradlew test --tests '*Save*'` — passes
2. Play → 2 lanterns → save → restart → load — state matches field by field
3. Play with subtitles on, sound off, 150% text, Accessible profile — completable

---

## Issue 34 — [Phase 13a] Profiler overlay + budgets

### Title

`[Phase 13a] Profiler overlay + budgets`

### Context / Goal

Performance is a number with a name (Chapter 17, profiler half). A minimal profiler (frame-time graph + per-system timings, no CI gating) lands in Phase 2 in practice; this issue is the overlay + budget definitions.

### Scope

In scope:

- In-game profiler overlay (F3): 120-frame graph with 16.6 ms line, per-system table (input/scripting/physics/animation/particles/render CPU+GPU via timer queries/audio/UI), memory/draw calls/triangles, worst frame in 10 s with its cause; overhead < 0.1 ms (unmeasured — (d)), compilable out of release
- Budgets (Chapter 17 table) + reference hardware recorded in `docs/reference-hardware.md` (name the actual machine(s), even if it is the developer's current laptop); **every budget is (d) — an unmeasured placeholder — until that machine exists, and CI does not fail on it**
- Optimisation order documented (measure → algorithm → batching/instancing → overdraw/occlusion/LOD → lower preset defaults)

Out of scope (explicitly not in this issue):

- CI gating on budgets before the reference hardware exists
- A performance gate on shared runners

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement the in-game profiler overlay
- [ ] Record the reference hardware in `docs/reference-hardware.md`
- [ ] Document budgets as (d) placeholders and the optimisation order

### Acceptance Criteria

- [ ] Profiler numbers match an external measurement within 10% (unmeasured — (d) until the reference hardware exists)
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 08. Blocks: Issue 35, Issue 41.

### Labels

`phase-13`, `area:profiling-ci`, `type:feature`

### Story Points

8

### Test / Verification Steps

1. `./gradlew test --tests '*Profil*'` — passes
2. Press F3 in-game — overlay shows frame graph, per-system table and worst frame
3. Read `docs/reference-hardware.md` — a real machine is named

---

## Issue 35 — [Phase 13b] CI matrix + release checklist

### Title

`[Phase 13b] CI matrix + release checklist`

### Context / Goal

CI matrix and the release checklist (Chapter 17, CI half). Does not list 'all tasks 01–24' as a dependency — it lists the CI jobs it actually gates.

### Scope

In scope:

- CI jobs (build+unit < 5 min, integration+smoke via `xvfb-run` < 10 min, visual/fidelity, performance (600 frames vs budgets, 10% runner tolerance — needs a named runner: dedicated / self-hosted, or the gate becomes a trend, not a gate), packaging smoke); matrix Ubuntu/Windows/macOS; flaky-test quarantine policy (quarantined within a week, with a tracked issue)
- `docs/release-checklist.md` (complete the game on Windows + Android, settings persist, house test passes, golden images human-reviewed, known-issues updated) — executed once end-to-end for a milestone tag; the house test (§14.9) is owned by this checklist
- `docs/estimates.md` (one entry per milestone, re-estimated at the start of every milestone — Chapter 19 rule 3, owned here)
- macOS/OpenGL note: Apple deprecated OpenGL in macOS 10.14, capped at 4.1 — state whether a 3.3-core renderer is supportable/testable on modern macOS runners and what happens when GitHub's macOS runners drop OpenGL

Out of scope (explicitly not in this issue):

- Gating packaging on 'all tasks 01–24'
- A performance gate on shared GitHub runners without a named runner

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement the CI matrix (Ubuntu/Windows/macOS) with the jobs above
- [ ] Write `docs/release-checklist.md` and execute it once end-to-end for a milestone tag
- [ ] Create `docs/estimates.md`
- [ ] Write the macOS/OpenGL note

### Acceptance Criteria

- [ ] A deliberately introduced 5 ms render sleep fails the performance test (the test is proven to catch regressions)
- [ ] CI green on all three OSes
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 34. Blocks: Issue 36, Issue 37.

### Labels

`phase-13`, `area:profiling-ci`, `type:chore`

### Story Points

8

### Test / Verification Steps

1. Introduce a deliberate 5 ms render sleep — performance test fails
2. Remove it — CI green on Ubuntu, Windows and macOS
3. Execute `docs/release-checklist.md` once end-to-end for a milestone tag

---

## Issue 36 — [Phase 14] Publishing: Windows desktop package (ZIP + MSI, no Java required)

### Title

`[Phase 14] Publishing: Windows desktop package (ZIP + MSI, no Java required)`

### Context / Goal

A player with no Java installed can install and run the game, save, and uninstall cleanly (Chapter 18). ZIP first; MSI deferred to the first public release.

### Scope

In scope:

- Gradle tasks `./gradlew packageWindows`: self-contained package (game JAR + jlink Java 21 runtime trimmed to used modules + Windows LWJGL natives + referenced assets only, compressed per platform), native `.exe` launcher (`jpackage` — verify flags for Java 21), ZIP first, then MSI installer (Start Menu shortcut, uninstaller, saves to `%APPDATA%`) at the first public release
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

- [ ] Clean machine (no Java) installs the ZIP, runs the game, saves, uninstalls cleanly
- [ ] Package is built from green tests only
- [ ] All previous tests still pass

### Definition of Done

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 22, Issue 27, Issue 35. Blocks: Issue 40, Issue 43.

### Labels

`phase-14`, `area:publishing`, `type:feature`

### Story Points

8

### Test / Verification Steps

1. `./gradlew packageWindows` — ZIP produced
2. On a clean machine (no Java): install the ZIP, run the game, save, uninstall — all clean
3. Run packaging with a failing test — no package is produced

---

## Issue 37 — [Android] (a) GLES backend + #version 300 es shaders

### Title

`[Android] (a) GLES backend + #version 300 es shaders`

### Context / Goal

Android port, backend half (Chapter 18 §18.3). Stretch — after Windows ships, with its own re-estimate. Depends on the RenderBackend spike.

### Scope

In scope:

- `RenderBackend` interface (`DesktopGL` vs `GLES`): OpenGL ES context via Activity + GLSurfaceView, shaders for `#version 300 es` (precision qualifiers, format differences isolated in the backend)
- Android audio backend decision (OpenAL Soft built for Android vs Oboe/AAudio — LWJGL's OpenAL bindings do not run on Android; decided by spike before this issue is estimated)

Out of scope (explicitly not in this issue):

- Touch input (Issue 39)
- AAB packaging (Issue 40)

If an item is not listed, it is out of scope.

### Tasks / Checklist

- [ ] Implement the `GLES` RenderBackend
- [ ] Port shaders to `#version 300 es` via the backend
- [ ] Decide the Android audio backend by spike; record it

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

Blocked by: Issue 03 (RenderBackend spike), Issue 08, Issue 35. Blocks: Issue 38.

### Labels

`phase-14`, `area:publishing`, `type:feature`, `stretch`, `needs-spike`

### Story Points

13

### Test / Verification Steps

1. Run the GLES backend on a real Android device — triangle renders
2. `./gradlew test` on desktop — still passes

---

## Issue 38 — [Android] (b) Module, Activity, lifecycle, GPU re-upload

### Title

`[Android] (b) Module, Activity, lifecycle, GPU re-upload`

### Context / Goal

Android port, app half (Chapter 18 §18.3). Stretch. The largest Android risk after the backend.

### Scope

In scope:

- Android Gradle module (plugin version verified compatible with Gradle 9.9.3 *before* coding), APK for testing + AAB for Play (current Play requirements verified at submission)
- Lifecycle (autosave on `onPause`, GPU resources re-uploaded on resume via the Chapter 01 resource tracker)

Out of scope (explicitly not in this issue):

- Touch input layer (Issue 39)
- Play listing (Issue 40)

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

Blocked by: Issue 37, Issue 15. Blocks: Issue 39.

### Labels

`phase-14`, `area:publishing`, `type:feature`, `stretch`

### Story Points

13

### Test / Verification Steps

1. Build APK and AAB — both produced
2. Pause and resume the app on a real device — state intact, graphics restored

---

## Issue 39 — [Android] (c) Touch input layer

### Title

`[Android] (c) Touch input layer`

### Context / Goal

Touch controls for *Lantern Hall* on real phones (Chapter 18 §18.3). Stretch.

### Scope

In scope:

- Touch input layer (virtual joystick, drag look, tap interact, on-screen buttons) in the action map (Issue 15)

Out of scope (explicitly not in this issue):

- GLES backend (Issue 37)
- AAB packaging (Issue 40)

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

Blocked by: Issue 38, Issue 15. Blocks: Issue 40.

### Labels

`phase-14`, `area:publishing`, `type:feature`, `stretch`

### Story Points

8

### Test / Verification Steps

1. Touch-only playthrough on a real device — completes
2. Remap a touch control — HUD prompt follows it

---

## Issue 40 — [Android] (d) AAB packaging + Play listing + closed testing

### Title

`[Android] (d) AAB packaging + Play listing + closed testing`

### Context / Goal

Google Play submission (Chapter 18 §18.3). Stretch. Includes the non-code Play work.

### Scope

In scope:

- AAB passes Play pre-launch checks; Play listing (screenshots, description, content rating, privacy policy); closed testing (internal track, then closed track with real testers) before production

Out of scope (explicitly not in this issue):

- Production release in this issue (closed testing first)
- iOS (Issue 43)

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

Blocked by: Issue 39, Issue 36. Blocks: Issue 43.

### Labels

`phase-14`, `area:publishing`, `type:feature`, `stretch`

### Story Points

8

### Test / Verification Steps

1. Play pre-launch checks — pass
2. Install on two real devices (mid-range + low-end) — installs and completes

---

## Issue 41 — [Fidelity] (a) Harness + reference scene + UE5 reference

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
- The blind A/B test (deleted as a measurement — see Issue 42)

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

Blocked by: Issue 08, Issue 09, Issue 10, Issue 34. Blocks: Issue 42.

### Labels

`phase-14`, `area:fidelity`, `type:chore`, `needs-spike`

### Story Points

13

### Test / Verification Steps

1. Run `tools/fidelity-compare/` — produces a report with ΔE*, PSNR and SSIM values
2. Read `tests/fidelity/README.md` — UE5 version, settings and conversion table are recorded

---

## Issue 42 — [Fidelity] (b) First measurement + gap report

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

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 41. Blocks: None.

### Labels

`phase-14`, `area:fidelity`, `type:docs`

### Story Points

8

### Test / Verification Steps

1. Run the fidelity comparison — report exists with a gap per criterion
2. Read the gap report — every criterion has a named gap or a pass (as a diagnostic, not a gate)

---

## Issue 43 — [Phase 15] iOS decision: spike a triangle on a real device, then decide

### Title

`[Phase 15] iOS decision: spike a triangle on a real device, then decide`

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

- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

### Dependencies

Blocked by: Issue 36, Issue 40. Blocks: None.

### Labels

`phase-15`, `area:publishing`, `type:spike`

### Story Points

8

### Test / Verification Steps

1. Run the spike on a real iOS device — triangle renders, or the no-go document exists with reasons
2. Search README/listings for iOS parity claims — none exist until the spike passes

---

## Point totals (summation check)


Feature issues (05–43, review refs 01–28 with splits): 5 + 8 + 13 + 13 + 21 + 8 + 13 + 13 + 8 + 13 + 13 + 8 + 13 + 8 + 13 + 13 + 13 + 13 + 13 + 13 + 13 + 13 + 13 + 13 + 13 + 13 + 13 + 13 + 8 + 8 + 8 + 8 + 13 + 13 + 8 + 8 + 13 + 8 + 8 = **442**.

Stretch issues (Issues 25–27, 28–29, 30–31, 32, 37–40): 13 + 13 + 13 + 13 + 13 + 13 + 13 + 13 + 13 + 13 + 8 + 8 = **146**.

Shippable core: 442 − 146 = **296 points across 27 issues** (Issues 05–24, 33–36, 41–43).

Spike issues (01–04): 3 + 3 + 3 + 3 = **12 points** (not counted in the 442). Grand total including spikes: **454 points**.

All point values are Fibonacci only (1, 2, 3, 5, 8, 13, 21); no issue exceeds 21. Dependency check: every 'Blocked by' entry points to a lower-numbered issue (verified by script during generation; re-check before creating issues).