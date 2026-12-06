# Pre-merge review findings — independent review, 2026-12-06

Independent, read-only review of the implementation on `main` against the
game-engine plan, requested by Tinu on 2026-12-06 and carried out by a
separate reviewer agent (not the implementer). This file exists so the
findings are not lost: each item below carries a status, updated when it is
addressed. Do not delete an item when it is fixed — mark it done with the
date and the PR/commit that addressed it.

- **Reviewed commit:** `main` at `50e8fc9` (jackson-databind 2.18.11 bump, PR #69)
- **Scope reviewed:** Issues 05–10 plus spike 03 (GitHub #10–#15 and #8).
  Issue 11 (Phase 3a, PR #70) was in progress at the time and was NOT
  reviewed as finished.
- **Verdict: mostly on track, with gaps.** The merged code is faithful to the
  plan's scope — every issue 05–10 plus spike 03 is genuinely present, the
  test suite is green, and there is no silently dropped scope. The gaps are:
  two open acceptance items, one unresolved ADR caveat (vsync), stale
  sentences in the plan itself, and patchy completion bookkeeping.
  Nothing blocks Phase 3a.

## What was verified (not taken from PR descriptions)

Full suite run once, in a clean clone of `main` at `50e8fc9` (separate Gradle
home): **`./gradlew test` — BUILD SUCCESSFUL, 214 tests, 0 failures,
1 skipped, 43 suites**, including the 4 visual suites. The 1 skip is
`PbrRendererPerformanceTest`, gated on `RUN_RENDERER_PERFORMANCE_TEST`.
That is up from 179 at Issue 08. No `--editor` flag exists on `main` yet,
as expected (Issue 11 was still in progress).

## Per-issue scope — all present

- **Issue 05 (foundations):** `core/Config`, SLF4J/Logback, test layers in
  `build.gradle`, `loader/GpuResourceTracker` — present.
- **Issue 06 (Scene & ECS):** `scene/` package, `SceneSerializer` with
  canonical JSON; the `"editor"` block is preserved verbatim
  (`SceneSerializer.java:152–185, 282–283`) — the Phase 3a prerequisite is
  already in place.
- **Issue 07 (Asset DB):** `assets/AssetDatabase`, importers,
  `HotReloadService`; hot reload is wired to the GPU path
  (`Main.java:199–215` → `renderer.invalidateTexture`), and
  `textureInvalidationReloadsFromDisk` renders, invalidates, re-renders and
  asserts re-upload (`PbrRendererIntegrationTest.java:338–368`).
- **Spike 03:** `RenderBackend` exists as code with `GlslDialect`;
  `DesktopGlBackend` is a real implementation; `GlesBackend` still throws
  `UnsupportedOperationException` on every GL call
  (`GlesBackend.java:64–155`) — expected, Issue 36's job.
- **Issue 08 (2A):** `Camera`, six primitives with normals/UVs/bounds, PBR
  materials with `wetness`, sRGB textures, `PbrRenderer` written against
  `RenderBackend` only (no LWJGL imports in the file), `MeshCache`
  backend-based, reference scene + goldens.
- **Issue 09 (2B):** `Light` + `LightBudget` enforcement (throws on
  over-budget, `LightBudget.java:26–41`), shadow mapping, `Fog`, procedural
  sky, irradiance-only diffuse IBL, plus spatial probes (Issue 50,
  GitHub #61 — verified closed on GitHub; PR #64 merged before #66, so
  Issue 10's "blocked by Issue 50" was satisfied).
- **Issue 10 (2C):** HDR `RGBA16F` framebuffer in
  `DesktopGlBackend.java:145,429–432`, `PostProcessor` with independently
  toggleable bloom/vignette/FXAA, sprites, SDF text — `'Școala înțeleaptă'`
  golden test present (`SdfTextVisualTest.java:39`,
  `SdfFontAtlasTest.java:21`).

No `TODO`/`FIXME`/`HACK` in `src/main/java`.

## ADR caveats — status at review time

- **Non-uniform scale normals: RESOLVED.** `PbrRenderer.normalMatrix()`
  now computes the inverse-transpose (`PbrRenderer.java:420–442`), uploads
  `uNormalMatrix` (`:321`), and `pbr.vert:16,25` uses it.
- **Hot-reload GPU swap: RESOLVED (mechanism).** Implemented and
  cache-level verified (see Issue 07 above); a literal live-viewport
  observation while the app runs is still unproven — but no automated test
  can do that in a sandbox, so this is a manual check for Tinu's machine,
  not a code gap.
- **Vsync: STILL OPEN on the live path.** `DesktopGlBackend.createContext`
  still hardcodes `glfwSwapInterval(1)` (`DesktopGlBackend.java:238`), and
  `Main.java:68–72` still says the configured value "is logged but not yet
  honoured". The config-honouring code in `RenderManager.java:80` is on a
  dead path — `RenderManager` is now referenced only in comments/javadoc,
  never by live code.
- **ES shader pair: still source-verified only** (GlesBackend stub).
  Correctly owned by Issue 36; nothing claims otherwise.

## Findings to address

| # | Finding | Status |
|---|---------|--------|
| 1 | Issue 09's shadow sign-off is still open — the only open acceptance criterion on merged work. `ACTION_PLAN.md:641` unchecked; `ENGINE_PLAN.md:504,533` say "qualitative human review … remains open" / "human sign-off pending". The captures and diff image exist (`ShadowArtifactsVisualTest`); nobody has recorded looking at them. Fix: run `./gradlew testVisual --tests renderEngine.ShadowArtifactsVisualTest`, review the captures, record the sign-off in `ACTION_PLAN.md:641` (and tick Issue 09's reviewer sign-off). | OPEN |
| 2 | Honour `engine.vsync` in `DesktopGlBackend.createContext` (pass the config through instead of hardcoding `glfwSwapInterval(1)`) and update `Main.java:68–72` — small, and Main's own javadoc flags it. | OPEN |
| 3 | Fix the two stale §3.1a sentences in `ENGINE_PLAN.md`: line 425 still says "The interface is not yet wired in: `Renderer`, `ShaderProgram` and `Loader` still call GL directly until Issue 08 rewrites them against it" — Issue 08 did rewrite the PBR path. Line 423 states absolutely that "no Chapter 03 code calls LWJGL GL functions directly outside the backend" — contradicted by the legacy `Renderer`/`ShaderProgram`/`Loader`, which still call GL directly (quarantined to the golden test, but the plan states it as absolute). Also `MeshCache.java`'s javadoc says `PrimitiveMeshes` "is deleted with it (Issue 09)" — it still exists, kept for the legacy renderer. | OPEN |
| 4 | Tick the `ACTION_PLAN.md` checkboxes for merged Issues 05–08, 10 and 50 — or drop the checkbox convention and let GitHub be the completion record. As it stands the plan misstates completion: Issues 05, 06, 08 have zero boxes ticked; Issue 07 has 3/13; Issue 10's Definition of Done is entirely unchecked despite PR #66 being merged and #15 closed; Issue 50's DoD is unchecked despite #64 merged; Issue 09 is the only one mostly ticked (14/16). GitHub issue states are the reliable record; the plan file is not. | OPEN |
| 5 | Write ADRs 0008/0009 for Issues 09/10/50 (irradiance-only IBL, deferred prefiltered specular, probe design) so the decision record covers the renderer work. Note: ADR numbers 0008 and 0009 were later used by Issues 11 and 12 respectively — pick the next free numbers when writing these. | OPEN |
| 6 | Issue 10's 60-fps acceptance claim is hardware-specific and noted as such — "1767.0 FPS on the local NVIDIA GeForce RTX 3090" (`docs/rendering.md`). Fine as documented, but it is not a sandbox-verified number, and the perf test is skipped in CI (env-gated). | OPEN (informational) |
| 7 | Manual live-viewport hot-reload check on a real machine — low priority, mechanism already verified. | OPEN (manual, low priority) |

## Dependencies and Phase 3a readiness

Ordering was followed correctly: 05 → 06 → 07 → 08 → 09 → 50 → 10, all
merged, GitHub #10–#15 and #61 closed, #16 open, no open PRs at review
time. **Nothing that should block Phase 3a is missing on `main`:** SDF text
exists (Issue 11's stated dependency), the `editor` scene block
round-trips, and the renderer/backend are in place.

## What's genuinely in good shape

Scope fidelity is high — no plan requirement silently dropped; the only cuts
(point-light cube shadows, HDR→LDR fallback, prefiltered specular) are
explicitly recorded as cut/deferred in the plan itself. Test discipline held
across the later merges (visual goldens, rendered-pixel checks, not just log
assertions), and the early ADRs are unusually honest about what was and
wasn't proven.
