# Engine Plan — Gradle-opengl-triangle → Game Engine (merged final plan)

**Status:** aspirational design proposal, not a verified plan. Merged from the 27 draft chapters (00–24, plus 11a and 12a) plus the action-plan draft. This plan is 57,764 words; its 49 issues are in `ACTION_PLAN.md` (514 story points: a 335-point shippable core across 31 non-spike issues, 159-point stretch across 13 issues, and 5 spikes totalling 20 points). Independent critical reviews are published separately as `ENGINE_PLAN_REVIEW*.md`; this plan carries no review history of its own. Nothing in this plan is claimed as measured until the reference hardware exists and the first measurement is recorded.

**Scope and timeline, honestly:** ~97 weekends / ~770 focused hours of indicative estimates (core milestones + the M15 decision spike — spike *time* is counted, spike *points* are not; stretch is not counted in the total; see Chapter 19), which on a realistic spare-time cadence is **4–7 years, not 2–4 years**. The shippable core is **335 story points across 31 non-spike issues** (see `ACTION_PLAN.md`); the stretch items — the SketchUp-like modeller (Chapter 14, Issues 25–27), weather/daylight (Chapter 21), terrain (Chapter 22), vegetation (Chapter 23), the Android port, and voice-dictation generation (Chapter 14 §14.11) — are **159 points** and are deferred until after the game ships on Windows. See Chapter 19 for the re-scoped milestone table and Chapter 00 §0.5 for the chapter/phase/milestone map.

**OpenGL decision (taken once, here):** minimum **OpenGL 3.3 core from Phase 2**; 3.2-only hardware is dropped (see Chapter 00 §0.2.3). Instancing is core since OpenGL 3.1.

**UE5 position (one sentence):** Unreal-like in ambition and editor experience; parity is measured only on the fixed reference scene, and only as a diagnostic — the long-term target to exceed UE5 is aspirational, not a claim of parity (see Chapter 20 §20.1). PSNR/SSIM/ΔE* thresholds are provisional diagnostics to be calibrated against a named UE5 reference scene/version once chosen; there is no 'beat UE5' pass/fail gate in this plan.

**Grounding labels, applied where used:** (a) verified, (b) design decision, (c) to verify, **(d) unmeasured estimate / placeholder** (budgets, thresholds, densities and numbers described as indicative are (d) by that description, whether or not each carries the tag; no CI gate may fail on a (d) number until it is re-baselined). The consolidated 'Claims to verify' list is Chapter 24 §24.5, completed after review.


## Chapter / phase map

| Chapter | Title | Phase | Milestone |
|---|---|---|---|
| 00 | Overview | — | — |
| 01 | Foundations | Phase 0 | M0 |
| 02 | Scene & ECS | Phase 1 | M1 |
| 03 | Rendering | Phase 2 (2A–2C) | M2–M3 |
| 04 | Level editor | Phase 3 (with UI-minimal) | M4 |
| 05 | Audio | Phase 4 | M5 |
| 06 | Input | Phase 5 | M5 |
| 07 | Video settings | Phase 6 | M5 |
| 08 | UI system | Phase 7 (full; UI-minimal in Phase 3) | M6 |
| 09 | Physics | Phase 8 (8A) | M7 |
| 10 | Particles | Phase 8B | M7 |
| 11 | Animation | Phase 9 | M8 |
| 11a | Skeleton / rigging | Phase 9a | M8 |
| 12 | Scripting | Phase 10 | M8 |
| 12a | NPC / AI | Phase 10a | M8 |
| 13 | Assets | Phase 11 (11a early, 11b late) | M8–M9 |
| 14 | Modelling (SketchUp-like) | 14A–14C, stretch | M9 (14A only, stretch); voice-dictation generation §14.11, stretch |
| 15 | Camera modes | — (first-person with input, isometric later) | M5 / M10 |
| 16 | Save / localisation / accessibility | Phase 12 | M11 |
| 17 | Profiling / testing | Phase 13 (minimal profiler in Phase 2) | M13 |
| 18 | Publishing | Phase 14 | M14 (Windows; Android deferred) |
| 19 | Milestones | — | — |
| 20 | UE5 fidelity | Gated review at M12 | M12 |
| 21 | Weather & daylight | Stretch | After Windows ships |
| 22 | Terrain | Stretch | After Windows ships |
| 23 | Vegetation | Stretch | After Windows ships |
| 24 | Appendix | — | — |

**First-person is the default camera mode** (Chapter 15 §15.1); the game is a first-person exploration game, with third-person and isometric as additional first-class modes. *Lantern Hall* is playable in first-person and in isometric, with the same level, scripts and assets.

---

# 00 — Overview / Prezentare generală

> **Grounding note.** (a) Verified: Java 21, Gradle 9.9.3, LWJGL 3.4.1, GLFW, JUnit 5, CI with `xvfb-run`, one white triangle, the packages and golden PNGs listed in §0.2, and the stale README (LWJGL 2.9.3) — **but §0.2 was not re-verified against the repo in this pass: record the commit hash and date when Phase 0 starts (see §0.2.3).** The rendering baseline in §0.2 is the 3.2-era triangle (`#version 150 core` shaders), with OpenGL 3.3 core as the Phase 2 target (decided — see §0.2.3). (b) Design decisions: everything else in this plan — the module map, *Lantern Hall*, the phased order — is a proposal. (c) To verify: any library, platform, or UE5 claim named in later chapters; see the consolidated list in Chapter 24 §24.5. (d) Unmeasured estimate / placeholder: budgets, thresholds, densities and numbers described as indicative are (d) by that description, whether or not each carries the tag (see Chapter 24 §24.5) — none is a measurement until the reference hardware exists and the first measurement is recorded.

## 0.1 What this document is

This is the master plan for turning `tynutsu/Gradle-opengl-triangle` — a small Java 21 / Gradle 9.9.3 / LWJGL 3.4.1 project that renders one white triangle with OpenGL 3.2-era shaders (`#version 150 core`; the 3.3 core profile is the Phase 2 target, see §0.2.3) — into a complete, general-purpose game engine, Unreal-like in ambition, built step by step over several years. It is a product plan, an architecture plan, and a work plan at the same time. It is written so that a single developer, working in spare time, can follow it in order, keep every step green, and at every milestone have something that runs, can be shown to another person, and can be played — even if only for thirty seconds.

The plan is deliberately long. A game engine is not one system; it is fifteen systems that must agree with each other about files, naming, memory, time, and failure. The length comes from spelling out those agreements in advance: exact file formats, exact settings tables, exact Java API sketches, exact acceptance tests, exact error behaviour, and exact worked examples. Where this plan says "decide later", it says what the decision depends on and when it must be taken. Where it says "do not do this yet", it says why, and what would break if you did it early.

The body of the plan is in English, because the code, the APIs, the file formats, and the eventual documentation for other developers will be in English. Section titles carry Romanian where that helps the reader who commissioned the work — Tinu, a Romanian user building this in his spare time — navigate quickly. Technical terms stay in English throughout, because translating `framebuffer`, `dead zone`, or `draw call` into Romanian would make the code harder to read, not easier.

## 0.2 Grounded starting point — what actually exists today

Everything in this section was verified on the `main` branch at the time it was written; §0.2 was **not** re-verified against the repo in this pass — record the commit hash and date when Phase 0 starts (see the grounding note above and §0.2.3). Nothing else is assumed to exist. Do not plan as if any of the systems below already exist; they do not.

- **Language and build:** Java 21, Gradle 9.9.3, LWJGL 3.4.1. Tests use JUnit 5. Continuous integration runs on GitHub Actions with `xvfb-run` so OpenGL tests can run headlessly.
- **Rendering baseline:** OpenGL 3.2-era context with `#version 150 core` shaders (the existing triangle), a GLFW window, one triangle, a minimal shader pair, a clear-draw-swap loop, and cleanup on exit. The move to OpenGL 3.3 core (`#version 330 core`) is a Phase 2 decision, not a property of the existing triangle — see §0.2.3. The triangle is white. There is no lighting, no texture, no camera, no material, and no second object.
- **Packages (all under the existing source tree):**
  - `applicationMain` — `Main.java` creates the display, creates one triangle, runs the loop (clear, draw, swap buffers), and cleans up.
  - `renderEngine` — `RenderManager`, `Renderer`, `Model`, `ShaderManager`, `ShaderProgram`.
  - `loader` — `Loader`, which creates VAOs and VBOs.
  - `constants` — `AttributeList`, the attribute indices for vertex data.
- **Resources:** `src/main/resources/shaders/triangle.vert` and `triangle.frag`, both `#version 150 core`, fragment output white.
- **Tests:** `TestMain`, `AttributeListTest`, `ModelTest`, `RendererTest`, `RenderContentTest`. The last is a parameterized GL golden-image test covering three aspect ratios — 16:9, 4:3, and square (1:1) — comparing the rendered frame against golden PNGs in `src/test/resources/renderEngine/`: `golden-triangle-16x9.png`, `golden-triangle-4x3.png`, `golden-triangle-1x1.png`.
- **README.md on `main` is stale.** It still says LWJGL 2.9.3. That is not a cosmetic detail: a new contributor following the README would install the wrong library generation, use the wrong windowing API, and fail to build. Fixing it is a Phase 0 deliverable, not a "later" task.
- **That is all that exists.** One triangle renders. There is no scene, no editor, no audio, no input mapping, no settings screen, no physics, no animation, no scripting, no asset importer, no save system, and no packaging. Every chapter that follows builds on the triangle and nothing else.

### 0.2.1 What "green" means at every step

"Green" means: `./gradlew test` passes on a clean checkout, the golden-image tests pass within their documented tolerance, CI passes on GitHub Actions, and the application starts, shows its expected frame, and exits cleanly without a crash, a hang, or a leaked GLFW window. No phase is complete until it is green by that definition, plus its own acceptance criteria. A phase that adds a feature and breaks the triangle is a regression, not progress. The triangle is the canary: it is the smallest possible proof that the window, the context, the shaders, the loader, and the loop still work together.

### 0.2.2 The one rule that governs the whole plan

**Never break the runnable game to build the engine.** At every commit, the project must still run and show something. The editor is built as a mode of the same application, not as a separate program that replaces it. New systems are added behind a working default: a new renderer path must still draw the triangle if the new path is disabled; a new input system must still let the window close; a new settings file must fall back to defaults if it is corrupt. This rule is what makes a multi-year spare-time project survivable. If life interrupts the work for three months, the last commit still runs.

### 0.2.3 Decisions taken after review (OpenGL, LWJGL modules, threading)

**OpenGL minimum — decided once, here.** The minimum is **OpenGL 3.3 core from Phase 2**. The existing triangle (OpenGL 3.2-era, `#version 150 core` shaders) is the *starting point only*; Phase 2 moves shaders to `#version 330 core`, which requires a 3.3 context and cannot compile on a 3.2 context. Hardware that is 3.2-only is therefore dropped by this plan — that cost is stated here, not hidden: the cutoff is *capability* (GL 3.3-capable hardware/driver), not manufacture year — OpenGL 3.3 shipped in March 2010 and some earlier DX10-class GPUs later received 3.3 drivers, so a pre-2010 GPU with a 3.3-capable driver is in scope and a newer GPU without one is not. Consequence: instancing (`glDrawArraysInstanced`, core since OpenGL 3.1) is available on the target with no fallback; BC7 texture compression still needs `ARB_texture_compression_bptc` (OpenGL 4.2+ or the extension) and is gated on an extension check with a BC3 fallback, never assumed from the 3.3 version alone; the Android GLES backend (Chapter 18) is a separate backend behind the `RenderBackend` interface specified in Chapter 03, not a version of this backend.

**LWJGL modules on the classpath (to verify from the build file in Phase 0):** `lwjgl`, `lwjgl-glfw`, `lwjgl-opengl`, `lwjgl-openal`, `lwjgl-stb` (and any others actually used) — the list in `build.gradle(.kts)` is the source of truth. No chapter may cite 'the verified LWJGL baseline' for a binding; cite this list.

**LWJGL version — pinned at 3.4.1 (Phase 0 decision):** 3.4.2 and 3.4.3 exist; the plan uses 3.4.1 as its verified baseline, and any upgrade is decided by ADR, not by drifting the build file.

**Threading / allocation model (Phase 0/1 decision, recorded in ADR 0010):** one render thread (the GLFW/main thread owns the GL context), one logic thread stepping the fixed-timestep simulation, one dedicated audio thread (decided in Phase 4 — not 'or the main thread, decide once' left open), and decode off the main thread. Per-frame allocation rule: no allocation in the hot loop (no per-frame `new` in render/physics/particle inner loops); pooled / struct-of-arrays data where the chapters specify it. GC stutter is a Phase 13 profiling item, not a surprise. JPMS vs classpath and the `jlink` module list are decided in Phase 0 and recorded in the same ADR.


## 0.3 The goal, stated as a product

### 0.3.1 The one-sentence goal

Build a Java game engine, in the open, in small shippable steps, that lets one person design a level, place objects, lights, sounds, and triggers in a visual editor, press Play, play the result with keyboard, mouse, or gamepad, change video and audio settings from a menu, save progress, and ship the result as a Windows desktop game first; an Android game on Google Play follows after Windows ships, and iOS is a decision point, not a deliverable — with the honest limits explained in Chapter 18, as close to an iOS game as Java/LWJGL can realistically get.

### 0.3.2 Who it is for

First, Tinu himself: a developer who wants to learn game-engine design deeply by building one, and eventually to make and publish a small complete game with it. Second, anyone who later reads the repository: the code, the plan, and the example game must be understandable without the author in the room. Third, eventually, players: the engine is not a tech demo for its own sake. Every system must justify itself by making a real game better, faster to build, or more fun to play. A system nobody can use to ship a level is not done, however elegant its code.

### 0.3.3 Unreal-like in ambition, honest about the gap

"Unreal-like" is the ambition, not a claim of parity. Unreal Engine 5 is the product of hundreds of engineers over decades, with a custom C++ core, a dedicated rendering research team, and platform teams for every console and mobile OS. One developer in Java cannot reproduce it, and this plan never pretends otherwise. What "Unreal-like" means here, concretely, is defined in full in Chapter 20: an editor with a viewport, an outliner, a details panel, and a content browser; play-in-editor; a material editor; visual scripting (backlog, §20.2); real-time lighting ambition; and a first playable demo that *feels* like a small UE5 scene — a lit room you can walk through, with shadows, fog, sound, and a menu — even though the technology underneath is far simpler. Chapter 20 separates, feature by feature, what is realistic in Java/LWJGL in the next year, what is a multi-year research goal, and what is not achievable and must be replaced by a simpler equivalent. Read Chapter 20 before judging any rendering chapter: it is the calibration for the whole plan.

### 0.3.4 The example game that proves each milestone

At every major milestone the engine must be able to build a small example game — the same game, growing. The game is defined in Chapter 19, but its shape matters from the start, because it drives every design decision. It is a small first-person exploration game (first-person is the default; third-person is an additional camera mode in Chapter 15), working title *Lantern Hall* (Romanian working title: *Sala Lanternei*): the player walks through a hall, collects three lanterns, avoids or outruns a patrolling shadow, opens a door, and reaches the exit. That is all. It needs a level, a player controller, a camera, lights, sound, a HUD, a menu, a pause screen, a win screen, a save of best time, and packaging. It needs nothing else. If a proposed engine feature does not help *Lantern Hall* — or a game like it — it is deferred. If a feature is needed by *Lantern Hall*, it is in the plan, in the order the game needs it.

## 0.4 Architecture at a glance — the module map

The full module map, with dependencies and package names, is in Chapter 24 §24.1 (single source of truth) and summarised in Chapter 01.

Dependency rule: **lower modules never import upper modules.** `core` imports nothing engine-specific. `renderEngine` never imports `editor`. `editor` may import everything, because it is a tool built on top of the engine. A dependency that points the wrong way is a design bug, caught in review, not a style preference. The reason is practical: if the editor breaks, the game must still run; if the game breaks, the unit tests for `core` must still pass. The triangle lives in `renderEngine` and `loader` and must survive every phase.

### 0.4.1 Naming and package conventions (summary; full rules in Chapter 01)

New packages follow the existing style: lower-case single words, e.g. `scene`, `audio`, `input`, `editor`, `assets`, `physics`, `animation`, `scripting`, `ui`, `persistence`, `platform`. Classes are nouns for objects (`Renderer`, `Scene`, `AudioClip`) and verbs for actions (`Loader`, `Importer`). Interfaces end in a capability or role name where the existing code already does so; do not invent a new suffix convention mid-project. Test classes mirror production classes one-to-one (`RendererTest` for `Renderer`) and live in the same package under `src/test`. Resource files use lower-case hyphenated names (`golden-triangle-16x9.png` is the model). Scene files use `.scene.json`; settings use `settings.json`; key bindings use `bindings.json`. All of these formats are specified exactly in their chapters.

## 0.5 How to read this plan

- **Chapters 00–01** are the contract: goal, architecture, conventions, and Phase 0. Read these first and do not skip Phase 0.
- **Chapters 02–03** are the heart of the engine: scene/ECS and rendering. Everything else hangs off these two.
- **Chapter 04** is the editor. It is deliberately placed after rendering, because an editor that cannot show a lit scene is a form designer, not a level editor.
- **Chapters 05–07** are the player-facing systems: audio, input, video settings. They are ordered so the example game becomes playable and configurable as early as possible.
- **Chapters 08–12a** are the game systems: UI (Ch. 08), physics (Ch. 09), particles (Ch. 10), animation (Ch. 11), skeleton/rigging (Ch. 11a), scripting (Ch. 12), NPC/AI (Ch. 12a).
- **Chapters 13–16** are assets (Ch. 13), modelling (Ch. 14, stretch — including voice-dictation generation, §14.11), camera modes (Ch. 15), and save / localisation / accessibility (Ch. 16).
- **Chapter 17** is quality: profiling, testing, budgets, CI. It is written as a chapter but its practices apply from Phase 0 onward.
- **Chapter 18** is publishing, including the honest iOS and Android analysis. Read it early, even though it is executed last: it changes decisions in Phases 1, 2, and 11.
- **Chapter 19** is the milestone table and the *Lantern Hall* worked example at each milestone.
- **Chapter 20** is the UE5-like experience definition: what "feels like Unreal" means here, feature by feature, with honest feasibility ratings.
- **Chapters 21–23** are the stretch systems, after Windows ships: weather & daylight (Ch. 21), terrain from real maps (Ch. 22), vegetation (Ch. 23).
- **Chapter 24 (Appendix)** is the glossary, the risks register, the non-goals, and the architecture diagram in text form.

Each phase chapter follows the same shape: goal, concrete deliverables, API sketches, file formats, UI descriptions, worked example, test cases, acceptance criteria, edge cases and error handling, performance budget, and **what it deliberately does NOT do yet**. The "does NOT do" list is as important as the deliverables: it is what keeps each phase shippable.

## 0.6 Non-goals (summary; full list in the appendix)

This engine will not, in this plan: target consoles (PlayStation, Xbox, Nintendo Switch); build a multiplayer networking layer; replace Blender for organic/sculpted work (a SketchUp-like modeller is Chapter 14, stretch); build a full digital audio workstation; replace the operating system's window manager; or promise iOS parity with Windows and Android (see Chapter 18). It will not chase photorealism as a goal in itself; it will chase a coherent, readable, well-lit stylised look that runs at 60 frames per second on modest hardware. It will not add a system because a bigger engine has it; it will add a system because *Lantern Hall* — or a clearly named next game — needs it.

## 0.7 How success is judged

The plan succeeds if, at the end, all of the following are true: (1) the repository builds and passes tests on a clean checkout; (2) a new user can open the editor, build a small level from primitives, press Play, walk around it, and save it, without reading source code; (3) *Lantern Hall* is playable start to finish on Windows with menus, settings, sound, save, and a win screen; (4) the same game installs and plays on an Android device from Google Play, after Windows ships (Android is deferred — see Chapter 18); (5) the iOS position is documented honestly with a costed path, not a hand-wave; (6) the plan's own acceptance criteria for each phase are demonstrably met, not asserted. The plan fails if it produces a large codebase that cannot ship a small game. Shipping the small game is the test; everything else is scaffolding for that test.

## 0.8 A note on time and scope

This is a multi-year goal, worked on in spare time. The milestone table in Chapter 19 therefore gives order and relative size, not calendar promises. A phase estimated at "two weekends" may take two months; that is normal and the plan is designed for it, because every phase ends green and shippable. Do not compress the plan by skipping tests, skipping the editor, or skipping the example game at a milestone. Those are the parts that make the next phase possible. The fastest way to build a game engine is slowly, in order, with the triangle always green.


# 01 — Foundations / Fundații (Phase 0)

> **Grounding note.** (c) To verify: the logging/JSON library versions and the exact Gradle test-task mechanism at implementation time; see Chapter 24.

## 1.1 Phase 0 goal

Phase 0 has one goal: make the existing triangle project trustworthy, documented, and ready to grow — without adding a single game feature. At the end of Phase 0 the project still renders one white triangle, but a stranger can clone it, build it, run it, run its tests, and understand in ten minutes what it does, what versions it uses, and where the next feature belongs. That is the whole deliverable. If Phase 0 tempts you to add a camera, a second triangle, or a texture, stop: those belong to Phases 1–2 and will be built on foundations that Phase 0 makes solid.

## 1.2 Deliverables

### 1.2.1 Fix the stale README (first commit of the phase)

The README on `main` still says LWJGL 2.9.3; the build uses LWJGL 3.4.1. Rewrite `README.md` completely, in English, with this exact structure: (1) one-paragraph description — "a minimal Java 21 / LWJGL 3.4.1 OpenGL 3.2-era triangle (`#version 150 core`), the seed of a game engine"; (2) prerequisites — Java 21 (give the exact check `java -version`), Gradle wrapper (no system Gradle required), a GPU/driver supporting OpenGL 3.3, Linux/Windows/macOS notes; (3) build and run — `./gradlew run` and `./gradlew test`, with the expected output (triangle window, test summary); (4) project layout — a tree listing `applicationMain`, `renderEngine`, `loader`, `constants`, `src/main/resources/shaders/`, and the test tree with the three golden PNGs; (5) versions table — Java 21, Gradle 9.9.3, LWJGL 3.4.1, JUnit 5, OpenGL 3.3 core, GLFW; (6) how to contribute a phase — branch naming `feature/<phase>-<short-name>`, keep the triangle green, add a test with every behaviour change; (7) roadmap pointer to `docs/engine-plan/` (this plan). Acceptance: a reviewer who has never seen the repo follows the README on a clean machine and reaches a running triangle in under 15 minutes, and no line of the README contradicts `build.gradle` or `gradle/libs.versions.toml` (whichever the project uses — verify and name the file in the README).

### 1.2.2 Test organisation: unit / integration / smoke / visual

Today tests are a flat list. Reorganise them by intent, without changing what they prove, and document the taxonomy in `docs/testing.md`:

| Layer | Location | What it proves | Runs on | Speed budget |
|---|---|---|---|---|
| Unit | `src/test/java/...` mirroring `src/main` | Pure logic: `AttributeList` indices, `Model` data, shader source loading, math helpers | JVM only, no GL context | < 5 s total (d) |
| Integration | `src/test/java/.../*IntegrationTest.java` | Two or more real classes together, still no window: e.g. `Loader` + `Model` VAO creation in a headless GL context | xvfb / headless GL | < 30 s (d) |
| Smoke | `TestMain` + a `SmokeTest` (`./gradlew testSmoke`) | The application starts, creates a window, runs N frames, exits with code 0, no uncaught exception | xvfb-run in CI | < 60 s (d) |
| Visual / golden | `RenderContentTest` (parameterized) | Rendered pixels match golden PNGs within tolerance, at 16:9, 4:3, 1:1 | xvfb-run, fixed viewport sizes | < 60 s (d) |

Rules: unit tests must never create a GLFW window or GL context — if one does, it is misclassified and must be moved. Integration tests that need GL must obtain the context through one shared helper, `TestGlContext`, not by duplicating window-creation code in each test. Every test class gets a one-line Javadoc stating which layer it is and what would make it fail. Add `@Tag("unit")`, `@Tag("integration")`, `@Tag("smoke")`, `@Tag("visual")` and define new Gradle tasks (`testUnit`, `testIntegration`, `testSmoke`, `testVisual` — they do not exist in Gradle by default; define them with an explicit filtering mechanism) (or `-D` includes) so a developer can run the fast layer in seconds during editing and the full suite in CI.

### 1.2.3 Golden-image discipline

The three golden PNGs are the project's visual contract. Document in `docs/testing.md`: how they were captured (viewport size in pixels for each aspect, clear colour, camera — none yet — and shader version), the comparison rule (per-pixel RGB tolerance, e.g. max absolute channel difference ≤ 4 on 0–255, and at most 0.1% of pixels differing, to absorb driver rounding), and the regeneration procedure (a single documented command/script, run only deliberately, never as a side effect of a failing test, with the regenerated PNGs reviewed as a diff before commit). Add a test that fails loudly — naming the aspect ratio, the pixel-difference count, and the path of a written diff image — instead of failing with a bare assertion. Keep the goldens in `src/test/resources/renderEngine/` with the existing hyphenated names. This discipline is the seed of the UE5-fidelity comparison in Chapter 20: the same mechanism (fixed scene, fixed camera, pixel/PSNR comparison against a reference) will later compare the engine against a UE5 reference render. Phase 0 only has to make the mechanism honest and repeatable for the triangle.

### 1.2.4 Logging

Replace any `System.out.println` in production code with a logging facade. Choice: SLF4J API + Logback (or `java.util.logging` if the project prefers zero new dependencies — decide in Phase 0 and record the decision with reasons in `docs/decisions/0001-logging.md`). Requirements: log levels `ERROR/WARN/INFO/DEBUG/TRACE`; a console pattern `HH:mm:ss.SSS [thread] LEVEL logger - message`; a file appender writing `logs/engine.log` (git-ignored) with rotation; a single entry point `core.logging.Log` or direct SLF4J `LoggerFactory` use — pick one and use it everywhere. Log at startup: Java version, LWJGL version, OpenGL version/vendor/renderer strings, window size, and shader compile results. Log at shutdown: frames rendered, elapsed time, and any resource not freed (see 1.2.5). Never log a full stack trace at INFO; never swallow an exception with an empty catch. Acceptance: run the game, open the log, and reconstruct exactly what happened — window created, shaders compiled, N frames, clean exit — without reading source code.

### 1.2.5 Resource lifecycle and leak check

Audit `Main`, `RenderManager`, `Renderer`, `Loader`, and `ShaderManager` for the existing cleanup path and write it down in `docs/lifecycle.md`: what is created, in what order, what is destroyed, in what order, and what happens if creation fails halfway (e.g. shader compile fails — is the partially created program deleted? is the window destroyed? does the JVM exit non-zero?). Add a debug-only resource tracker in `loader`: every VAO/VBO/program creation registers an id; every deletion unregisters it; at shutdown, in debug builds, any id still registered is logged as `WARN leaked GPU resource`. This tracker is tiny now and becomes the asset/GPU-resource accounting used in Phases 2 and 11. Acceptance: a run that exits normally logs zero leaks; a run killed mid-loop is documented as out of scope for the tracker (OS reclaims the context), not silently claimed as clean.

### 1.2.6 Configuration files

Introduce the configuration system that every later phase will use, in its smallest form. Files (all JSON, all in a documented location):

- `config/engine.json` (shipped defaults, committed): window width/height, title, vsync default, log level.
- `config/user-settings.json` (generated on first run, git-ignored, overrides `engine.json`): the same keys the user or the settings UI will later change. Phase 0 only needs window size and log level in it.
- Resolution rule: user file wins over shipped defaults; a missing file means defaults; a corrupt file means defaults plus a `WARN` log naming the file, the parse error, and the fallback — never a crash on first run.

API sketch (new package `core`, see 1.3):

```java
public final class Config {
  public static Config load(Path defaultsPath, Path userPath);
  public int windowWidth(); public int windowHeight();
  public boolean vsync(); public String logLevel();
  public <T> T get(String key, T fallback);
}
public final class JsonConfigLoader { /* parses with Jackson/Gson — pick one, record it */ }
```

JSON library decision: use one library for the whole project (Jackson or Gson). Record the choice, version, and reason in `docs/decisions/0002-json-library.md`. Do not use a different JSON parser per phase. The scene format (Chapter 02), settings (Chapter 07), bindings (Chapter 06), and saves (Chapter 16) will all use this library.

### 1.2.7 Documentation and decision records

Create `docs/` with: `docs/architecture.md` (the module map from Chapter 00, kept in sync), `docs/testing.md`, `docs/lifecycle.md`, `docs/decisions/` with Architecture Decision Records (ADRs) numbered `0001`, `0002`, … — each a one-page file: context, decision, consequences, alternatives rejected. Phase 0 writes at least ADRs for logging, JSON, and test taxonomy. This habit is what lets a multi-year project remember why it chose ECS over a scene graph, the custom physics solver over Jolt in Phase 8A, or OpenAL over another audio path, years after the choice.

## 1.3 New packages and naming conventions (binding for all phases)

| Package | Contents | May depend on |
|---|---|---|
| `core` | Math (`Vec3`, `Mat4`), time (`Clock`, `Timer`), logging, config, events (`EventBus`), result/error types | Nothing engine-specific; only JDK + JSON + logging |
| `applicationMain` | `Main`, game-loop orchestration, startup/shutdown | `core`, `renderEngine`, `scene`, `input`, `audio`, `ui`, `editor` (as phases land) |
| `renderEngine` | `Renderer`, `RenderManager`, `ShaderProgram`, `ShaderManager`, `Model`, cameras, materials, lights | `core`, `loader`, `assets` |
| `loader` | `Loader`, VAO/VBO, buffer helpers, GPU resource tracking | `core` |
| `constants` | `AttributeList` and later shared constants | `core` |
| `scene`, `audio`, `input`, `editor`, `assets`, `physics`, `animation`, `scripting`, `ui`, `persistence`, `platform` | One package per system, created in its phase | Per the module map; never upward |

Rules: packages are lower-case single words; classes are `PascalCase` nouns (objects) or verb-nouns (`ShaderManager`); methods are `camelCase` verbs; constants are `UPPER_SNAKE_CASE`; test classes are `<Class>Test` in the same package under `src/test`; resources are lower-case hyphenated. A class over ~400 lines is a smell — split it. A method over ~40 lines is a smell — extract it. These are guides for review, not CI gates in Phase 0, but they are enforced by review from Phase 1 onward.

## 1.4 Worked example — Phase 0, day by day

Day 1: rewrite the README; verify every command on a clean checkout; commit `docs: rewrite README, correct LWJGL 2.9.3 → 3.4.1`. Day 2: tag and reorganise tests; add `TestGlContext`; document golden-image tolerance and regeneration; commit. Day 3: add logging, replace print statements, add startup/shutdown logs; commit. Day 4: add `core.Config` + `config/engine.json` + user-settings override + corrupt-file fallback test; commit. Day 5: resource tracker + lifecycle doc + ADRs; run the full suite, run CI, and tag the commit `phase-0-complete`. If any day's work breaks the triangle, that day is not done. The total is deliberately a week of spare-time work, not a month: Phase 0 must feel like a quick win, because it is the foundation for years.

## 1.5 Acceptance criteria (Phase 0 is done when all are true)

1. README is correct: every version, command, and path matches the build; a stranger reaches a running triangle in < 15 minutes.
2. `./gradlew test` passes; unit/integration/smoke/visual layers are tagged, documented, and runnable separately; the fast unit layer runs in < 5 s.
3. Golden-image tests pass at 16:9, 4:3, 1:1 within the documented tolerance; regeneration is a deliberate documented command, not an accident.
4. No `System.out.println` in `src/main`; startup/shutdown logs reconstruct the run; zero leaked GPU resources logged on a clean exit.
5. Corrupt `config/user-settings.json` falls back to defaults with a WARN, not a crash; missing file behaves identically.
6. `docs/` contains architecture, testing, lifecycle, and ADRs 0001–0003 and 0010; CI is green on the phase branch and on `main` after merge.

## 1.6 What Phase 0 deliberately does NOT do

No camera, no second object, no texture, no lighting, no input beyond window close, no audio, no editor, no scene file, no physics, no settings UI. No dependency upgrades beyond what is needed to keep the build green (Java 21, Gradle 9.9.3, LWJGL 3.4.1 stay exactly as they are). No refactoring of `Renderer` or `ShaderManager` internals beyond what logging and the resource tracker require. The temptation to "clean up while I'm here" is the main risk of Phase 0; resist it, or Phase 0 never ends.

## 1.7 Risks and edge cases

- **Driver variance:** golden-image tolerance that is too tight fails on a different GPU; too loose hides regressions. Mitigate with the documented tolerance plus a diff image on failure, and by running the visual layer in CI on a fixed runner image.
- **xvfb flakiness in CI:** a headless GL context that fails to create must fail the build loudly with the GL error, not hang. Add a CI timeout (10 minutes) and a retry-free policy: a flaky visual test is fixed or quarantined with a tracked issue, never retried silently.
- **Config drift:** shipped defaults and user settings diverging silently. Mitigate: `Config.load` logs every key that came from the user file at DEBUG, and unknown keys in the user file produce a WARN naming the key (a typo must not silently do nothing).
- **Log file growth:** rotation caps `logs/` at e.g. 5 × 10 MB; a runaway DEBUG loop must not fill a disk.


# 02 — Scene & ECS / Scenă și ECS (Phase 1)

> **Grounding note.** (c) To verify: no external library is claimed here; the format is engine-native.

## 2.1 Phase 1 goal

Give the engine a way to describe a world — more than one object, each with a position, a shape, and behaviour — and to save and load that world from a file. At the end of Phase 1 the triangle is no longer hard-coded in `Main`: it is one entity in a scene file, loaded at startup, and the same code can load a scene with three triangles in different places, colours, and sizes. That is the whole leap: from a hard-coded demo to a data-driven world.

## 2.2 The decision: ECS, not a scene graph — and why

Two designs were considered. A **scene graph** (a tree of nodes, each with children, transforms inherited from parents) is intuitive for hierarchical objects — a hand attached to an arm attached to a body — and is what many beginners build first. An **entity-component-system (ECS)** (entities are plain ids; components are data; systems are logic that runs over components) is less intuitive at first, but it is the design that scales: adding a new behaviour means adding a component and a system, not editing a base class; serialisation is trivial because a scene is a list of entities and their component data; and the editor (Chapter 04) can show any entity as a list of components without knowing its type in advance.

**Decision: ECS, with a thin hierarchy helper.** The core is ECS. Parent/child relationships are one component (`Parent { long parentId; }` plus a cached world transform), not the organising principle of the whole engine. This gives the hierarchy where it is genuinely needed (a lantern hanging from a post, a sword in a hand) without making every object pay for tree traversal, and without forcing the renderer, physics, and audio systems to walk a tree to find what they need. Record this in ADR `0004-ecs-over-scene-graph.md`, including the rejected alternative and the condition that would reverse the decision (if the example game ever needs deep skeletal hierarchies as its primary structure, revisit — it will not, because animation is a component, Chapter 11).

## 2.3 Entity / component design

### 2.3.1 Core types (package `scene`)

```java
public final class Entity { public final long id; /* opaque; never reused within a scene load */ }
public interface Component { /* marker; all components are plain data, no logic, no engine references */ }
public final class Scene {
  public Entity createEntity(String name);
  public void destroyEntity(Entity e);
  public <T extends Component> void addComponent(Entity e, T c);
  public <T extends Component> T getComponent(Entity e, Class<T> type); // null if absent
  public <T extends Component> boolean hasComponent(Entity e, Class<T> type);
  public <T extends Component> void removeComponent(Entity e, Class<T> type);
  public <T extends Component> List<Entity> entitiesWith(Class<T> type);
  public <A extends Component, B extends Component> List<Entity> entitiesWith(Class<A> a, Class<B> b);
  public String nameOf(Entity e); public void rename(Entity e, String name);
  public void clear(); public int entityCount();
}
public interface System { void update(Scene scene, float deltaTime); }
public final class SystemScheduler {
  public void add(System s, int order); public void update(Scene scene, float dt);
}
```

Rules that are enforced by review and, where cheap, by tests: components contain **data only** — no `Renderer`, no `Scene`, no file handles, no threads. A component that needs a GPU resource holds an asset id (a string), never the GPU object. Systems contain **logic only** and run in a fixed order declared in `SystemScheduler` (input → scripting → physics → animation → audio → render preparation). Entities are never referenced by object identity across a save/load boundary — only by id, and ids are remapped on load (see 2.5).

### 2.3.2 The component catalogue (Phase 1 ships the first four; the rest are reserved names)

| Component | Fields | Introduced |
|---|---|---|
| `Transform` | `Vec3 position; Vec3 rotationEulerDegrees; Vec3 scale;` + cached `Mat4 worldMatrix` (recomputed by the transform system, never hand-edited) | Phase 1 |
| `Name` | `String value;` (unique within a scene — the loader errors on a duplicate name in the file; the editor de-duplicates on rename, appending ` (2)`, ` (3)` — see §2.8) | Phase 1 |
| `MeshRenderer` | `String meshAssetId; String materialAssetId; boolean visible; int layer;` | Phase 1 (mesh = triangle / quad / cube primitives for now) |
| `Parent` | `long parentEntityId;` | Phase 1 |
| `Camera` | `float fovDegrees; float nearPlane; float farPlane; boolean isMain;` | Phase 2 |
| `Light` | `enum Type { DIRECTIONAL, POINT, SPOT }; Vec3 colour; float intensity; float range;` | Phase 2 |
| `AudioSource` | `String clipAssetId; float volume; boolean loop; boolean spatial;` | Phase 4 |
| `Rigidbody` / `Collider` | See Chapter 09 | Phase 8 |
| `Animator` | See Chapter 11 | Phase 9 |
| `Script` | `String scriptAssetId;` | Phase 10 |
| `Skeleton` | `String skeletonAssetId;` (bones, bind pose, weights — see Chapter 11a) | Phase 9a |
| `NPCAgent` | `String npcAssetId;` (FSM state, perception, current path — see Chapter 12a) | Phase 10a |

Phase 1 implements `Transform`, `Name`, `MeshRenderer`, `Parent`, and a `TransformSystem` that recomputes world matrices from parents. Everything else is a reserved name in this table so that later chapters do not collide with it. Do not implement a component early "because it is easy": an empty `Camera` component with no camera system is worse than no component, because the editor will display it and the scene file will contain data nothing reads.

### 2.3.3 Transforms, precisely

Position is in metres, right-handed, Y-up (matching OpenGL convention and the existing code). Rotation is Euler angles in degrees, applied in **YXZ order** — decided once, documented once, never change it (yaw around Y, then pitch around X, then roll around Z), because it matches a first-person / third-person character controller (yaw, then pitch) and is what the editor gizmo will show. Scale is non-uniform `Vec3`, default `(1,1,1)`; a scale of zero on any axis is rejected on load with a WARN and clamped to `0.0001` (a zero-scale matrix is non-invertible and breaks normal transforms). The world matrix is `T * R * S` of the entity composed with the parent's world matrix. Dirty-flagging: changing a `Transform` marks the entity and all descendants dirty; the `TransformSystem` recomputes dirty matrices once per frame, in parent-before-child order (topological order by depth, computed once when the hierarchy changes, not every frame). A scene with 10,000 entities and no moving objects must cost ~0 in the transform system — the dirty flag is what guarantees that, and it is tested.

### 2.3.4 Systems and the frame order

`Main`'s loop becomes: `read input → scheduler.update(scene, dt) → render(scene)`. `dt` is clamped: if a frame takes longer than 0.1 s (a hitch, a breakpoint, a window drag), `dt` is clamped to 0.1 s so physics and animation do not explode, and a WARN is logged if hitches happen more than once per second. Fixed-timestep logic (physics) is **not** in Phase 1; it arrives with Chapter 09, and until then every system uses the clamped variable `dt`. The scheduler's order is data, not code: a list in `config/engine.json` or a `SystemScheduler` builder in `Main`, so reordering systems does not require editing five files.

## 2.4 Scene serialization — the `.scene.json` format

### 2.4.1 Format (versioned, human-readable, hand-editable)

One scene is one file, `<name>.scene.json`, JSON (the Phase 0 library), UTF-8, with a header:

```json
{
  "format": "engine-scene",
  "formatVersion": 1,
  "name": "Lantern Hall — Level 1",
  "entities": [
    { "id": 1, "name": "Triangle_A",
      "components": {
        "Transform": { "position": [0, 0, 0], "rotation": [0, 0, 0], "scale": [1, 1, 1] },
        "MeshRenderer": { "mesh": "primitive:triangle", "material": "material:white", "visible": true, "layer": 0 }
      } },
    { "id": 2, "name": "Triangle_B",
      "components": {
        "Transform": { "position": [0.6, 0, 0], "rotation": [0, 0, 0], "scale": [0.5, 0.5, 0.5] },
        "MeshRenderer": { "mesh": "primitive:triangle", "material": "material:white", "visible": true, "layer": 0 },
        "Parent": { "parentId": 1 }
      } }
  ]
}
```

Rules: `formatVersion` is mandatory; a file with a missing or newer version is **rejected** with a clear error naming the version found and the versions supported — never silently loaded. Unknown component types are **preserved on load and re-saved verbatim** (forward compatibility: an editor from a later phase can open an older scene without destroying data it does not understand yet) and logged at WARN naming the component. Unknown fields inside a known component are ignored with a WARN, not an error. Missing optional fields take documented defaults (`visible` defaults `true`, `scale` defaults `[1,1,1]`, `layer` defaults `0`). A `Parent.parentId` that does not exist is an error: the scene fails to load with the entity name and id in the message — a dangling parent must never produce a silently misplaced object. Duplicate entity ids or duplicate names are errors at load time. Ids in the file are stable across saves (the editor never renumbers), but at runtime the loader may remap them — the file is the source of truth, the runtime id is an implementation detail, and no gameplay code may persist a runtime id to disk.

### 2.4.2 Loader and saver API

```java
public final class SceneSerializer {
  public Scene load(Path file) throws SceneLoadException;   // throws, never returns a half-loaded scene
  public void save(Scene scene, Path file) throws IOException;
  public String toJson(Scene scene); public Scene fromJson(String json) throws SceneLoadException;
}
public final class SceneLoadException extends Exception {
  public SceneLoadException(String message, Path file, int lineHint);
}
```

`load` is atomic: parse fully, validate fully, and only then build the `Scene`. If validation fails at entity 47 of 50, the caller still has no scene — it has an exception and the previous scene (if any) is untouched. `save` writes to a temporary file in the same directory and renames it over the target, so a crash mid-save never leaves a truncated scene. `save` output is deterministic: entities sorted by id, components sorted by name, numbers formatted with a fixed precision (6 decimal places) — so a save with no changes produces no diff in version control, and the editor's dirty check is a string comparison.

## 2.5 Worked example — from hard-coded triangle to three triangles

Before Phase 1, `Main` builds a triangle inline. After Phase 1, `Main` does:

```java
Scene scene = new SceneSerializer().load(Path.of("assets/scenes/triangle.scene.json"));
```

and `triangle.scene.json` contains one entity with a `Transform` and a `MeshRenderer` (`primitive:triangle`). The render system iterates `entitiesWith(Transform.class, MeshRenderer.class)`, uploads each world matrix as a uniform, and draws the mesh. The test scene `three-triangles.scene.json` places triangles at `(-0.6, 0, 0)`, `(0, 0, 0)`, and `(0.6, 0, 0)` with scales `1`, `0.5`, `2`, and the golden test renders it and compares against a new golden PNG. The parent example: `Triangle_B` parented to `Triangle_A` at local `(0.6, 0, 0)`; moving `Triangle_A` by `(0, 0.5, 0)` in a unit test moves `Triangle_B`'s world position by the same amount — that test is the proof the hierarchy works, and it runs without a GL context.

## 2.6 Test cases (Phase 1)

1. **Unit:** `Transform` composition — parent at `(1,0,0)` rotated 90° around Y, child at local `(1,0,0)` → child world is `(1,0,-1)` (verify the YXZ order and the handedness with a hand-computed case, not just "it looks right").
2. **Unit:** dirty-flag propagation — changing a parent marks descendants dirty; a second `update` with no changes recomputes zero matrices (count recomputations with a test hook).
3. **Unit:** serializer round-trip — build a scene in code, save to JSON, load it back, assert every field equal; save again and assert byte-identical output.
4. **Unit:** serializer rejection — unknown `formatVersion` 99, duplicate id, dangling parent, zero scale: each produces `SceneLoadException` naming the problem; a valid file with an unknown component loads with a WARN and re-saves the unknown component verbatim.
5. **Integration:** load `three-triangles.scene.json`, run the scheduler for 10 frames at `dt = 1/60`, render each frame headlessly, assert no exception and the golden comparison passes.
6. **Smoke:** the application starts from the scene file, shows three triangles, exits cleanly.

## 2.7 Acceptance criteria

- `Main` contains no hard-coded triangle geometry or position; all of it comes from a `.scene.json` file.
- A scene with 1, 3, and 100 entities loads, updates, and renders; 100 static entities cost no per-frame transform work (dirty-flag test passes).
- Scene save/load round-trip is byte-identical; corrupt scenes fail with a named error and leave the previous scene intact.
- All Phase 0 tests still pass; the golden triangle test still passes (the single-triangle scene must render pixel-identically to before).

## 2.8 What Phase 1 deliberately does NOT do

No camera component or camera system (the view is still the fixed view from Phase 0 — the camera arrives in Phase 2, and until then the renderer uses a fixed orthographic/perspective setup documented in the code). No lights, materials beyond a colour/asset id, textures, physics, or scripting. No editor — scenes are written by hand in JSON or by a tiny test helper, and that friction is intentional: it forces the format to be human-readable before a tool hides it. No scene-graph tree UI, no prefabs (a prefab is a scene fragment; it arrives with the asset pipeline, Chapter 13), no level streaming.

**Duplicate-name rule (decided after review):** the *loader* errors on duplicate entity names; the *editor* de-duplicates on rename (appending ' (2)').

**Editor sidecar:** the scene file's `"editor": {...}` sidecar (Chapter 04 §4.3) is preserved verbatim by the serializer under the unknown-field rule; the game loader must not WARN on it.

## 2.9 Edge cases and error handling

- **Empty scene** (`"entities": []`): valid; renders the clear colour; the application must not crash. Tested.
- **Scene file missing:** startup fails with a message naming the expected path and the search locations — not a `NullPointerException` three calls later.
- **Entity renamed to an existing name:** the editor de-duplicates on rename (appending ` (2)`); the loader treats a duplicate name in the file as an error, because the file is hand-editable and a duplicate there is almost certainly a copy-paste mistake (see §2.8).
- **Very deep hierarchy (100 levels):** the transform system must not recurse to a stack overflow; it iterates in depth order. Tested with a generated 100-deep chain.
- **Cyclic parent** (A parent of B, B parent of A): rejected at load with the cycle named. A cycle that can never resolve is not a "degenerate case" to tolerate.


# 03 — Rendering / Randare (Phase 2)

> **Grounding note.** (c) To verify: the Cook-Torrance/GGX and split-sum IBL references cited in the code at implementation time; UE5 comparison settings are fixed when the fidelity test first runs (Chapter 20).

## 3.1 Phase 2 goal

Turn the fixed white triangle into a real renderer: a camera you can move, meshes beyond a triangle, materials with colour and texture, lights that shade them, shadows, fog, and post-processing — all through the ECS from Chapter 02, all still running at 60 fps on modest hardware, and all measured against the fidelity bar defined in Chapter 20 (first match UE5 accuracy on a reference scene, then beat it). Phase 2 is the largest single phase in the plan. It is split into 2A (camera, meshes, materials, textures), 2B (lighting and shadows), and 2C (post-processing, sprites, text) so that each sub-phase ends green. Do not attempt 2B before 2A is green.

## 3.1a `RenderBackend` interface (Phase 2 deliverable)

The renderer is written against a `RenderBackend` interface from the start (this is the interface Chapter 18's Android GLES backend depends on — it is specified here, not asserted retroactively). `DesktopGL` is the first implementation; `GLES` is a second implementation, not a fork. The interface owns context creation, shader compilation (including the `#version 330 core` vs `#version 300 es` split), texture upload and draw submission — no Chapter 03 code calls LWJGL GL functions directly outside the backend.

**Specified by spike Issue 03 (ADR 0006, `core/render/RenderBackend.java`):** the interface, in code, is `kind()`, `glslDialect()`, `createContext(width, height, title, visible)`, `compileShader(stage, body)`, `linkProgram(vertexShader, fragmentShader, attributeLocations)`, `useProgram` / `deleteProgram`, `setMat4`, `uploadTexture(spec, pixels)`, `deleteTexture`, `createMesh(data)`, `deleteMesh`, `drawMesh(mesh)`, `clear`, and `versionString()`. Handles are plain `int` native ids. Shader stages are VERTEX and FRAGMENT only — there is no geometry stage, because GLES has none. Shader bodies are written once, in the shared subset of GLSL 330 core and GLSL ES 3.00, with no `#version` line: the backend prepends its own header (`#version 330 core` on desktop; `#version 300 es` plus precision lines on GLES — `precision mediump float;` is required in the ES fragment shader, which has no default float precision), and `GlslDialect.prepare()` rejects bodies carrying a `#version` line or legacy constructs (`attribute`/`varying`, `gl_FragColor`, `texture2D`/`textureCube`). Proven in the spike: the same shader pair compiles and links through `DesktopGlBackend` on a real 3.3 core context (Mesa llvmpipe, 15 RenderBackend tests, 0 failures), and prepares for GLES from the same bodies, differing only in the header. Not proven in the spike, and owned by Issue 36: compiling the ES pair on a real ES compiler/device — there is no EGL/GLES runtime in the sandbox, so `GlesBackend`'s GL-calling methods throw `UnsupportedOperationException` until Issue 36 implements them on a real Android device. The interface is not yet wired in: `Renderer`, `ShaderProgram` and `Loader` still call GL directly until Issue 08 rewrites them against it. **IBL split:** split-sum IBL is split into sub-phase 2B-ii (irradiance + prefiltered specular + BRDF LUT, with its own acceptance test); the prefiltered specular map may be deferred to Phase 13 if 2B overruns. **Light budget enforcement:** over-budget lights are a *load error in the editor*, not a silent runtime cut of 'the first N in scene order'. **Point-light shadows:** decided — point lights are documented as non-shadowing in Phase 2 (the budgeted point-shadow maps are cut, not 'only if time permits'). **HDR fallback:** RGBA16F renderability is universal on 3.3 hardware (c — to verify against the reference hardware / driver list in Phase 13; if a target driver lacks it, the LDR fallback returns as a named, tested path, not a silent downgrade). There is no 'HDR unsupported → LDR fallback' path *conditional on that (c) holding*. **Missing mesh:** detected at load (WARN + magenta cube), not at render — one rule, one test.

## 3.2 Sub-phase 2A — Camera, meshes, materials, textures

### 3.2.1 Camera

```java
public final class Camera implements Component {
  public float fovDegrees = 60f; public float nearPlane = 0.1f; public float farPlane = 1000f;
  public boolean isMain = true; public float aspectRatio; // set by the renderer from the window, not by the scene file
}
public final class CameraSystem implements System {
  public Mat4 viewMatrix(Scene s, Entity camera); public Mat4 projectionMatrix(Scene s, Entity camera);
}
```

Rules: exactly one camera may have `isMain = true` in a scene; two mains is a load error. If no camera exists, the renderer uses a documented default (position `(0,0,5)`, looking at the origin, 60° FOV) and logs a WARN once — the triangle scene from Phase 1 must keep working. `nearPlane` must be > 0 and < `farPlane`; invalid values are clamped with a WARN, not silently accepted (a zero near plane destroys depth precision). The projection matrix is perspective by default; an orthographic mode (`boolean orthographic; float orthoSize;`) is added in the same sub-phase because the editor (Chapter 04) and 2D sprites (3.4) need it, and because a top-down editor view is orthographic. Aspect ratio comes from the framebuffer size, not the window size — on high-DPI displays these differ, and using the wrong one stretches the image.

### 3.2.2 Meshes

Primitives first, imported meshes later (Chapter 13). Phase 2A adds, in `loader`/`renderEngine`, generated meshes: `quad`, `cube`, `plane` (subdivided, for terrain later), `sphere` (UV sphere, parameterised segments), and `cylinder`. Each primitive is a `Mesh` with positions, normals, UVs, and an index buffer — normals and UVs are mandatory from the start, because a mesh without normals cannot be lit and a mesh without UVs cannot be textured, and retrofitting them later means touching every mesh. API:

```java
public final class Mesh {
  public static Mesh triangle(); public static Mesh quad(); public static Mesh cube();
  public static Mesh plane(int subdivisions); public static Mesh sphere(int latSegments, int lonSegments);
  public final int vaoId; public final int vertexCount; public final int indexCount;
  public final Vec3 boundsMin, boundsMax; // axis-aligned bounding box, for culling (2B) and picking (editor)
}
```

Mesh asset ids are strings: `primitive:cube`, `primitive:sphere`, later `mesh:assets/models/chair.obj`. The `MeshRenderer` from Chapter 02 already holds a mesh id, so no scene-format change is needed — only new ids become valid. A mesh id that does not exist is a load-time WARN and the entity renders as a magenta cube (the industry-standard "missing asset" colour), never a crash and never invisible: an invisible missing mesh is a bug you cannot see.

### 3.2.3 Materials and PBR — the fidelity core

This is where the UE5 parity bar (Chapter 20) is first made testable. The material model is **physically based rendering (PBR), metallic-roughness workflow**, the same workflow UE5 uses — deliberately, so that a material authored for the reference comparison means the same thing in both engines. A material is data, not code:

```json
{ "format": "engine-material", "formatVersion": 1, "name": "Brushed Steel",
  "albedo": [0.56, 0.57, 0.58], "metallic": 1.0, "roughness": 0.35,
  "albedoMap": "textures/steel_albedo.png", "normalMap": "textures/steel_normal.png",
  "metallicMap": null, "roughnessMap": null, "emissive": [0, 0, 0], "emissiveIntensity": 0, "wetness": 0 }
```

```java
public final class Material {
  public Vec3 albedo; public float metallic; public float roughness;
  public String albedoMap, normalMap, metallicMap, roughnessMap; // nullable asset ids
  public Vec3 emissive; public float emissiveIntensity; public float opacity = 1f; public boolean transparent;
  public float wetness = 0f; // 0 = dry, 1 = wet; driven by weather (Chapter 21)
}
```

Shading: Cook-Torrance BRDF — GGX normal distribution, Schlick Fresnel, Smith geometry term — implemented in GLSL `#version 330 core` (the project moves from `#version 150 core` to `#version 330 core` in this phase; the old triangle shaders are kept as `triangle-legacy` for one phase and then removed, with the removal recorded in the changelog). Image-based lighting (IBL) arrives in 2B with the environment map; until then, materials are lit by analytic lights plus a small ambient term, and the fidelity test (3.6) records that limitation explicitly rather than pretending the IBL is there. Texture sampling: sRGB-correct — albedo maps are uploaded as `GL_SRGB8_ALPHA8` and decoded by the GPU; linear data (normal, metallic, roughness maps) are uploaded as linear formats. Getting this wrong makes every colour wrong by a gamma curve, and it is the single most common reason a "PBR" renderer does not match a reference. It is therefore a named acceptance test (3.6), not an implementation detail.

Transparency: opaque first. Transparent materials (`transparent: true`, sorted back-to-front by distance to camera, depth-write off, blending on) are added at the end of 2A, only after opaque is green, because transparency sorting is where renderers acquire their most confusing bugs. A transparent material that is not sorted is a documented limitation until its sub-phase lands.

### 3.2.4 Textures

Formats: PNG first (lossless, already used for goldens), then JPEG and DDS/KTX2 in Chapter 13. Texture asset: mipmaps generated on upload (`glGenerateMipmap`), min filter `GL_LINEAR_MIPMAP_LINEAR`, mag filter `GL_LINEAR`, wrap `GL_REPEAT` by default with `CLAMP_TO_EDGE` as a material option, anisotropy up to the driver's maximum (queried once, capped at 8× (d)) for ground planes viewed at a grazing angle. A texture that fails to load produces a magenta checkerboard (generated procedurally, 8×8 checks) and a WARN naming the path — the same "visible failure" principle as the missing mesh. Maximum texture size is queried from the driver and logged at startup; a texture larger than it is downscaled on import (Chapter 13) or rejected with an error naming the limit.

## 3.3 Sub-phase 2B — Lighting, shadows, fog, environment

### 3.3.1 Lights

```java
public final class Light implements Component {
  public enum Type { DIRECTIONAL, POINT, SPOT }
  public Type type; public Vec3 colour = new Vec3(1,1,1); public float intensity = 1f;
  public float range = 10f;            // point/spot: distance at which intensity reaches zero
  public float innerConeDegrees = 25f, outerConeDegrees = 40f; // spot
  public boolean castShadow = false; public int shadowMapSize = 1024;
}
```

Budget (enforced, not aspirational): at most **16 lights total** in the forward renderer of Phase 2, of which at most **1 directional light with shadows** and at most **4 point/spot lights with shadows** (the 16 includes the 5 shadowed lights; it is a total, not 16 additional). More lights than that go through the culling/clustering work of Phase 13, or they are baked (see below). The reason is arithmetic: a forward renderer pays per-light cost on every fragment; 32 shadow-casting point lights is not a "quality setting", it is a slideshow. A scene that exceeds the budget is a load error in the editor, naming the count (per §3.1a) — never a silent runtime cut of 'the first N in scene order'. Light intensity is in physical-ish units: directional intensity is an illuminance multiplier, point/spot intensity is candela-like with shaped falloff `1/(1+d²)` (not physical inverse-square `1/d²`) (`1 / (1 + d²)` shaped falloff, documented in the shader comment, so artists can predict it). Colour is linear RGB, not sRGB — a light colour picked in the editor's colour picker is converted from sRGB to linear on save, and the conversion is a named test.

### 3.3.2 Shadows

Shadow mapping, one technique, done properly: directional light → orthographic shadow camera fitted to the visible scene bounds (computed from the camera frustum, updated when the camera moves, not every frame from scratch); point/spot → single-face perspective shadow map for spot; point lights do not cast shadows in Phase 2 (decided — §3.1a; the cube-map path is cut, not 'only if time permits') and the limitation is documented; a point light that claims to cast a shadow but does not is a bug, a point light documented as non-shadowing is a limitation. Depth format `GL_DEPTH_COMPONENT24`, polygon offset (factor 2.0, units 4.0 (d) — tuned once, recorded in the code comment, not re-tuned per scene), PCF 3×3 filtering, and a normal-bias term to kill acne on curved surfaces. Shadow acne, peter-panning, and edge shimmer are each a named visual test in the reference scene (3.6): the test scene contains a sphere on a plane (acne), a thin pole (peter-panning), and a rotating object (shimmer), and the reviewer signs off each one by looking, not by asserting a number.

### 3.3.3 Fog, sky, and environment

Fog: exponential height fog (`exp2`, density + height falloff) as a scene-level setting in the scene file (`"fog": { "density": 0.02 (d), "colour": [0.5,0.6,0.7] }`), because *Lantern Hall* needs a dark hall with fog more than it needs a skybox. Sky: a procedural gradient sky (zenith/horizon colours, sun disc for the directional light) as a fullscreen background pass — no skybox texture in Phase 2. Environment / IBL (sub-phase 2B-ii, per §3.1a): a single procedural environment (a small cubemap rendered once from the gradient sky, convolved to an irradiance map and a prefiltered specular map with a BRDF look-up texture) — this is the minimum that makes PBR metals look like metal instead of black, and it is the single highest-value lighting feature in the phase. The prefiltered specular map may be deferred to Phase 13 if 2B overruns; in that case metals use the irradiance-only fallback and §3.8's 'IBL probes' acceptance reads as the 2B-ii irradiance probes, with the deferral recorded. It is implemented with a documented approximation (split-sum, Karis 2013) and the shader cites the source. Global illumination in the Lumen sense — real-time bounce light from arbitrary geometry — is **not** Phase 2; it is long-term research (Chapter 20), and Phase 2 ships a light-probe fallback instead: the artist places probe points, the engine bakes irradiance at those points from the scene, and moving objects sample the nearest probes. Baked probes are honest, shippable, and fast; claiming real-time GI in Phase 2 would be dishonest.

### 3.3.4 Culling and draw-call discipline

Frustum culling from each mesh's bounding box (already computed in 3.2.2) against the camera frustum, every frame, in the render system. Back-face culling on, front faces counter-clockwise (OpenGL default — do not change it). Draw-call budget for the example game (d): ≤ 200 draw calls at 1080p on the reference hardware (Chapter 17 defines the hardware), ≤ 2 ms CPU time in the render system, ≤ 8 ms GPU time. These budgets are measured with the profiler from Chapter 17, not guessed. Sorting: opaque front-to-back (to maximise early depth rejection), transparent back-to-front. Instancing is available from the Phase 2 move to OpenGL 3.3 (core since OpenGL 3.1) and is used by particles (Chapter 10, Phase 8B) and vegetation (Chapter 23); *mesh* instancing for repeated static meshes is introduced when the profiler proves it is needed (Phase 13), which owns only measuring whether more instancing is needed.

## 3.4 Sub-phase 2C — Post-processing, 2D sprites, text

Post-processing chain (framebuffer-based, in order): render scene to an HDR framebuffer (`GL_RGBA16F`, depth renderbuffer) → tone mapping (an ACES-style filmic curve, approximating UE5's default (UE5's default is an ACES-approximating, configurable curve applied after a different, EV-based exposure model — not bit-identical to any single published ACES curve), so the reference comparison is meaningful only once the exposure/light-unit conversion is recorded) → exposure (a scene setting, default 1.0) → gamma (sRGB output, handled by the framebuffer's sRGB encoding — enabled explicitly via `GL_FRAMEBUFFER_SRGB`, not relied on as a default — not a shader hack) → optional bloom (threshold + blur + composite, quality-gated) → optional vignette and FXAA (fast approximate anti-aliasing, as the default AA; MSAA is offered as a quality option in Chapter 07, and the fidelity test compares both against the UE5 reference). Each effect is a toggle in the scene/render settings with a named cost, and each can be disabled independently — a post effect that cannot be turned off is a liability when it breaks. Sprites: a `SpriteRenderer` component (a textured quad, always facing the camera or fixed in world space, with a `pixelsPerUnit` setting) for 2D elements, decals, and billboards; a sprite atlas (multiple sprites in one texture, UV rects) arrives with the asset pipeline. Text: signed-distance-field (SDF) font rendering — one font atlas generated from a TTF (DejaVu Sans as the bundled default, licensed freely), SDF shader for crisp scaling, `TextRenderer` component with string, font size, colour, and alignment. Text that is blurry at large sizes or that breaks on non-ASCII (Romanian diacritics ă, â, î, ș, ț must render — test with the string "Școala înțeleaptă" in the golden test) is a failure, not a cosmetic issue.

## 3.5 Worked example — the fidelity reference scene

Phase 2 builds `assets/scenes/reference-pbr.scene.json`, the scene that Chapter 20's fidelity bar is measured against. It contains: a ground plane (roughness 0.9, metallic 0.0, mid-grey albedo); a row of spheres with metallic 0.0→1.0 and roughness 0.0→1.0 in steps (the classic PBR calibration row — the same row UE5's own material examples use, so the comparison is apples-to-apples); a brushed-steel cube; a red plastic sphere; a white emissive lantern; one directional light with shadows (warm, from the upper left) and one cool point light; fog off for the calibration shot and on for the mood shot; the camera at a fixed position `(0, 1.2, 4)` looking at `(0, 0.8, 0)`, FOV 50°. Every fidelity number in Chapter 20 is measured on this scene, from this camera, at 1920×1080, with the same material values in both engines.

## 3.6 Fidelity acceptance — how "matches UE5" is tested (summary; full bar in Chapter 20)

1. **PBR response:** the metallic/roughness sphere row, rendered in this engine and in UE5 with identical material values and lights, compared per-sphere: mean colour difference ΔE* (CIEDE2000) reported per sphere as a diagnostic — no pass threshold until the first measurement exists (ΔE* 5 is clearly visible, not a 'match') — and the ordering (rougher = dimmer/diffuser, more metallic = more tinted reflection) identical.
2. **Lighting/shadow:** shadow edge position reported in px at 1080p on the calibration plane as a diagnostic (2 px is the provisional target, not a pass threshold until the first measurement); no visible acne or peter-panning on the test objects (human sign-off + diff image).
3. **Colour:** a colour-checker plane (24 patches of known sRGB values) rendered and measured: mean/max ΔE* reported as diagnostics (no pass threshold until the first measurement), after the documented tone-mapping and exposure are matched.
4. **Anti-aliasing:** the slanted-edge test (a high-contrast diagonal edge): FXAA and MSAA 4× each reduce edge aliasing (measured as edge-step variance) — the reduction is reported as a diagnostic (≥ 50% is the provisional target, not a pass threshold until the first measurement) — with no visible blur on the text test string.
5. **Frame comparison:** the full reference scene compared against the UE5 reference render with PSNR and SSIM reported as diagnostics only — no pass threshold until the first measurement exists (see Chapter 20 §20.3) on the calibration shot — recorded as the Phase 2 target, with the explicit note that the first measurement will almost certainly fail and the gap is then worked down feature by feature (IBL, tone mapping, shadow bias) rather than by tuning the test.
6. **Performance:** the reference scene at 1080p, High preset: fps and draw calls reported as diagnostics (60 fps / 200 draw calls are provisional targets, not pass thresholds until measured on the reference hardware).

## 3.7 Test cases (Phase 2)

Unit: BRDF helpers (GGX, Fresnel, Smith) against hand-computed values at normal incidence and grazing angle; matrix code (view/projection) against a known camera; sRGB↔linear conversion round-trip; framebuffer sRGB encoding enabled (`GL_FRAMEBUFFER_SRGB`); material JSON defaults. Integration: load the reference scene, render headlessly, assert the golden comparison and the colour-checker ΔE* numbers; render the same scene with shadows on/off and assert the shadowed image is darker under the occluder. Visual: the PBR sphere row, the shadow test objects, the fog on/off pair, the text string with diacritics — each a golden PNG reviewed by a human on first creation. Smoke: the application runs the reference scene for 60 frames without dropping below 30 fps on the developer machine (a smoke threshold, not a benchmark).

## 3.8 Acceptance criteria (per sub-phase — Phase 2 is done when all three lists are green)

**2A done when:** camera (perspective + orthographic), five new primitives (quad, cube, plane, sphere, cylinder — six including the triangle), PBR materials, and textures all work from scene files, with no hard-coded values in `Main`; the original triangle still renders (now as a scene entity with a material, not as special-case code).

**2B done when:** directional + point + spot lights, shadows, fog, procedural sky, and IBL probes (2B-ii: irradiance + BRDF LUT; prefiltered specular per the §3.1a deferral rule) work from scene files; the light budget in §3.3.1 is enforced as a load error.

**2C done when:** the post chain (tone mapping, bloom, vignette, FXAA/MSAA), sprites, and SDF text work from scene files.

**Whole-phase:** the reference scene renders, the fidelity numbers in 3.6 are measured and recorded as diagnostics (even if the first measurement misses the provisional targets — the numbers must exist and the gap must be named, not hidden); all Phase 0–1 tests still pass; draw-call and frame-time budgets for the reference scene are met (d) or the overrun is logged as a known issue with a named owner (the developer) and a next step.

## 3.9 What Phase 2 deliberately does NOT do

No Nanite-style virtualised geometry (long-term research, Chapter 20); no real-time global illumination in the Lumen sense (probes instead); no ray tracing; no terrain system (the subdivided plane is a stand-in, not terrain); no particle system (Chapter 10); no skeletal animation (Chapter 11); no level editor (Chapter 04 — the reference scene is hand-written JSON until then, which is exactly why the format must be good); no clustered/deferred renderer (forward only, with the documented light budget). A deferred renderer is a Phase 13 decision, taken with profiler data, not a Phase 2 guess.

## 3.10 Edge cases and error handling

- **Missing texture / material / mesh:** magenta placeholder + WARN naming the asset id and the entity — never invisible, never a crash.
- **Shader compile failure:** the program falls back to a magenta error shader, the error log is printed in full, and the application keeps running so the developer can fix the shader and hot-reload it (Chapter 13) — a shader error must not require restarting the game to diagnose.
- **Zero-size window / minimised window:** the renderer skips the draw (framebuffer 0×0 is invalid) and does not crash; resize to a valid size resumes rendering. Tested by resizing in the smoke test.
- **Far plane too far / near plane too close:** depth precision loss (z-fighting) is logged as a WARN when `far/near > 10000`, with the recommended values, because z-fighting is otherwise diagnosed as "the renderer is broken" for a week.
- **HDR framebuffer unsupported:** a load-time error naming the driver — the RGBA16F path is the only path in Phase 2 (see §3.1a; if the (c) universality claim there fails on the reference hardware, the LDR fallback is reinstated as a named path).


# 04 — Level Editor / Editor de nivel (Phase 3)

> **Grounding note.** (c) To verify: no external claim is made here beyond the editor's dependence on the UI system (Chapter 08).

## 4.1 Phase 3 goal

Build the in-engine level editor: the same application, launched with `--editor`, opens a window where a level can be built visually, played instantly, and saved — no hand-written JSON, no restart. At the end of Phase 3 a beginner can open the editor, place a floor, four walls, a light, and a player start, press Play, look around from the player start (walking arrives with input in Chapter 06 — Phase 3 Play is a *preview*, see §4.2), press Stop, move a wall, and press Play again, all without touching a file. The editor is a mode of the game, not a second program: it renders the same scene with the same renderer, so what you see in the editor is what you play. That single decision — one renderer, two modes — is what prevents the classic failure where the editor looks different from the game.

## 4.2 Layout — and the UI dependency, fixed

**Decision:** a minimal UI toolkit — `ui-minimal` (button, slider, label, panel, text field) — ships *as part of Phase 3*, before the editor is built on it. The full Chapter 08 screen/HUD system stays in Phase 7. The editor is therefore **not** built on widgets that do not exist yet. **Play scope:** Phase 3 'Play' runs the game camera at the player start with the fixed default camera; walking arrives with input in Chapter 06 — so Phase 3 Play is a *preview*, not a playable game, and the worked example / acceptance test are read with that scope. **Play/Stop restore:** 'byte-identical' applies to the *scene file only* — scripts' runtime state, audio state, physics RNG and particle state are not in the JSON and are not restored byte-identically. **Thumbnails:** thumbnails in `assets/.thumbnails/` are ignored by the asset watcher (Chapter 13), or every thumbnail write would trigger a re-import loop.

**`ui-minimal` — defined (not a hand-wave).** Package `ui.minimal`, in the engine (not the game): five widgets only — `button(id, label) -> boolean` (clicked this frame), `slider(id, label, value, min, max) -> float` (new value), `label(id, text)`, `panel(id, title)` / `endPanel()`, `textField(id, value) -> String`. Immediate-mode, same call convention as Chapter 08 will use (so the Phase 7 replacement is a swap, not a rewrite of every call site); rendering is batched quads + the Chapter 03 SDF font atlas; no theming, no focus model, no gamepad navigation (keyboard/mouse only in Phase 3). Tests: unit — each widget returns the right value for a scripted click/drag/keystroke; integration — the five editor regions render and accept input through `ui-minimal` only (a test fails if editor code imports package `ui` from Chapter 08, which does not exist yet).

## 4.2a Layout — the UE5-like dock (summary; full UE5 experience in Chapter 20)

The editor window is divided into five regions, modelled on the Unreal editor layout because it is the layout most developers already understand, and because Chapter 20 measures the editor against it:

| Region | Position | Contents |
|---|---|---|
| Viewport | Centre, largest | The 3D view of the scene: perspective by default, orthographic top/front/side on demand, grid, gizmo, play controls overlaid at the top |
| Outliner | Top-right | Tree/list of every entity in the scene, by name, with visibility eye-toggle, search box, and selection sync with the viewport |
| Details panel | Bottom-right | Properties of the selected entity: every component, every field, editable in place (numbers, vectors, colours, asset pickers, dropdowns) |
| Content Browser | Bottom | Asset grid: scenes, materials, textures, meshes, audio clips, with folders, search, drag-to-viewport to place |
| Toolbar / menu bar | Top | File (New/Open/Save/Save As), Edit (Undo/Redo), Add (primitive, light, camera, empty entity), Play/Stop/Pause, viewport options, settings |

Panels are dockable in the long term; in Phase 3 they are fixed in this layout with resizable splitters. A fixed layout that works beats a dockable layout that crashes. The editor UI is built with `ui-minimal` (§4.2 above); the full Chapter 08 system replaces it in Phase 7, and the replacement is a tracked task in Phase 7 (ACTION_PLAN Issue 17). Rendering the editor UI with the engine's own UI system, rather than a separate desktop toolkit, keeps one rendering path and lets editor panels be reused in-game (the settings menu is an editor panel with a different skin).

## 4.3 Viewport, camera, and gizmos

**Editor camera:** independent of any game camera. Orbit with middle-mouse drag (or Alt + left-drag), pan with Shift + middle-drag (or right-drag), zoom with the mouse wheel (dolly toward the cursor point, not the screen centre — zooming toward the cursor (SketchUp-style; a design decision — Unreal's editor zoom does not do so in the same way), and zooming toward the centre is the most complained-about editor bug in existence). WASD + QE flies the camera while the right mouse button is held (Phase 3 stand-in: the fly camera reads GLFW input directly; action maps arrive in Phase 5); F focuses the selected entity (frames its bounding box); Home resets to the default view. Camera speed is adjustable (a slider, 0.1×–10×, and `[` / `]` keys). The camera state (position, yaw, pitch, speed) is saved per scene in a sidecar section of the scene file (`"editor": { "camera": {...} }`) that the game loader ignores — editor state must never affect gameplay.

**Gizmos:** translate (arrows X red, Y green, Z blue), rotate (rings), scale (handles), toggled with W / E / R, exactly as in Unreal/Unity, so muscle memory transfers. Dragging an axis constrains movement to that axis; dragging the centre square of the translate gizmo moves in the camera plane. Snapping: hold Ctrl for grid snap (default 0.5 m, configurable 0.1 / 0.25 / 0.5 / 1.0 m), hold Ctrl while rotating for 15° snap, hold Ctrl while scaling for 0.1 steps. Snap settings live in the toolbar, visible at all times, with the current values shown — a snap that is on without the user knowing is a bug report waiting to happen. Gizmo rendering: drawn on top of the scene (depth test off for the gizmo itself, so it is never hidden inside a wall), with hover highlight and a tooltip naming the axis. Picking: click an entity to select it (raycast against mesh bounding boxes, then triangles for the closest hit); click empty space to deselect; Shift-click to add to selection; Ctrl-A to select all; Delete to delete the selection (with undo). Multi-selection shows "N entities selected" in the Details panel and edits common fields (e.g. moving all selected entities by the same delta) — fields that differ across the selection show a mixed-value indicator (`—`), never a misleading single value.

**Viewport options (toolbar dropdown):** shading mode (Lit / Unlit / Wireframe — wireframe is essential for seeing inside a room), grid on/off, snap on/off, show lights, show audio sources, show colliders, show bounds. Each toggle is a checkbox in the menu and a keyboard shortcut, listed in the menu so the user can learn them.

## 4.4 Outliner, Details, Content Browser — behaviour in detail

**Outliner:** entities sorted alphabetically by default, with a search box that filters as you type (matching name substrings, case-insensitive). Each row shows: visibility eye, name, type icon (mesh / light / camera / audio / empty), and a warning dot if the entity has a problem (missing mesh, missing material, dangling parent). Right-click an entity for a context menu: Rename (F2), Duplicate (Ctrl-D, places the copy offset by 0.5 m so it is visible), Delete, Group (creates a parent empty entity — see 4.6), Focus (F), Isolate (hide everything else; toggle). Drag an entity onto another in the Outliner to reparent it (with the same cycle check as the scene loader — a reparent that would create a cycle is refused with a status-bar message, not a crash).

**Details panel:** for the selected entity, one collapsible section per component, in a fixed order (Transform first, then Name, then the rest alphabetically). Each field is the right control for its type: `Vec3` is three number fields with drag-to-change (drag a number left/right to scrub it, like Unreal — this is the single most productivity-relevant editor control, and it must work in Phase 3); colour is a colour swatch that opens a picker with sRGB/linear display and a hex field; asset ids are a text field plus a picker button that opens the Content Browser in pick mode; enums are dropdowns; booleans are checkboxes. Every edit is a command (see 4.5) — there is no code path that changes the scene without going through undo. Numeric fields validate on commit: a non-number reverts to the previous value with a status message; a zero scale is clamped to 0.0001 with a warning (Chapter 02 rule). The Details panel also has Add Component (a dropdown of all registered component types — registration is how a new phase adds its components to the editor without editing the editor) and Remove Component (with a confirmation if the component holds data, e.g. removing a Light deletes its settings).

**Content Browser:** a grid of asset cards (thumbnail, name, type). Thumbnails are rendered once and cached (a 128×128 PNG per asset in `assets/.thumbnails/`, regenerated when the source changes). Drag a mesh from the browser into the viewport to create an entity with that mesh at the drop point (raycast to the ground plane, or to the surface under the cursor); drag a material onto an entity in the viewport to assign it; drag a texture onto a material card to set its albedo map. Double-click a scene to open it (with a "save current scene?" prompt if dirty). Right-click an asset: Rename, Duplicate, Delete (with a usage check — deleting a material used by 12 entities lists them and asks for confirmation), Show in Explorer/Finder, Reimport (Chapter 13; present but disabled until Phase 11, with a tooltip saying so). The browser has a folder tree on the left and a breadcrumb path at the top; search covers file names and asset types.

## 4.5 Undo / redo — the command pattern, done once and used everywhere

Every mutation is a `Command`:

```java
public interface EditorCommand { void execute(); void undo(); String label(); }
public final class UndoStack {
  public void execute(EditorCommand c); public void undo(); public void redo();
  public boolean canUndo(); public boolean canRedo(); public int depth(); public void clear();
}
```

Commands: `MoveEntitiesCommand` (stores before/after transforms for all affected entities — a gizmo drag is one command, not one per frame of the drag; the drag accumulates deltas and commits on mouse release), `SetPropertyCommand` (component, field, before, after), `CreateEntityCommand`, `DeleteEntityCommand` (stores the full serialised entity JSON so undo restores it exactly, including children), `ReparentCommand`, `AddComponentCommand`, `RemoveComponentCommand`. Stack depth: 100 commands (d), configurable; when the stack overflows the oldest command is dropped and the Undo menu shows the label of what will be undone ("Undo Move Wall"). Ctrl-Z / Ctrl-Y (and Ctrl-Shift-Z) work globally in the editor; the Edit menu shows the labels. A command that fails halfway must roll itself back — `execute()` is transactional in the same sense as scene loading: validate first, then mutate. The scene's dirty flag is set by any command execution and cleared by save; closing the editor with a dirty scene prompts "Save changes to <name>? — Save / Don't Save / Cancel" (Cancel aborts the close). Autosave: every 5 minutes (d, configurable) to `assets/scenes/.autosave/<name>.scene.json`, with a "Recovered autosave available" prompt on next open — autosave never overwrites the real file.

## 4.6 Groups, prefabs (light), and duplication

A **group** is an empty entity with children (the `Parent` component from Chapter 02) — no new concept is needed, and the Outliner shows groups with a folder icon. Group operations: Group (Ctrl-G) parents the selection under a new empty; Ungroup restores the children to the group's parent; Duplicate (Ctrl-D) duplicates the whole subtree with new ids. A **prefab** in Phase 3 is deliberately minimal: "Duplicate as linked copy" is NOT in Phase 3 (linked copies, where editing one edits all, arrive with the asset pipeline in Chapter 13, and pretending they exist earlier creates a data model that has to be migrated). What Phase 3 does provide is "Save selection as scene fragment": the selected entities are saved as a `.scene.json` fragment that can be dragged from the Content Browser to instantiate a copy. It is a copy, not a link, and the UI says so.

## 4.7 Play mode — play-in-editor

The toolbar has Play (F5 or the ▶ button), Pause, and Stop (Shift-F5 or ■). **Play** does: save the current scene state in memory (a serialised snapshot, not a file write), switch the viewport to the game camera, enable input, physics, audio, and scripting, and run the game loop in the viewport. The editor UI stays visible around the viewport (Outliner and Details are disabled with a "Playing — Stop to edit" banner, so the user cannot edit a running game into an inconsistent state). **Pause** freezes `dt` at zero but keeps rendering, so the user can inspect a frozen frame. **Stop** restores the in-memory snapshot exactly — every entity position, every component value, exactly as before Play, even if the player knocked a physics object across the room. If Stop does not restore exactly, play mode is broken, and the test for it is: move an entity during play, stop, assert the scene JSON is byte-identical to before Play. Play mode uses the same `Main` loop as the shipped game (the editor calls into it, it does not reimplement it) — a bug that only happens in play mode and not in the shipped game, or vice versa, is a sign the two loops have diverged, and the fix is to merge them, not to patch one.

**Simulate vs Play:** Phase 3 has Play only. "Simulate" (physics runs but the player controller does not possess the camera) is a later editor feature, listed in the backlog, not faked.

## 4.8 Worked example — building the first Lantern Hall room in the editor

1. File → New Scene, name `lantern-hall-01`. The viewport shows the grid and a default directional light.
2. Content Browser → Primitives → drag `cube` into the viewport three times; in Details set scales to `(10, 0.2, 10)` (floor at y = −0.1), `(10, 3, 0.2)` (back wall), `(0.2, 3, 10)` (side wall); use Ctrl-drag snapping at 0.5 m.
3. Add → Light → Point, position `(0, 2.5, 0)`, warm colour, intensity 2, range 8 — the room is lit.
4. Add → Empty, name `PlayerStart`, position `(0, 0, 4)`; this is where the player will spawn (Chapters 06/15 wire it up; in Phase 3 it is a named marker, and the editor shows it as a small icon, not a mesh).
5. Press Play: the viewport switches to the game camera at the player start (in Phase 3 the camera is the fixed default; walking arrives with input in Chapter 06). Press Stop: the room is exactly as before.
6. File → Save. The file `assets/scenes/lantern-hall-01.scene.json` is the deliverable, and it is human-readable.

Time budget for this example, measured with a first-time user in the acceptance test: under 10 minutes from an empty scene to a saved lit room. If it takes longer, the editor is too hard, and the friction — not the user — is the bug.

## 4.9 Test cases and acceptance criteria

Tests: unit — `UndoStack` (execute/undo/redo 100 commands, overflow drops the oldest, a failed command leaves the scene unchanged); `SetPropertyCommand` round-trip; serializer snapshot/restore byte-identical after play; gizmo math (ray-axis intersection, snap rounding at 0.5 m). Integration — open a scene in the editor, create/delete/duplicate entities via commands, save, reload the file in a fresh `Scene`, assert equality; play-stop restores the scene byte-identically. Manual/acceptance — the worked example in 4.8 completed by a person who did not write the editor, in under 10 minutes, with no instruction beyond the toolbar tooltips; the editor never crashes on: deleting the selected entity, undoing a delete, reparenting an entity onto itself, dragging an asset onto empty space, pressing Play with an empty scene, or pressing Play twice.

**Acceptance criteria:** editor launches with `--editor`, shows the five regions, loads/saves `.scene.json`, undo/redo works for every mutation, gizmos + snapping work, play/stop restores the scene exactly, and all Phase 0–2 tests still pass. The editor is allowed to be ugly in Phase 3. It is not allowed to lose work.

## 4.10 What Phase 3 deliberately does NOT do

No terrain editor, no spline/road tool, no animation timeline in the editor (Chapter 11), no material editor (Chapter 03 owns the material format — materials are edited as JSON or via the Details panel's asset picker in Phase 3), no visual scripting editor (Chapter 12), no 3D modelling tools (that is the dedicated modelling chapter, Chapter 14 — the level editor places assets, the modeller creates them), no multi-scene editing, no collaborative editing, no plugin system. The editor edits one scene at a time, with one undo stack, and that is enough for the example game.


# 05 — Audio / Sunet (Phase 4)

> **Grounding note.** (c) To verify: the exact OpenAL Soft / EFX availability on target drivers, and the STB Vorbis bindings in the LWJGL version in use, at implementation time.

## 5.1 Phase 4 goal

Give the engine ears: 3D positional sound, music, sound effects, and a mixer the player can control from the settings menu — all through OpenAL via LWJGL, all data-driven from the scene and from audio assets. At the end of Phase 4, walking through *Lantern Hall* plays footsteps that get louder as you approach, a lantern hums when you are near it, a door creaks when it opens, and music fades between the menu and the game. A game with no sound feels unfinished even when it looks finished; Phase 4 is what makes the example game feel like a place.

## 5.2 Technology choice — OpenAL via LWJGL, and why

LWJGL 3.4.1 already bundles OpenAL (ALC/AL) bindings. There is no new native dependency to add, no second audio library to license, and the API maps directly onto the concepts this engine needs: a device, a context, sources (emitters), buffers (loaded sound data), and a listener (the player's ears). Alternatives considered: Java's `javax.sound` (no 3D positioning, no hardware path, unsuitable), a pure-Java mixer (a large project in itself, and it would still need a low-latency output path), and embedding a C library such as FMOD or Wwise (powerful, but licensed, closed, and a packaging burden on every platform — deferred, possibly forever; record in ADR `0005-audio-openal.md`). OpenAL's limits are known and accepted: it is a relatively low-level API, it does not provide a music sequencer or a DSP graph, and its behaviour varies slightly by driver — so the engine builds its own mixer, music, and effects layers on top of it, and the game never calls OpenAL directly. All audio code lives in package `audio`; the rest of the engine talks to `AudioManager`, `AudioClip`, `AudioSource`, and `AudioBus`.

## 5.3 Architecture

```java
public final class AudioManager {
  public static AudioManager create(AudioConfig config); // opens device, creates context, starts mixer thread
  public AudioClip loadClip(String assetId);              // WAV/OGG, decoded, cached
  public AudioSourceHandle play(String clipId, AudioPlayParams params);
  public void setListener(Vec3 position, Vec3 forward, Vec3 up, Vec3 velocity);
  public void setBusVolume(AudioBus bus, float volume01); // MASTER, MUSIC, SFX, AMBIENT, VOICE
  public float busVolume(AudioBus bus);
  public void pauseAll(); public void resumeAll(); public void stopAll();
  public void update(float deltaTime); // doppler, fading, streaming, listener sync — called once per frame
  public void shutdown(); // stops sources, deletes buffers/sources, destroys context, closes device
}
public final class AudioClip { public String assetId; public int sampleRate; public int channels; public float durationSeconds; }
public final class AudioSource implements Component { // scene component (Chapter 02)
  public String clipAssetId; public float volume = 1f; public float pitch = 1f;
  public boolean loop = false; public boolean spatial = true; public boolean playOnAwake = false;
  public float minDistance = 1f; public float maxDistance = 30f; public float rolloff = 1f;
}
public enum AudioBus { MASTER, MUSIC, SFX, AMBIENT, VOICE }
```

**Threading (decided — one model):** all OpenAL calls happen on one dedicated audio thread, which owns the AL context; `AudioManager.update()` (called on the main thread once per frame) only *enqueues* commands (play/stop/volume/listener) for that thread — it makes no AL calls itself. Decoding happens on a short-lived decode thread for streaming/music. OpenAL Soft's thread-safety for the calls used here is (c) — to verify against the OpenAL Soft docs at implementation; the design does not depend on it, because only the audio thread touches AL. Decoding (WAV/OGG → PCM) happens off the main thread for music and long clips, on load for short SFX. Never decode a 3-minute music track on the main thread during gameplay — that is a hitch the player hears as a stutter.

**Listener:** one listener, attached to the main camera (or the player entity — the same thing in *Lantern Hall*). Position, forward, and up come from the camera each frame; velocity comes from the player controller (for Doppler). If there is no camera, the listener sits at the origin and a WARN is logged once. Doppler factor is configurable (default 1.0, realistic; 0.0 disables it — useful for testing).

## 5.4 The mixer and buses

Five buses, in a fixed hierarchy: `MASTER` is the parent of `MUSIC`, `SFX`, `AMBIENT`, `VOICE`. Effective volume = bus volume × parent volume × source volume × distance attenuation (for spatial sources). Each bus has: volume (0.0–1.0, stored as a float, displayed as a percentage), mute toggle, and a solo-for-debugging flag (editor only). The mixer applies volume changes as short fades (50 ms (d)) so a slider drag does not click. **Ducking:** when a VOICE clip plays, MUSIC ducks to 60% (d) for the duration plus a 0.5 s (d) release — this is the rule that makes dialogue audible over music, and it is implemented in the mixer, not left to each game to remember. **Limits:** at most 32 simultaneous sources (d) (the 32-source budget is a design decision; no OpenAL Soft default is asserted here. 32 is the budget the engine guarantees; the 33rd play request steals the quietest, farthest, non-looping source, and logs at DEBUG — stealing the loudest nearby source would be audible). Priority: `VOICE` > `SFX` (one-shot) > `AMBIENT` > `MUSIC` (streamed, never stolen). Looping sources are never stolen while they are the only instance of their clip.

**Volume law:** volumes are stored linear (0.0–1.0) and converted to decibels for display (`dB = 20·log10(v)`, with 0 mapped to −∞/mute). The settings UI shows percentages; the mixer uses linear. A slider at 50% is not half as loud perceptually (loudness is logarithmic) — the UI therefore uses a squared mapping (slider² = linear volume) so the middle of the slider sounds like half volume. This is a named test: set the slider to 50%, assert the mixer receives 0.25.

## 5.5 3D positional sound

Distance model: inverse-distance clamped (`AL_INVERSE_DISTANCE_CLAMPED`), the OpenAL model that matches the physics intuition (doubling distance roughly halves gain (gain falls approximately as 1/d — power quarters, but OpenAL gain is amplitude), with clamping so a sound at the listener's position does not explode). Per-source: `minDistance` (inside this distance, volume is full), `maxDistance` (beyond this, silent — sources beyond it are not even started, saving voices), `rolloff` (how fast it falls off). Directional sources (a cone: inner angle full volume, outer angle reduced by `outerGain`) are supported for things like a speaking character or a directional speaker, but are optional in Phase 4 — a source with no cone is omnidirectional and that is enough for *Lantern Hall*. Occlusion (sound muffled through a wall) is **not** Phase 4: it needs raycasts against the physics world (Chapter 09) and a low-pass filter per source. Phase 4 documents it as a post-Phase-8 stretch goal, owned jointly by physics raycasts (Chapter 09) and the audio mixer, with the API reserved (`AudioSource.occlusion` — a float the physics system will write, the mixer will read). Reverb: OpenAL EFX reverb, one preset per scene zone ("hall", "corridor", "outdoor", "none"), with parameters (decay time, density, diffusion, gain) stored in the scene file under `"audio": { "reverbPreset": "hall" }`. A scene with no preset gets "none". EFX availability is queried at startup; if the driver lacks EFX, reverb is silently disabled and a WARN is logged once — the game must not fail on a driver without effects.

## 5.6 Music — streaming, looping, transitions

Music is streamed (OGG Vorbis, decoded in chunks, double-buffered) because a 3-minute stereo track at 44.1 kHz is ~30 MB decoded and must never sit fully in memory alongside the rest of the game. Short SFX (≤ 5 s, or ≤ 1 MB decoded) are fully loaded into OpenAL buffers; the threshold is configurable and the loader logs which path each clip took. **Looping:** a music clip has loop points (`loopStartSeconds`, `loopEndSeconds`, default 0 / end) so an intro can play once and the body loops seamlessly — the streaming code seeks to `loopStart` when the playhead passes `loopEnd`, and the seek is sample-accurate (a loop that clicks is a bug, tested with a generated sine-loop clip). **Transitions:** `AudioManager.playMusic(clipId, fadeSeconds)` cross-fades from the current track over the given time (default 1.5 s); menu → game uses 2.0 s, game → win screen uses 1.0 s. A track started with fade 0 starts immediately. **Playlists:** a scene or game state can name a playlist (ordered list of clip ids, shuffle flag, gap seconds) — the menu playlist shuffles, the game playlist is ordered. This is data, in `assets/audio/playlists/*.json`, not code.

## 5.7 Formats, assets, and the audio pipeline

Formats: WAV (PCM 8/16-bit, mono/stereo, any sample rate — resampled to the device rate on load, with the resample logged at DEBUG) and OGG Vorbis (via LWJGL's STB Vorbis bindings, which are already in LWJGL — no new dependency). MP3 is **not** supported in Phase 4 (patent-free now, but the decoder is not in LWJGL and adding one is a Chapter 13 decision). Sample rate: the device is opened at 44100 Hz or 48000 Hz (whichever the driver prefers, logged at startup); all clips are resampled to it. Asset ids: `audio/sfx/footstep-01.wav`, `audio/music/menu-theme.ogg`. The audio asset pipeline (Chapter 13) validates on import: a clip with an unknown format, a sample rate of 0, or a duration of 0 is rejected with a named error; a stereo clip used as a 3D positional source is downmixed to mono with a WARN (OpenAL positional audio requires mono — a stereo positional source is silently non-positional in raw OpenAL, and the engine must not let that happen silently).

## 5.7a Android audio gap (added after review)

LWJGL's OpenAL bindings do not run on Android. The Android port (Chapter 18) therefore needs a second audio backend — OpenAL Soft built for Android, or OpenSL ES / AAudio / Oboe — decided inside Issue 36 (Android audio); no separate spike exists. The 'null device fallback' does not cover 'the backend does not exist on this platform'. This is a to-verify item in Chapter 24 §24.5.

## 5.8 Settings and UI

**Before Phase 7 (UI interim):** audio settings are JSON-only in Phase 4 — edited in `config/user-settings.json`, validated on load; the settings-menu controls in this section (sliders, Test sound buttons) are built in Phase 7 (Chapter 08), and the acceptance 'every audio control exists' is a Phase 7 acceptance, not a Phase 4 one. Audio settings live in the settings menu (Chapter 08, from Phase 7) and in `config/user-settings.json` under `"audio": { "master": 0.8, "music": 0.7, "sfx": 0.9, "ambient": 0.7, "voice": 1.0, "muted": false, "doppler": true }`. Every change applies immediately (no "Apply" button for audio — the user hears the change as they drag) and persists on change (write-through, debounced 500 ms so a slider drag does not write the file 60 times a second). Mute is a separate flag from volume 0, so unmuting restores the previous volumes. The settings screen has a "Test sound" button per bus (plays a short reference clip on that bus) so the user can verify a bus is not accidentally silent. No headphone/speaker toggle is shipped in Phase 4, and no HRTF feature is promised in Phase 4.

## 5.9 Worked example — Lantern Hall soundscape

| Sound | Clip | Bus | Source | Behaviour |
|---|---|---|---|---|
| Footsteps | `footstep-01..04.wav` (random pick, pitch ±10%) | SFX | Player, non-spatial, triggered by the controller every step | Volume 0.5, randomised so it never sounds mechanical |
| Lantern hum | `lantern-hum.ogg` (loop) | AMBIENT | Each lantern entity, spatial, min 1 m, max 12 m | Louder as you approach; stops (fades 0.3 s) when collected |
| Door creak | `door-creak.wav` | SFX | Door entity, spatial, one-shot | Plays on open; if the player is far, the max-distance rule silences it — correct, not a bug |
| Shadow patrol | `shadow-drone.ogg` (loop, low) | AMBIENT | Shadow entity, spatial, max 20 m | The player hears it before seeing it — audio as gameplay information |
| Menu music | `menu-theme.ogg` (loop) | MUSIC | Non-spatial, streamed | Cross-fades to `game-theme.ogg` on Start (2.0 s) |
| Win sting | `win-sting.wav` | SFX | Non-spatial | Plays once on the win screen |
| Collect chime | `collect-chime.wav` | SFX | Lantern, spatial | Pitch rises per lantern collected (1.0, 1.1, 1.25) — a tiny reward curve |

## 5.10 Test cases and acceptance criteria

Unit: volume law (slider 50% → 0.25 linear); bus hierarchy (master 0.5 × music 0.5 = 0.25 effective); distance attenuation at min/max/2×max distances against the inverse-distance formula; loop-point seek on a generated sine clip (no click — assert the waveform is continuous across the loop, sample-level); playlist ordering and shuffle (seeded random, deterministic in test). Integration: load a scene with three spatial sources, move the listener along a path, assert the volumes follow the distance curve; play music, cross-fade, assert the old track stops and the new one is playing; corrupt OGG file → load fails with a named error, game continues without that clip (magenta-equivalent: silence + WARN, never a crash). Manual: listen to the *Lantern Hall* soundscape on headphones and on speakers; verify footsteps, hum, creak, drone, and music are all audible and balanced, and that muting MASTER silences everything while muting MUSIC leaves SFX audible.

**Acceptance:** all of the above pass; the game runs with no audio device (headless CI, or a machine with no sound card) — `AudioManager` falls back to a null device, logs a WARN, and the game plays silently, because a game that crashes without speakers is broken.

## 5.11 What Phase 4 deliberately does NOT do

No occlusion or obstruction, no HRTF in Phase 4, no voice chat, no procedural audio synthesis, no audio editor (volume curves and loop points are JSON until the editor gains an audio panel in a later phase), no MP3, no FMOD/Wwise. The mixer is five buses and a ducking rule, not a DAW.


# 06 — Input / Intrare (Phase 5)

> **Grounding note.** (c) To verify: GLFW gamepad-mapping coverage for the controllers tested, and raw-mouse-motion availability per OS, at implementation time.

## 6.1 Phase 5 goal

Give the player control: keyboard, mouse, and gamepad, through GLFW, with remappable actions, calibration, dead zones, and profiles — so the same game plays on a laptop keyboard, a desktop with a gamepad, and (later, Chapter 18) a touch screen. At the end of Phase 5 the player can walk, look, jump, interact, pause, and remap every action from the settings menu, and a gamepad with a worn stick does not drift the player across the room. Input is the system the player touches every second; a small bug here feels like a broken game, so this chapter is precise about states, edges, and dead zones.

## 6.2 Technology — GLFW, and what it does and does not do

GLFW (already in LWJGL) provides: keyboard state and callbacks, mouse position/buttons/scroll, joystick/gamepad state and connection callbacks, and the standard gamepad mapping (the GLFW gamepad API, which maps many controllers to a standard Xbox-like layout). It does **not** provide: action mapping, remapping UI, dead zones, calibration, or input profiles — the engine builds all of those. It also does not provide touch input on desktop, or the Android touch path (Chapter 18). Raw input vs cooked input: the engine reads GLFW's cooked state each frame (polled, in `InputManager.update()` at the top of the frame, before any system reads input) and derives everything else from it. Polling once per frame, in one place, is what makes "pressed this frame" deterministic: a key pressed and released between two frames is still seen if GLFW's callback recorded it (c) — so the engine uses GLFW callbacks to record edge events into a queue, and the poll drains the queue. A purely polled implementation misses fast taps; a purely callback implementation is hard to order. The hybrid (callback → queue → per-frame drain) is the design, recorded in ADR `0006-input-polling.md`.

## 6.3 Core model — actions, not keys

The game never asks "is Space pressed?". It asks "is Jump pressed?". The mapping from physical inputs to game actions is data:

```java
public final class ActionMap {
  public void bind(String action, InputBinding binding); // e.g. "jump" → Key(SPACE) or GamepadButton(A)
  public void unbind(String action, InputBinding binding);
  public boolean isDown(String action);      // held right now
  public boolean wasPressed(String action);  // went down this frame (edge)
  public boolean wasReleased(String action); // went up this frame (edge)
  public float axisValue(String action);     // −1..1 for analogue actions (move, look)
  public List<InputBinding> bindingsFor(String action);
}
public sealed interface InputBinding permits KeyBinding, MouseButtonBinding, MouseAxisBinding,
    GamepadButtonBinding, GamepadAxisBinding, GamepadHatBinding {
  String describe(); // "Space", "Left Mouse", "Gamepad A", "Left Stick X" — shown in the UI
}
```

**Actions for *Lantern Hall* (the default map, shipped in `config/default-bindings.json`):**

| Action | Type | Default keyboard/mouse | Default gamepad | Notes |
|---|---|---|---|---|
| `move_forward` / `move_back` / `move_left` / `move_right` | Axis (combined) | W / S / A / D | Left stick Y/X | Combined into a 2D move vector, normalised |
| `look` | Axis 2D | Mouse movement | Right stick | Mouse sensitivity setting; gamepad stick has dead zone + response curve |
| `jump` | Button | Space | A (bottom) | Edge-triggered; holding does not re-jump |
| `interact` | Button | E | X (left) | Edge-triggered; the prompt shows the bound key |
| `sprint` | Button (hold) | Shift | Left stick click | Hold, not toggle, by default |
| `pause` | Button | Escape / P | Start | Edge-triggered; Escape also closes menus (stack) |
| `toggle_flashlight` | Button | F | Y (top) | Edge-triggered |

**Axis combination:** `move` is a 2D axis built from four buttons (WASD) or one stick. The combination normalises the vector (diagonal W+D is the same speed as W alone — a game where diagonal movement is √2 faster is a bug, and it is a named test). Keyboard axes are digital (0 or ±1, with optional smoothing — see 6.5); stick axes are analogue (−1..1).

## 6.4 States, edges, and the frame

Per action, per frame, the engine tracks: `down` (held), `pressed` (down now, up last frame), `released` (up now, down last frame). `pressed`/`released` are true for exactly one frame and are cleared at the end of `InputManager.update()`. A system that reads `wasPressed("jump")` in its update and then reads it again later in the same frame gets the same answer — the state is a snapshot, not a live query that changes mid-frame. Mouse position is reported in window pixels and in normalised device coordinates; mouse delta (movement since last frame) is the look input, and it is zero when the cursor is captured and the window loses focus (see 6.7). Scroll wheel is an axis with a per-frame delta. Text input (typing a name, a save slot, a console command) goes through a separate path — GLFW character callbacks into a `TextInput` buffer — so that typing "W" in a text field does not also move the player. When a text field has focus, game actions are suspended (except Pause). This is a named test: focus the rename field, press W, assert the player did not move.

## 6.5 Dead zones, response curves, and calibration

**Dead zone:** the region around a stick's centre where input is ignored. Two shapes, both supported, per axis, configurable per profile:

- **Axial dead zone:** each axis independently ignored below the threshold (simple; can cause diagonal drift on a worn stick).
- **Radial dead zone (default):** the stick's magnitude is ignored below the threshold; above it, the magnitude is rescaled so that the edge of the dead zone maps to 0 and full deflection maps to 1: `out = (mag − dz) / (1 − dz)`, direction preserved. Radial is the default because it matches how sticks actually wear (they drift in a direction, not along one axis).

Default dead zone: 0.15 (d) (15% of full deflection). Range in settings: 0.00–0.50, in steps of 0.01. **Response curve:** after the dead zone, the magnitude passes through a curve — linear (default), or a power curve (`out = mag^1.5` for finer small movements, or `mag^0.8` for a twitchier feel), selectable per profile. **Calibration:** the settings screen has a Calibration panel: it shows both sticks as live dots on a square, the current dead-zone circle, and a "Calibrate" button that, over 3 seconds, asks the user to move each stick in a full circle and press each button, then records the observed centre (rest offset) and maximum deflection per stick. The calibration is stored per device (by GLFW joystick GUID) in `config/input-calibration.json`, so a worn controller's centre offset is compensated every time it is plugged in, and a different controller is not polluted by the first one's calibration. A controller whose rest offset exceeds 0.35 is flagged "stick heavily worn — consider increasing dead zone" in the UI, with a one-click "set dead zone 0.25" suggestion. **Trigger dead zone:** triggers (LT/RT) have their own dead zone (default 0.05 (d)) because they rest at 0, not at centre. **Mouse:** sensitivity 0.1–5.0 (default 1.0), invert-Y toggle, raw mouse motion where the OS provides it (GLFW raw mouse motion, enabled when available, with a fallback note in the log when it is not).

## 6.6 Remapping — the UI and the rules

**Before Phase 7 (UI interim):** remapping is JSON-only in Phase 5 — bindings are edited in `config/input-profiles/*.json`, validated on load; the Controls tab below is built in Phase 7 (Chapter 08), and the acceptance 'every action is remappable' is satisfied in Phase 5 through the JSON files and in Phase 7 through the UI. The settings menu has a Controls tab listing every action, its primary and secondary binding, and a "click to rebind" interaction: click a binding, the row shows "Press a key or button… (Esc to cancel)", the next key/button/axis pressed becomes the binding. Rules, enforced in code and shown in the UI:

- A binding already used by another action produces a conflict dialog: "Space is already bound to Jump. Swap / Replace / Cancel." Swap exchanges the two bindings; Replace unbinds the other action (leaving it unbound, shown in red as "Unbound"); Cancel keeps everything. There is no silent steal.
- Escape cancels a rebind; it is never itself bindable as a game action (Escape is reserved for pause/menu, and the UI says so).
- Mouse movement (look) cannot be bound to a button action, and a button cannot be bound to an axis action — the rebind capture filters by the action's type and shows "Move the stick or press a key…" accordingly.
- Gamepad bindings are stored separately from keyboard bindings for the same action (primary = keyboard, secondary = gamepad, or vice versa — the UI shows both columns). Unplugging the gamepad never unbinds the keyboard.
- **Profiles:** two shipped profiles — `Default` and `Accessible` (larger dead zones, sprint as a toggle, interact on a single large button, reduced look sensitivity). The user can create, rename, duplicate, and delete custom profiles; the active profile is stored in user settings; switching profiles applies immediately. Profiles are files in `config/input-profiles/*.json`, so they can be shared and backed up. The 'Left-handed' profile is a *saved remap*, not a first-class profile (mouse-handedness is hardware).

```json
{ "format": "engine-bindings", "formatVersion": 1, "profile": "Default",
  "actions": { "jump": { "primary": { "type": "key", "code": "SPACE" },
                          "secondary": { "type": "gamepad_button", "button": "A" } },
               "move_forward": { "primary": { "type": "key", "code": "W" } } } }
```

A bindings file with an unknown key name (a keyboard layout difference) loads with a WARN naming the action and leaves that action unbound rather than crashing — and the UI shows it in red so the user can rebind it in seconds.

## 6.7 Focus, capture, and edge cases

- **Mouse capture:** in gameplay the cursor is captured (hidden, locked to the window centre, deltas reported); in menus it is released. Toggling is a single call (`setCursorCaptured(bool)`), and the current mode is always derivable from the game state (playing → captured, paused/menu/editor → released). If the window loses focus while captured, the game auto-pauses (if playing) and releases the cursor — a game that keeps running while the user is Alt-Tabbed away is a bug, and a game that keeps the cursor captured after Alt-Tab is worse.
- **Gamepad connect/disconnect:** GLFW joystick callbacks fire on hot-plug. Connect: log the name and GUID, apply its calibration if one exists, show a toast "Controller connected: <name>". Disconnect mid-game: if it was the active device, fall back to keyboard/mouse, show a toast "Controller disconnected — keyboard active", and never crash on a read of a vanished joystick (every read checks `glfwJoystickPresent` first). The active-device indicator in the HUD/settings shows which device last provided input ("Last input: Gamepad" / "Keyboard").
- **Multiple gamepads:** player 1 is the first connected gamepad; a second gamepad is ignored by the single-player game but listed in settings (multiplayer is a non-goal, but the input system must not crash with two controllers plugged in).
- **Keyboard layouts:** bindings are stored by physical key (GLFW key code, e.g. `GLFW_KEY_W`), not by character, so an AZERTY user who presses the key labelled Z (which is where W is on QWERTY) still moves forward — and the UI displays the key by its current layout label, so the display matches the user's keyboard. This is a named test with a mocked layout.
- **Held keys on focus loss:** when the window loses focus, all held keys are released in the input state (a key held during Alt-Tab must not be stuck down when the user returns).

## 6.7a Queue semantics — press+release in one frame

A press and a release of the *same* key within one frame still set `wasPressed` true for exactly one frame (the press is not lost), and `wasReleased` is also true for that frame; the queue drains in arrival order and both edge flags are latched per frame. The test in §6.8 is extended with this case.

## 6.8 Test cases and acceptance criteria

Unit: dead-zone math (radial: 0.10 in with dz 0.15 → 0; 0.50 in → (0.50−0.15)/0.85 ≈ 0.41; direction preserved); axis normalisation (W+D magnitude 1.0, not √2); edge detection (pressed true for exactly one frame across a scripted frame sequence); conflict detection (binding Space to Interact when Jump has it → conflict reported, no silent steal); calibration centre-offset compensation. Integration: scripted GLFW-level test (or a mocked `InputSource` — the design must allow a fake input source to be injected, so tests do not need a real keyboard) that plays a 10-second scripted walk (forward + look + jump + interact) and asserts the player ends at the expected position. Manual: remap Jump to J, verify the HUD prompt changes to J; unplug the gamepad mid-game and keep playing on keyboard; set dead zone 0.50 and verify a gentle stick tilt does nothing; calibrate a stick and verify drift stops.

**Acceptance:** the full *Lantern Hall* action set is playable on keyboard/mouse and on a standard gamepad; every action is remappable with conflict handling; dead zone + calibration stop stick drift on a worn controller (tested with an injected offset of 0.12); focus loss auto-pauses and releases the cursor; all Phase 0–4 tests still pass.

## 6.9 What Phase 5 deliberately does NOT do

No touch input (Chapter 18, Android), no gesture recognition, no voice input, no multiplayer input (two players, one keyboard), no macro/recording system, no haptic/rumble beyond a single `rumble(strength, seconds)` API for gamepad vibration on events (collect, damage) — rumble is a one-call API in Phase 5, tuned per event later. Input latency measurement (frame-to-photon) is Chapter 17's profiler work, not Phase 5.


# 07 — Video Settings / Setări video (Phase 6)

> **Grounding note.** (c) To verify: `glfwGetVideoModes` behaviour and `jpackage`/display-mode behaviour per OS at implementation time; preset frame rates are measured, not asserted.

## 7.1 Phase 6 goal

Let the player make the game look right on their machine and run well on it, from a menu, without editing a file — and let the game remember the choice. At the end of Phase 6 the settings menu has a Video tab with resolution, display mode, VSync, quality presets, FPS cap, anti-aliasing, and brightness, every change applies immediately (or after an explicit Apply + 15-second revert, where a wrong choice could black-screen the player), and the game starts next time with the same settings. Video settings are where a game earns trust: a game that runs at 20 fps with no way to turn the quality down is a refund, not a settings screen.

## 7.2 The settings model — one source of truth

All video settings live in one class, `VideoSettings`, persisted in `config/user-settings.json` under `"video"`, and applied through one method, `VideoSettings.apply(RenderManager, Window)`. No system reads a video value from anywhere else. Defaults are chosen for a modest laptop (see 7.3), not for the developer's machine.

```java
public final class VideoSettings {
  public int width = 1280, height = 720;
  public DisplayMode displayMode = DisplayMode.WINDOWED; // WINDOWED, FULLSCREEN, BORDERLESS
  public boolean vsync = true; public int fpsCap = 60;   // 30, 60, 120, 144, 0 = unlimited
  public QualityPreset preset = QualityPreset.MEDIUM;
  public int msaaSamples = 0;              // 0, 2, 4, 8 (0 = FXAA instead, see below)
  public boolean fxaa = true; public float brightness = 1.0f; public float fieldOfView = 60f;
  public float renderScale = 1.0f;         // 0.5–1.0, renders at a fraction then upscales
  public boolean bloom = true; public boolean shadows = true; public int shadowMapSize = 1024;
  public enum QualityPreset { LOW, MEDIUM, HIGH, ULTRA, CUSTOM }
}
public enum DisplayMode { WINDOWED, FULLSCREEN, BORDERLESS }
```

**Preset vs custom:** choosing LOW/MEDIUM/HIGH/ULTRA sets every individual value in the table in 7.3. Changing any individual value afterwards switches the preset display to CUSTOM (and the UI says so). Loading a settings file whose values do not match any preset shows CUSTOM. There is no hidden state where the preset says HIGH but shadows are off — the preset is a summary of the values, computed from them, not stored separately.

## 7.3 Quality presets — exact values

| Setting | LOW | MEDIUM | HIGH | ULTRA |
|---|---|---|---|---|
| Resolution | 1280×720 | 1920×1080 | 1920×1080 | 2560×1440 |
| Render scale | 0.75 | 1.0 | 1.0 | 1.0 |
| Shadows | Off | On, 1024 | On, 2048 | On, 4096 |
| MSAA | 0 (FXAA off) | 0 (FXAA on) | 4× | 8× |
| Bloom | Off | On | On | On |
| Fog / particles | Half density | Full | Full | Full |
| Texture quality | Half res (mip bias) | Full | Full | Full + anisotropy 8× |
| View distance / culling | Aggressive (60 m) | 120 m | 200 m | 300 m |
| VSync | On | On | On | Off (cap 144) |
| FPS cap | 30 | 60 | 60 | 144 |

These numbers are starting points (d), tuned against the reference scene (Chapter 03) and the profiler (Chapter 17, the profiling chapter). The tuning rule is: LOW must hold 60 fps on integrated graphics at 720p on the reference scene; ULTRA may drop below 60 on the same hardware and must say so in the UI ("ULTRA — for dedicated GPUs"). A preset that promises performance it cannot deliver is worse than no preset.

## 7.4 Resolution, display modes, and the Apply/revert safety net

**Resolution list:** enumerated from the monitor at startup via GLFW (`glfwGetVideoModes`), plus the current window size; the list shows only modes the monitor supports, sorted by pixel count, with the native resolution marked "(Recommended)". Custom resolutions are not offered in the UI (they are possible in the JSON file for advanced users, and an invalid value there falls back to the previous valid one with a WARN). **Display modes:** WINDOWED (resizable, with the OS title bar, remembers its position); FULLSCREEN (exclusive, `glfwSetWindowMonitor` with the chosen video mode — the mode switch that can black-screen if it fails); BORDERLESS (windowed at the monitor's full size, no decorations — the safest "fullscreen" on laptops with odd drivers). Switching to FULLSCREEN is the one video change that uses **Apply + confirm**: on Apply, the mode changes and a dialog counts down 15 seconds — "Keep these display settings? — Keep / Revert (15…14…)". If the user does nothing, or the game crashes, the old settings are restored on next start (the previous settings are written to `config/user-settings.json.bak` before any display-mode change, and startup restores from the backup if the main file's display mode was never confirmed). This is the standard industry safety net, and it exists because a black screen with no way back is a support nightmare. All other video changes apply live, immediately, as the user changes them in the menu (resolution changes resize the window at once; the user sees the result before leaving the menu).

**Resize handling:** the framebuffer is recreated on resize; the camera aspect ratio, the post-processing framebuffer, and the UI layout all update from the same resize event; a resize to 0×0 (minimised) skips rendering (Chapter 03 rule) and resumes cleanly. The window size in windowed mode is persisted; the window position is persisted on desktop only (on Android there is no window — Chapter 18).

## 7.5 VSync, FPS cap, and frame pacing

VSync (`glfwSwapInterval(1)` on, `0` off) and the FPS cap are independent: VSync on + cap 60 on a 60 Hz monitor is the default; VSync off + cap 60 is for users who want lower latency without tearing protection; cap 0 (unlimited) is allowed but the UI warns "Unlimited — GPU will run hot, fans will be loud". The cap is implemented as a sleep + spin-wait at the end of the frame, measured against the frame timer, with the sleep granularity documented (on Windows the sleep granularity is ~15.6 ms by default on Windows without a timer-resolution request (`timeBeginPeriod`); ~1 ms is only available after such a request, which this plan does not make; the engine does not request a global timer-resolution change, because that affects the whole OS — it accepts ±1 ms of cap imprecision and logs it). **Frame pacing target:** 16.6 ms at 60 fps, with the budget split in the profiler chapter (§17.3). If the frame time exceeds the cap for 30 consecutive frames, a one-time toast suggests lowering the preset ("Performance is below target — try MEDIUM?"), with a button that applies it. The toast appears at most once per session and never during a cutscene or a boss fight — it is gated to the pause menu and the settings screen after the first occurrence. **Brightness:** a gamma/exposure offset (0.5–1.5, default 1.0) applied in the tone-mapping pass, with a calibration image in the settings screen (a row of grey patches from black to white, with the instruction "adjust until the darkest patch is just visible") — the same calibration pattern UE5 and most games use, because a slider with no reference is guesswork. **Field of view:** 50–110°, default 60°, applied live; FOV changes are the classic motion-sickness fix, and the setting is on the Video tab, not buried in an .ini file.

## 7.6 Settings persistence, migration, and corruption

`config/user-settings.json` is the only user-settings file; it holds video, audio (Chapter 05), input (Chapter 06), and language (Chapter 16) sections. Rules: written atomically (temp file + rename, Chapter 02); written on change, debounced 500 ms; validated on load against a schema (unknown keys → WARN, ignored; out-of-range values → clamped with a WARN naming the key, the value, and the clamp; wrong types → the whole section falls back to defaults with a WARN). **Migration:** the file carries `"settingsVersion": 1`; when the engine adds a setting in a later phase, the loader fills in the new key's default and bumps the version on the next save; when it meets a newer version than it understands, it loads what it recognises and warns — it never deletes the file. A settings file that is valid JSON but semantically nonsense (width −400) is handled by clamping, not by crashing. The settings UI always shows the effective values (after clamping), so the UI and the file can never disagree silently.

## 7.7 The Video tab — UI specification

**Before Phase 7 (UI interim):** the Video tab below is a Phase 7 UI; in Phase 6 the values exist in `config/user-settings.json` and apply (see §7.6), and the acceptance 'every control in 7.7 exists' is a Phase 7 acceptance. Layout (top to bottom): Display Mode (3-button segmented control) → Resolution (dropdown, disabled in BORDERLESS with the note "Borderless uses your monitor's resolution") → VSync (toggle) → FPS Cap (dropdown: 30 / 60 / 120 / 144 / Unlimited) → Quality Preset (4 buttons + CUSTOM indicator) → expandable "Advanced" section: MSAA (dropdown), FXAA (toggle, disabled when MSAA > 0, with the note "MSAA and FXAA cannot both be on"), Shadows (toggle + map-size dropdown), Bloom (toggle), Render Scale (slider 50–100%, with the live effective resolution shown, e.g. "Rendering at 1440×810"), Texture Quality (dropdown), View Distance (slider), Brightness (slider + calibration image), Field of View (slider). Footer: current FPS (live, updating once per second), frame time in ms, GPU name (from the GL strings logged at startup), and two buttons: "Reset to Defaults" (with confirmation) and "Apply" (only enabled when a display-mode change is pending; all other changes are already live). Every control has a tooltip explaining what it does in one sentence and what it costs ("Shadows: 2048 maps look sharper but cost ~2 ms on integrated GPUs").

## 7.8 Worked example — a player on a weak laptop

Mara has an integrated-GPU laptop. She installs the game, it auto-detects (see 7.9) MEDIUM, and at 1080p she gets 28 fps. She opens Settings → Video, the footer shows 28 fps / 35 ms. She picks LOW: resolution drops to 720p, render scale 0.75, shadows off, FXAA off — the game now runs at 58 fps. She turns shadows back on (she likes the look) and drops render scale to 0.6; the game holds 50 fps and she is happy. She closes the menu; next week the game starts at exactly those settings. Nothing in that story required a file edit, a restart, or a forum search. That is the acceptance test, written as a story so the developer can feel whether the UI is good enough.

## 7.9 Auto-detection and first-run behaviour

On first run (no user-settings file), the engine runs a 3-second (d) benchmark: it renders the reference scene at 1080p/MEDIUM and measures the average frame time, then picks the highest preset whose measured frame time is under 16.6 ms, with a one-preset safety margin (if HIGH measures 15 ms, pick MEDIUM — the menu scene is cheaper than a real level, and optimism here is punished later). The chosen preset is shown in a first-run dialog ("We detected MEDIUM for your hardware — you can change this anytime in Settings → Video") with Change / Keep buttons. The benchmark result (GPU name, frame time, chosen preset) is logged. Auto-detection never runs again unless the user presses "Re-detect" in the settings footer or deletes the settings file. If the benchmark itself fails (no GL context, a crash), the fallback is LOW + windowed 1280×720, logged as an ERROR, and the game still starts.

## 7.10 Test cases and acceptance criteria

Unit: preset→values mapping for all four presets (every field, no field left at a previous preset's value when switching — a classic bug: switching HIGH→LOW leaves MSAA at 4×); clamping (width −400 → default with WARN; fpsCap 999 → 144; brightness 5.0 → 1.5); settings-version migration (v1 file loads into v2 code, new keys get defaults); CUSTOM detection (change one value after HIGH → preset reads CUSTOM). Integration: apply each display mode in sequence on xvfb (fullscreen may be skipped headlessly — document which parts of the test are headless-safe and which need a real display, and run the real-display part as a manual checklist); resize the window 20 times rapidly, assert no crash and the aspect ratio is correct after each; corrupt the settings file (truncate it, replace a number with a string), start the game, assert it starts with defaults and a WARN. Manual: the weak-laptop story in 7.8, performed on real hardware, timed; the 15-second revert dialog, tested by changing to fullscreen and doing nothing.

**Acceptance:** every value in 7.7 exists in JSON and applies (in Phase 6); every control in 7.7 exists in the UI (Phase 7 — see the interim note in §7.7), applies live (or via the revert dialog for display mode), persists across restarts, survives a corrupt settings file, and the first-run benchmark picks a preset that holds ≥ 60 fps (16.6 ms, the §7.9 bar) on the reference scene on the test hardware. All Phase 0–5 tests still pass.

## 7.11 What Phase 6 deliberately does NOT do

No per-monitor HDR settings, no ray-tracing toggles, no DLSS/FSR upscaling (upscaling is a Phase 13 research item, and the render-scale slider is its honest predecessor — a fixed-fraction upscale, not a temporal reconstruction), no multi-monitor support, no colour-blind modes (those are Chapter 16, accessibility), no dynamic resolution (automatic render-scale adjustment is Phase 13, after the profiler exists to drive it).


# 08 — UI System / Interfață utilizator (Phase 7)

> **Grounding note.** (c) To verify: no external UI library is claimed; the SDF font pipeline is the Chapter 03 proposal.

## 8.1 Phase 7 goal

Build the UI system that every menu, HUD, dialog, and editor panel is made of: buttons, sliders, text, layouts, and screens, rendered by the engine itself, navigable by mouse, keyboard, and gamepad, and localised from the start. At the end of Phase 7 the game has a main menu, a pause menu, a settings screen (Video/Audio/Controls), a HUD (lantern count, timer, interaction prompt, crosshair/dot), and win/lose screens — all built from the same widgets, all using the same font pipeline, and none of them hard-coded as one-off OpenGL draws in `Main`.

## 8.1a imgui-java spike (S4, before building in-house)

Before building a UI toolkit in-house, evaluate **imgui-java** (a Java Dear ImGui binding on LWJGL) as a spike (see ACTION_PLAN spike S4): a proven immediate-mode toolkit versus a from-scratch widget set + focus model + gamepad navigation + text input + clipboard. Record the evaluation in ADR 0007. If in-house, cut the widget catalogue to the six widgets the menus actually need: label, button, toggle, slider, text field, and panel/window. `Ui.button(id, text)` returns click state; `toggle`/`slider` return the *new value* — that is the one convention: value widgets return the new value, action widgets (button) return whether activated this frame. `GameState` gains `CUTSCENE` in Phase 9 (Chapter 11 §11.6) — the enum is extended later, stated here so it is not a surprise.

## 8.2 Technology — immediate-mode vs retained, and the decision

Two architectures were considered. **Retained-mode** (a tree of widget objects that persist, receive events, and invalidate) is what desktop toolkits and Unreal's UMG do; it is powerful for complex editor panels but heavy to build correctly (focus management, invalidation, layout passes). **Immediate-mode** (the UI is rebuilt every frame from code — `if (button("Start")) startGame();` — in the style of Dear ImGui) is far simpler to implement on top of the existing renderer, trivially supports the editor's Details panel (which rebuilds from the selected entity every frame anyway), and has no stale-widget bugs, because there are no widgets that persist. **Decision: immediate-mode, in the style of Dear ImGui.** The implementation (in-house in package `ui` vs imgui-java) is decided by spike S4 and recorded in ADR 0007 (§8.1a). Record in ADR `0007-ui-immediate-mode.md`, with the explicit revisit condition: if the editor ever needs a complex retained widget (a node graph for visual scripting, Chapter 12), that widget is built as a retained island inside the immediate-mode frame, not as a reason to rewrite the UI system. The UI renders in screen space after the 3D scene, in a single draw call per layer where possible (batched quads + one font atlas), with clipping rectangles for scrollable panels.

## 8.3 Widget catalogue (Phase 7 ships these six)

| Widget | API sketch | Behaviour |
|---|---|---|
| `label(text)` | `Ui.label(String)` | Text, wrapping, alignment, colour |
| `button(text)` | `boolean Ui.button(String id, String text)` | Returns true on the frame it is clicked; hover/pressed/disabled states; keyboard focus ring |
| `toggle(label, value)` | `boolean Ui.toggle(String id, String label, boolean v)` | Checkbox + label; returns the new value |
| `slider(label, min, max, value)` | `float Ui.slider(String id, String label, float min, float max, float v)` | Draggable; shows the numeric value; keyboard arrows adjust when focused |
| `textField(label, buffer)` | `String Ui.textField(String id, String label, String v)` | Text input, cursor, selection, clipboard (Ctrl-C/V/X where the OS provides it) |
| `panel / window(title)` | `boolean Ui.beginWindow(String id, String title)` | Draggable title bar, close button, scrollable content, collapsible |

Every widget takes a stable string `id` (not just a label) so two buttons with the same text ("Delete") in different panels do not collide, and so the id can be used for UI testing and for localisation keys. Layout is explicit and simple: vertical stacking by default, `sameLine()` to place the next widget beside the previous one, and a small set of containers (columns, groups). There is no constraint solver in Phase 7 — a constraint layout is a later luxury, and a game menu does not need one. Anchoring: a widget can be anchored to a screen edge or centred, with offsets in pixels and in fractions of the screen size, so the menu works at 720p and at 4K. DPI: all sizes are in logical pixels, scaled by the window's content scale (`glfwGetWindowContentScale`) — a 16 px font on a 200% display renders at 32 physical pixels, and the UI never becomes unreadably small on a HiDPI laptop.

## 8.4 Navigation — mouse, keyboard, gamepad, and focus

**Mouse:** hover highlights, click activates, drag works on sliders and window title bars, scroll wheel scrolls the panel under the cursor. **Keyboard:** Tab / Shift-Tab moves focus between widgets in a panel (in a documented order — the order the widgets are created, top to bottom); Enter/Space activates the focused button or toggle; arrow keys adjust the focused slider; Escape closes the topmost popup/dialog or goes back one screen. The focused widget always has a visible focus ring (2 px, accent colour) — a UI where you cannot tell what is focused is unusable on keyboard alone. **Gamepad:** D-pad / left stick moves focus, A activates, B goes back, and the same focus ring is shown. The gamepad focus model is identical to the keyboard model (one focus, moved by directional input), so there is one code path, not two. **Focus rules:** only one widget has focus at a time per screen; opening a dialog moves focus into it and traps it there until the dialog closes; closing a dialog returns focus to the widget that opened it. The HUD (in-game) is not focusable — it is display-only, except for the interaction prompt, which is not a widget the player navigates.

## 8.5 Screens and flow — the state machine

```java
public enum GameState { MAIN_MENU, PLAYING, PAUSED, SETTINGS, WIN, LOSE, LOADING }
public final class ScreenManager {
  public void show(GameState state); public GameState current();
  public void push(GameState overlay); public void pop(); // pause over playing; settings over pause
}
```

Flow: boot → LOADING (brief, shows the logo + progress bar while the menu scene loads) → MAIN_MENU (Continue if a save exists, New Game, Settings, Quit; the menu shows the menu scene as a live 3D background — the *Lantern Hall* hall, slowly orbiting camera, which is the cheapest way to make a menu feel like a game and not a form) → PLAYING (HUD visible, cursor captured) → PAUSED (Escape: Resume, Settings, Save & Quit to Menu) → SETTINGS (tabs Video/Audio/Controls/Language; Back returns to wherever it was opened from — the back stack is what `push/pop` is for, and a settings screen that forgets whether it came from the menu or from pause is a bug) → WIN (time, lanterns, best time, Play Again, Menu) / LOSE (Retry, Menu). **Transitions:** screens fade (200 ms, black overlay alpha 0→1→0) so a cut is never a jarring flash; the fade is a UI animation, not a loading screen. **Quit:** on desktop, Quit asks for confirmation if a game is in progress and unsaved ("Quit without saving?"); on Android the Quit button is hidden (Android apps do not quit — Chapter 18).

## 8.6 HUD — what the player sees while playing

The HUD is deliberately sparse: top-left, three lantern icons (filled as lanterns are collected, with a small scale-pop animation on collect); top-right, the timer (`mm:ss`, counting up, with best time in smaller text underneath after the first win); centre, a small dot (not a crosshair — there is no shooting) that expands into an interaction prompt ("Press E — Light Lantern") when the player is near an interactable, showing the currently bound key for Interact (read from the action map, Chapter 06, so remapping updates the prompt automatically); bottom-centre, transient messages ("The door is locked — find 3 lanterns", fading after 3 s); bottom-left, a controls reminder that fades out after the first 30 seconds of the first level ("WASD move — Mouse look — E interact"). Damage/vignette: when the shadow touches the player, a red vignette pulses once — the only health feedback the game needs, because there is no health bar in *Lantern Hall* (one touch = caught = lose screen, with a 0.5 s slowdown first so the player understands what happened). The HUD scales with the screen (anchors, 8.3) and is hidden in screenshots (F12 toggles the HUD off/on (a toggle, not a one-frame hide — a one-frame hide would not survive the screenshot being taken a frame later)).

## 8.7 Fonts, text, and localisation readiness

Fonts use the SDF pipeline from Chapter 03: one atlas per font/size-class (UI font at 16/24/32 px logical, generated from the same TTF), with Romanian diacritics (ă â î ș ț, and their capitals) in the atlas — the golden text test from Chapter 03 is re-run here with the UI font. **Text is never hard-coded in a widget call as a final string in the shipped game:** every user-visible string goes through `I18n.tr("menu.start")`, with the English table in `assets/i18n/en.json` and the Romanian table in `assets/i18n/ro.json` (Chapter 16 fills in the full system; Phase 7 wires the lookup so no string is left untranslatable by accident). A missing key renders as `!menu.start!` in a visible colour in debug builds (so a missing translation is seen immediately) and falls back to English in release builds. Text rendering supports: left/centre/right alignment, wrapping at a width, ellipsis for overflow in a fixed-width label, and a minimum font size (text never scales below 12 px logical — if it does not fit, it wraps or the panel scrolls, it does not shrink into illegibility). Right-to-left languages are out of scope for Phase 7 (noted, not faked).

## 8.8 Theming — one theme, done well

One theme, defined in `assets/ui/theme.json`: colours (background, panel, accent, text, muted, danger, success), corner radius (4 px), border widths, font sizes, spacing (8 px base unit), and the focus-ring colour. The editor uses the same theme with a darker variant (`theme-editor.json`, same keys, different values) so the editor and the game feel like one product. A theme is data, not code: changing the accent colour is a JSON edit and a restart, not a recompile. The theme file is validated on load (a missing key falls back to a hard-coded default with a WARN, so a typo does not produce an invisible button).

## 8.9 Worked example — the pause menu, start to finish

The player presses Escape. `ScreenManager.push(PAUSED)`: the game loop stops advancing `dt` (the world freezes), the cursor is released, a 200 ms fade darkens the scene, and the pause panel appears centred: title "Paused", buttons Resume / Settings / Save & Quit to Menu, and a footer showing the current level, time, and lanterns. The player clicks Settings → the settings screen pushes on top (tabs Video/Audio/Controls/Language, Back button). The player drags the Master volume slider → the volume changes immediately (Chapter 05) and the change is persisted. The player presses Escape → settings pop, back to pause. The player presses Escape again → Resume, the fade reverses, the cursor is captured, `dt` resumes. Total code for this flow: the screen manager, the pause screen (one function, ~60 lines of immediate-mode calls), and the settings screen (one function per tab). That is the point of immediate-mode UI: a screen is a function, and it is short.

## 8.10 Test cases and acceptance criteria

Unit: layout math (anchoring at 720p vs 4K gives the same relative positions); slider value mapping and clamping; focus traversal order for a scripted widget list; `I18n.tr` fallback (missing key → `!key!` in debug, English in release). Integration: drive the UI with a scripted input source (the same fake-input injection as Chapter 06): open the menu, click New Game, assert the state is PLAYING; pause, open settings, change the resolution, assert `VideoSettings` changed; press Escape three times, assert the state returns to PLAYING. Visual: golden screenshots of the main menu, pause menu, settings Video tab, and HUD at 1280×720 and 1920×1080, reviewed by a human on first creation and compared in CI thereafter (the same golden mechanism as the triangle). Manual: play *Lantern Hall* with keyboard only (no mouse), then with gamepad only, and complete the menu → game → pause → settings → resume → win flow without touching the mouse.

**Acceptance:** all screens in 8.5 exist and flow correctly; the HUD shows the right information and the interaction prompt shows the remapped key; keyboard-only and gamepad-only navigation work end to end; Romanian diacritics render in the UI; all Phase 0–6 tests still pass.

## 8.11 What Phase 7 deliberately does NOT do

No node-graph editor, no animation timeline UI, no rich text (bold/italic/links in one label), no drag-and-drop between panels (except the editor's Content Browser, which is Chapter 04), no IME/complex text input for CJK languages, no UI animations beyond fades and the lantern pop (a full animation system for UI is a later polish phase, driven by what the game actually needs).


# 09 — Physics Engine / Motor de fizică (Phase 8)

> **Grounding note.** (c) To verify: Jolt bindings' current versions, maintenance status, and platform coverage, and JBullet's maintenance status, before relying on any of them; see Chapter 24.

## 9.1 Phase 8 goal — and the 2026 technology decision

Build (or integrate) a physics engine that is correct, deterministic, fast, and debuggable: rigid bodies, colliders, gravity, joints, raycasts, and a character controller, running on a fixed timestep, with a visual debug view in the editor. The first decision is build vs buy, and it is taken honestly, with 2026 options evaluated — not by defaulting to "write our own" because it sounds more impressive.

## 9.2 Build vs buy — the honest evaluation (2026)

| Option | What it is | Pros | Cons | Verdict |
|---|---|---|---|---|
| **JBullet** (Java port of Bullet 2.x) | Java port of Bullet, 3D rigid bodies, convex/compound shapes, constraints | Real 3D, proven algorithms, no native dependency in the Java port | Ageing port (last major activity years ago), incomplete vs modern Bullet, performance below native Bullet, sparse 2026 maintenance | **Evaluated, not chosen** — see 9.3 |
| **Native Bullet / jolt-jni by Stephen Gold (per-platform JVM artifacts, 8.0.0 — coordinates in the decision paragraph below; no `jolt-jni-*` wildcard artifact exists)** | Modern C++ engines (Jolt is the 2023–2026 industry standard for games, used by Horizon Forbidden West; Bullet 3.x native) exposed to Java | Best performance and correctness in 2026, Jolt is actively developed, deterministic, excellent character controller and broadphase | JNI complexity, native binaries per platform (Windows .dll, Android .so, macOS .dylib), packaging burden (Chapter 18), debugging across the JNI boundary | **Long-term target for 3D** — adopt when the packaging pipeline (Phase 14) can carry natives |
| **Custom AABB + sphere engine (own code)** | Hand-written broadphase (sweep-and-prune / spatial hash), AABB/sphere/capsule narrowphase, impulse solver | Full control, zero dependencies, deterministic by construction, easy to debug, perfect for *Lantern Hall* (a walking player, boxes, a patrolling shadow) | Not a general engine: no convex meshes, no stable stacking of many bodies, no joints beyond the simplest | **Build this first (Phase 8A)** |

**Decision (two stages, recorded in ADR `0008-physics.md`):** Phase 8A builds the custom engine for the shapes the example game actually needs (AABB, sphere, capsule, plane; a player character controller; raycasts; trigger volumes). Phase 8B, only when a game needs it (stacking, joints, convex meshes, vehicles), integrates **jolt-jni by Stephen Gold (per-platform artifacts, e.g. `jolt-jni-Windows64:8.0.0` — no `jolt-jni-*` wildcard artifact exists)** as the 3D engine, with the custom engine kept as the lightweight path for simple scenes. JBullet is evaluated and **not** chosen as the long-term 3D engine, because in 2026 it is a maintenance risk: adopting a stalled port as the foundation of a multi-year engine is a liability, however convenient it looks on day one. The custom engine's API is designed so the Jolt integration can sit behind the same `PhysicsWorld` interface — the game code never knows which solver is underneath.

## 9.3 Architecture — one interface, two solvers

```java
public interface PhysicsWorld {
  BodyId createBody(BodyDef def); void destroyBody(BodyId id);
  void addCollider(BodyId id, ColliderShape shape);
  void step(float fixedDt); // fixed timestep only — never called with a variable dt
  RaycastHit raycast(Vec3 from, Vec3 to, RaycastFilter filter);
  boolean overlap(BodyId a, BodyId b); List<CollisionEvent> drainEvents();
  void setGravity(Vec3 g); Vec3 gravity();
  void debugDraw(DebugDraw draw); // wireframes for the editor debug view
}
public final class BodyDef {
  public BodyType type; // STATIC, KINEMATIC, DYNAMIC
  public Vec3 position; public Vec3 rotationEuler; public float mass = 1f;
  public float restitution = 0f; public float friction = 0.5f; public boolean isTrigger;
  public int collisionLayer; public int collisionMask; // which layers this body collides with
}
public sealed interface ColliderShape permits BoxShape, SphereShape, CapsuleShape, PlaneShape {
  // Box: half extents. Sphere: radius. Capsule: radius + height. Plane: normal + distance.
}
public final class CollisionEvent { public BodyId a, b; public Vec3 point, normal; public float impulse; }
public final class RaycastHit { public BodyId body; public Vec3 point, normal; public float distance; }
```

**Layers and masks:** 32 layers, named in `config/physics-layers.json` (`0 Default, 1 Player, 2 Enemy, 3 Trigger, 4 World, 5 Pickup, …`). A body's mask is a bitmask of the layers it collides with; triggers never generate a physical response, only events. The default matrix is: everything collides with World; Player collides with World/Enemy/Pickup(trigger)/Trigger; Enemy collides with World/Player. A layer matrix that is wrong is a game that falls through the floor or cannot pick anything up — so the matrix is shown as a grid in the editor's Physics settings, and a body whose mask collides with nothing logs a WARN at scene load ("Entity X collides with no layers — is that intended?").

## 9.4 Fixed timestep, determinism, and the accumulator

Physics runs at a **fixed 60 Hz** (`FIXED_DT = 1/60`), driven by the standard accumulator in `Main`:

```java
accumulator += min(frameDt, 0.1f); // clamped, Chapter 02
while (accumulator >= FIXED_DT) { physicsWorld.step(FIXED_DT); accumulator -= FIXED_DT; }
```

Rendering interpolates between the previous and current physics states (`alpha = accumulator / FIXED_DT`) so the picture is smooth even when the render rate is not 60 Hz — without interpolation, a 144 Hz display shows a 60 Hz simulation as judder, and the fix is interpolation, not running physics at 144 Hz. **Determinism:** given the same scene, the same inputs, and the same fixed-step count, the simulation must produce bit-identical positions. Rules that guarantee it: fixed `dt` (never variable), no `Math.random` inside the solver (randomness lives in the game, seeded, outside the solver), no iteration over a hash map with unspecified order (bodies are stored in insertion-order lists), no floating-point use of wall-clock time, and a single-threaded solver in Phase 8 (multithreading the solver is a Phase 13 optimisation, and it must preserve determinism or it does not ship). Determinism is tested: run the same 10-second scripted scene twice, hash the positions each step, assert identical hashes. Determinism is what makes replays, network play (later, if ever), and bug reproduction possible — a physics bug you cannot reproduce is a physics bug you cannot fix.

## 9.5 Rigid bodies, gravity, joints, and the solver (custom engine, Phase 8A)

**Bodies:** STATIC (infinite mass, never moves — floors, walls), KINEMATIC (moved by the game, e.g. a moving platform or a door, pushes dynamics but is not pushed), DYNAMIC (mass, velocity, forces, gravity). Gravity is a world vector, default `(0, −9.81, 0)` m/s², settable per scene (a moon level wants −1.62). **Integration:** semi-implicit Euler (update velocity from forces, then position from the new velocity — stable for the step sizes used, unlike explicit Euler), with linear and angular damping. **Collision detection:** broadphase sweep-and-prune on AABBs (sorted by min-X each step, insertion sort — nearly sorted from the previous frame, so it is cheap), narrowphase per shape pair (AABB–AABB, sphere–sphere, sphere–AABB, capsule treated as a swept sphere, plane as a half-space). **Resolution:** sequential impulses with Baumgarte stabilisation (a small positional correction each step so penetrating bodies separate instead of sinking), friction as a Coulomb model (static vs dynamic friction, with the friction coefficient from the material pair — the pair's combined friction is the geometric mean √(μ₁·μ₂) of the two coefficients (Box2D's `b2MixFriction` convention, and Jolt's default), documented), restitution (bounciness, 0 = no bounce, 1 = perfectly elastic, clamped to ≤ 0.9 in the editor with a note "higher values are unstable"). **Sleeping:** a dynamic body whose linear and angular velocity stay below thresholds for 0.5 s goes to sleep (skipped by the solver until a collision or a force wakes it) — a room full of settled boxes must cost ~0, and the sleep/wake transitions are events the game can observe. **Joints (Phase 8A, minimal):** a fixed joint (weld two bodies) and a hinge joint (one rotational axis, with limits) — enough for a door and a drawbridge. Ball-and-socket, spring, and slider joints arrive with Jolt (8B) and are not faked in the custom solver. **Raycasts:** against all colliders (or a filtered subset by layer), returning the closest hit with point/normal/distance; used by the player controller (ground check), the editor (picking, Chapter 04), weapons/ interaction (line-of-sight), and audio occlusion (later). A raycast that starts inside a collider returns the exit point with a flag — documented, because "raycast from inside a wall returns nothing" is a bug that wastes days.

## 9.6 Character controller — the part the player feels

The player is **not** a dynamic rigid body with forces. A force-driven player slides, tips over, and climbs stairs badly. The player is a **capsule + kinematic controller**: each fixed step, the controller takes the desired move vector (from input, Chapter 06), moves the capsule, and resolves collisions by sliding along surfaces (move, then push out of penetration along the contact normal, repeat up to 3 iterations). Features: ground detection (a short downward raycast + contact normal check — ground is a surface whose normal is within 45° of up; steeper is a wall, and the player slides down it); step-up (automatically steps over obstacles ≤ 0.3 m, so a door threshold does not stop the player); slope limit (45°, configurable); jumping (vertical velocity set on jump, gravity applied, coyote time 0.1 s — the player can jump for 0.1 s after leaving a ledge, because that forgiveness is what makes a platformer feel good, and it is a named, tested value); landing (a small camera dip, not a physics event); and crouching (capsule height halves, speed halves — reserved, implemented when a level needs it, not before). The controller's parameters live in a `CharacterController` component (`walkSpeed 4 m/s, sprintSpeed 7 m/s, jumpVelocity 5 m/s, stepHeight 0.3 m, slopeLimit 45°`) so a level designer tunes them without code. **The shadow (enemy) uses the same controller** with a different speed — one controller, two users, which is the proof the controller is a system and not a player hack.

## 9.7 Editor tooling — physics debug view

In the editor viewport, View → Show Physics draws: every collider as a wireframe (green = static, blue = dynamic, yellow = kinematic, red = trigger), the broadphase AABBs (toggleable), contact points as small crosses with normals as lines, the player capsule, and raycasts fired this frame as lines (hit = red endpoint, miss = green). The debug view also has a panel (Details → Physics) showing, for the selected body: type, mass, velocity (live, updating), sleeping state, layer/mask, and a "wake" / "sleep" button. Physics can be paused in the editor independently of play mode (a "Step" button advances one fixed step — the single most useful debugging tool in physics, because it turns a fast bug into a frame-by-frame story). A scene with a body that falls forever (no floor under it) is caught by a "kill plane": any dynamic body below y = −50 is destroyed (or respawned at its start, for the player) and an event is logged — a body falling forever is a bug, and the kill plane turns it into a visible event instead of a silent leak of solver time.

## 9.8 Performance budgets (Phase 8A, custom engine) — all (d) until re-baselined on the reference hardware (see §17.2a)

| Scene | Budget |
|---|---|
| 100 dynamic bodies, 200 static colliders, 60 Hz | ≤ 1.5 ms CPU per fixed step on the reference hardware |
| 1 player + 1 enemy controller + 20 triggers | ≤ 0.3 ms per step |
| Broadphase, 500 AABBs | ≤ 0.2 ms per step |
| Raycasts, 100/frame (picking, AI, interaction) | ≤ 0.2 ms per frame |

Measured with the profiler (profiling chapter), on the reference hardware, with the debug view off (debug drawing is not free and is never measured as part of the budget). If the custom engine exceeds these budgets on a realistic *Lantern Hall* scene, that is the trigger to bring Phase 8B (Jolt) forward — the budget, not enthusiasm, decides.

## 9.9 Test cases and acceptance criteria

Unit: AABB overlap (including edge-touching — touching counts as overlap, documented); sphere–AABB closest-point; impulse resolution (a ball dropped from 1 m onto a plane with restitution 0.5 rebounds to ~0.25 m, within 5%); friction (a box on a 25° slope with friction 0.5 does not slide; with friction 0.1 it does); determinism (same script twice → identical hashes); fixed-step accumulator (a 100 ms frame produces exactly 6 steps, not 5 or 7). Integration: the *Lantern Hall* scene — the player walks the full route, climbs the step, jumps the gap, opens the door, without falling through the floor or getting stuck on a wall corner (a dedicated "walk the level" scripted test, with waypoints, that fails if the player ever penetrates a wall by > 1 cm or falls below the floor). Manual: the physics debug view on, play the level, verify every collider's wireframe matches its mesh; push a box off a ledge and watch it sleep on the floor.

**Acceptance:** the player controller walks, jumps (with coyote time), steps up, and slides along walls; a dynamic box falls, lands, and sleeps; raycasts hit and miss correctly; determinism holds over 10 s; the debug view shows the truth; all Phase 0–7 tests still pass.

## 9.10 What Phase 8 deliberately does NOT do

No convex-mesh colliders, no cloth, no soft bodies, no vehicles, no ragdolls, no destruction/fracture, no fluid simulation, no multithreaded solver, no networked physics. Those are Phase 8B / later, gated on a game that needs them and on the Jolt integration. A physics engine that does boxes, spheres, capsules, and a good character controller perfectly is worth more than one that does everything badly.


# 10 — Particle Engine / Sistem de particule (Phase 8B, alongside Physics)

> **Grounding note.** (c) To verify: compute shaders require OpenGL 4.3 and are therefore *not* available on this target — that limit is stated in the chapter and must be re-checked if the minimum OpenGL version ever changes.

## 10.1 Goal

Give the engine fire, smoke, sparks, rain splashes, magic, dust, and lantern glow — a particle system that is fast enough to run thousands of particles at 60 fps, editable as data (JSON), and honest about what the OpenGL version allows. Particles are the cheapest way to make a scene feel alive: a static hall with dust motes in a light shaft feels inhabited; the same hall without them feels like a render. Phase 8B (the second half of Phase 8) delivers GPU particles, emitters, forces, collision, sorting, and LOD.

## 10.2 2026 technology — what is realistic in OpenGL 3.3 core

The project targets OpenGL 3.3 core (Chapter 00) and moves to 3.3 in Chapter 03. That constrains the particle design, and the plan states the constraint plainly instead of promising features the API cannot deliver:

- **Compute shaders require OpenGL 4.3.** They are **not available** on the 3.3 target. Any plan that says "GPU particles via compute shaders" on this target is wrong. The honest 2026 design is therefore: **CPU simulation + GPU instanced rendering** as the default path (simulate on the CPU in a tight, cache-friendly loop; upload per-particle data once per frame; draw all particles of one emitter in one instanced draw call), with a **transform-feedback path** as the performance upgrade (OpenGL 3.0+ transform feedback lets the GPU integrate positions from the previous frame's buffer without a CPU round-trip — a real GPU particle path that works on 3.3, at the cost of more complex buffer management), and **compute shaders as a Phase 13 research item** gated on moving the minimum OpenGL version to 4.3 (a decision that drops older hardware, and must be taken with the publishing chapter's hardware survey, not casually). The engine abstracts this: the game and the editor talk to `ParticleSystem`/`Emitter`; the backend (`CpuParticleBackend`, `TransformFeedbackBackend`, later `ComputeBackend`) is chosen by capability and by the quality preset.
- **Instancing is core since OpenGL 3.1, so it is available on the OpenGL 3.3 target** (`glDrawArraysInstanced` / `glVertexAttribDivisor` for instanced attributes) — available after the Chapter 03 move to 3.3.
- **2026-era techniques that ARE available and are used:** GPU instanced quads with per-instance attributes (position, size, rotation, colour, UV offset); soft particles (depth-texture fade at intersections, so a smoke puff does not clip hard through a wall); sorting by depth for transparency (see 10.5); sub-emitters (a firework particle spawns sparks on death); trails (a particle leaves a ribbon — implemented as a short-lived trail emitter, not as a separate system); and vector-field / curl-noise forces computed on the CPU per particle (cheap for thousands of particles, and the noise is a precomputed 3D texture sampled in the vertex shader on the transform-feedback path).

## 10.2a Wind de-cycle

Particles do **not** depend on weather wind. Wind is a `core` value — a `WindProvider` interface in `core`, implemented by weather (Chapter 21) when it exists and defaulting to zero before then. Weather reads the particle *interface*, not the other way round. The PHYSICS_WORLD collision mode is capped at 100 PHYSICS_WORLD particles per frame (§10.6), inside the §10.9 simulation budget. LOD bands (FULL < 15 m, REDUCED 15–40 m, OFF > 40 m) are *per-effect defaults*, stated in the table — a lantern flame must not vanish at 41 m in a hall the player can see across. Radix sort key: distance quantised to 1 cm buckets (state the key in the implementation).

## 10.3 Architecture

```java
public final class ParticleEmitter implements Component {
  public String effectAssetId; // "particles/fire.json" — the whole effect is data
  public boolean emitting = true; public float emissionRate = 50f; // particles per second
  public boolean loop = true; public float durationSeconds = 5f; public float startDelaySeconds = 0f;
}
public final class ParticleEffect { // loaded from JSON, see 10.4
  public List<ParticleModule> modules; // emission, velocity, size, colour, forces, collision, rendering
  public int maxParticles; public String materialAssetId; public BlendMode blend;
  public enum BlendMode { ALPHA, ADDITIVE, MULTIPLY }
}
public final class ParticleSystem implements System {
  public void update(Scene scene, float dt); // simulates all emitters, writes instance buffers
  public void render(Scene scene, Camera camera); // one instanced draw per emitter (or per material)
}
public final class Particle { // struct-of-arrays in the backend, not this class per particle at runtime
  public Vec3 position, velocity; public float age, lifetime, size, rotation, rotationSpeed;
  public Vec4 colour; public int subUvIndex;
}
```

**Struct-of-arrays (SoA):** the runtime stores positions in one float array, velocities in another, and so on — not an array of `Particle` objects. An array of objects means a cache miss per particle; SoA means the simulation loop streams through contiguous memory. This is the single most important performance decision in the particle engine, and it is a named code-review check. **Pooling:** particles are never allocated per spawn; each emitter owns a fixed-size pool (`maxParticles`), and spawning writes into a dead slot. A pool that is full drops the oldest particle (or the new one, per the effect's `overflow` policy — documented per effect, default "drop oldest" for fire, "drop new" for a one-shot explosion where the first particles matter most).

## 10.4 Effect format — data, not code

One effect is one JSON file, `assets/particles/<name>.json`, with modules:

```json
{ "format": "engine-particles", "formatVersion": 1, "name": "Lantern Flame",
  "maxParticles": 200, "material": "material:flame", "blend": "ADDITIVE",
  "emission": { "rate": 60, "burst": 0, "shape": "CONE", "coneAngleDegrees": 15, "radius": 0.05 },
  "velocity": { "speed": [0.3, 0.6], "direction": [0, 1, 0], "spread": 0.3 },
  "lifetime": [0.5, 1.0], "size": { "start": [0.05, 0.12], "end": 0.0, "curve": "LINEAR" },
  "colour": { "start": [1.0, 0.7, 0.2, 0.9], "end": [1.0, 0.2, 0.0, 0.0] },
  "forces": { "gravity": [0, 0.5, 0], "drag": 0.5, "wind": [0, 0, 0], "turbulence": 0.2 },
  "collision": { "mode": "GROUND_PLANE", "groundY": 0, "bounce": 0.3 },
  "rotation": { "speed": [-90, 90] }, "sorting": "BACK_TO_FRONT", "softParticles": true }
```

Modules are a fixed, documented list (emission shape: POINT / SPHERE / BOX / CONE / DISC; velocity; lifetime; size-over-lifetime curve: LINEAR / EASE_OUT / custom keyframe list; colour-over-lifetime gradient with up to 8 stops; forces: gravity, drag, wind (a global wind vector from the weather system, Chapter 21 — particles read it, they do not own it), turbulence (curl noise, strength + scale); collision (see 10.6); rotation; sub-emitters; trails). A module the file does not mention takes its default; an unknown module is a WARN, preserved on re-save (Chapter 02 rule). Curves are keyframe lists `[[t, v], …]` with linear interpolation — the same curve type the animation system (Chapter 11) uses, so the editor's curve widget is shared.

## 10.5 Rendering, sorting, and blending

Particles render as camera-facing quads (billboards; cylindrical billboards — facing the camera around Y only — for smoke columns and trees' glow, as an option per effect), with per-instance UV offsets into a flipbook texture (a grid of frames, e.g. 4×4 smoke frames, advanced by age/lifetime — a flipbook is how a 2D smoke texture becomes an animated puff without a video file). **Sorting:** transparent particles must be sorted back-to-front per emitter each frame (by distance to the camera, using a radix sort on the distance key — O(n), not a comparison sort, because sorting 10,000 particles with `Arrays.sort` every frame is a measurable cost). Additive particles do not need sorting (addition commutes) and skip it — the effect declares its blend mode, and the system trusts it. **Soft particles:** the particle shader samples the scene depth texture and fades the particle's alpha where it intersects geometry (fade distance configurable, default 0.1 m). Without soft particles, smoke visibly slices through walls; with them, it dissolves. **Overdraw budget:** additive particles are cheap per pixel but expensive in overdraw; the budget is that particles may cover at most 30% of the screen with additive blending at 1080p on the reference hardware, measured by the profiler's overdraw estimate. An effect that fills the screen with additive glow is a performance bug, not a look.

## 10.6 Forces, collision, and LOD

**Forces:** gravity (per effect, so flames rise and embers fall), drag (velocity damping, proportional to speed squared for realism at high speeds — documented, with the linear approximation used below 1 m/s for stability), wind (global, from the weather system), turbulence (curl noise, per-particle, seeded so it is deterministic for a given seed — a particle effect that looks different every run is untestable), and attractors (a point that pulls particles, used for the "lanterns fly to the player on collect" effect). **Collision:** three modes, in order of cost — NONE (default, most effects); GROUND_PLANE (one horizontal plane, cheap, correct for rain splashes and embers on a floor); PHYSICS_WORLD (raycast/shape query against the physics world, Chapter 09 — a particle queries the physics broadphase, collides with the first AABB, and bounces/slides/dies per its `bounce` and `friction` values; capped at 100 PHYSICS_WORLD particles per frame (d — unmeasured placeholder, to be re-baselined on the reference hardware; effects above the cap fall back to GROUND_PLANE with a WARN), and only for effects that opt in, because a full physics query per particle is the fastest way to blow the budget). **LOD:** per emitter, distance bands — FULL (< 15 m: full rate, full size), REDUCED (15–40 m: half the emission rate, half the max particles), OFF (> 40 m or off-screen: not simulated, not drawn; a one-shot effect that goes off-screen mid-burst resumes correctly when it comes back, because its age is simulated from its start time, not from accumulated frames). LOD distances are per effect, with the defaults above, and the editor shows the current LOD band for the selected emitter in the viewport (a coloured ring at the LOD distance — the same "show the truth" principle as the physics debug view).

## 10.7 Particle effects are data (no visual editor in Phase 8B)

Particle effects ship as JSON (see §10.4), edited by hand; a visual particle editor is a post-Windows tool, not part of Phase 8B.

## 10.8 Worked examples — Lantern Hall effects

| Effect | File | Behaviour |
|---|---|---|
| Lantern flame | `particles/lantern-flame.json` | Additive, cone emission, upward velocity, orange→transparent, 60/s, loop, turbulence 0.2 |
| Dust motes | `particles/dust-motes.json` | Alpha, box emission in the light shaft, slow drift, tiny size, 20/s, loop, wind 0 |
| Collect burst | `particles/collect-burst.json` | One-shot burst of 40 additive sparks, radial, gravity −2, lifetime 0.6 s, sub-emitter: 3 smoke puffs on death |
| Rain splash (outdoor, weather) | `particles/rain-splash.json` | Ground-plane collision, bounce 0.2, spawned by the weather system (Chapter 21) at the rain impact point |
| Shadow dissolve | `particles/shadow-dissolve.json` | On enemy defeat: 100 dark particles, inward attractor, shrinking, 1 s |

## 10.9 Performance budgets and tests — all budgets (d) until re-baselined on the reference hardware (see §17.2a)

| Case | Budget |
|---|---|
| 1,000 particles, CPU backend, 60 fps | ≤ 0.5 ms simulation + ≤ 0.5 ms render (instance upload) |
| 10,000 particles, transform-feedback backend | ≤ 1.0 ms total on reference hardware |
| Sorting 10,000 transparent particles | ≤ 0.3 ms (radix sort) |
| 100 emitters, all off-screen | ~0 ms (LOD OFF, no simulation) |

Tests: unit — curve evaluation at keyframes and midpoints; colour-gradient interpolation; pool overflow policies; radial emission distribution (statistical: 1,000 particles from a sphere emitter, assert the mean position is near the centre within tolerance); determinism (same seed + same steps → identical particle positions, hashed). Integration: load the lantern-flame effect, simulate 5 s at 60 Hz, assert the live particle count is within 10% of `rate × mean lifetime` (Little's law — a simulation that leaks or starves particles fails this); render the effect headlessly and compare a golden image. Manual: hand-edit a new fire effect in JSON in under 5 minutes, and verify the preview matches the in-game look.

**Acceptance:** the five effects in 10.8 exist, play correctly, respect LOD, sort correctly (a smoke puff behind a wall is occluded, not drawn over it — soft particles verified visually), and the budgets hold. All Phase 0–9 tests still pass.

## 10.10 What this chapter deliberately does NOT do

No compute-shader backend on the 3.3 target (research item, Phase 13, gated on OpenGL 4.3); no fluid simulation (smoke is billboards, not a Navier-Stokes solver); no mesh particles in Phase 10 (particles are quads; mesh debris arrives with the physics destruction work, if ever); no particle lighting (particles are unlit/emissive — a lit particle needs a normal, and a billboard's normal is a fiction; the look is achieved with colour and blending, honestly).


# 11 — Animation / Animație (Phase 9)

> **Grounding note.** (c) To verify: glTF skeletal export support in the Blender version used, at implementation time.

## 11.1 Phase 9 goal

Make things move with intent: a character that walks, a door that opens, a lantern that swings, a shadow that patrols — through keyframe animation, skeletal animation, blend trees, and timelines, all data-driven and editable. At the end of Phase 9 the shadow in *Lantern Hall* walks its patrol with a walk cycle, the door rotates open on a hinge with an ease curve, and the player character (when a model exists — a capsule with a simple rig in Phase 9, a real character model later) has idle/walk/run blends. Animation is what turns a moving object into a living one; without it, the game is a sliding diorama.

## 11.2 Keyframes, curves, and the animation clip format

The atom is the **keyframe curve**: a list of `(time, value)` pairs with an interpolation mode (LINEAR, STEP, CUBIC Hermite with tangents) per curve, evaluated at a time `t` to produce a value. The same curve type is used by particles (Chapter 10) and by the UI (Chapter 08) — one implementation in `core`, three users, one editor widget.

```json
{ "format": "engine-animation", "formatVersion": 1, "name": "Door Open", "durationSeconds": 1.2,
  "tracks": [
    { "target": "entity:Door", "property": "Transform.rotation.y",
      "keys": [[0.0, 0], [1.2, -90]], "interpolation": "CUBIC" },
    { "target": "entity:Door", "property": "AudioSource.volume",
      "keys": [[0.0, 0.0], [0.2, 0.6], [1.2, 0.0]], "interpolation": "LINEAR" } ] }
```

A **clip** is a set of tracks with a duration, a loop flag, and a name. Tracks address a target by entity name (resolved at load, with a missing target → WARN and the track skipped, never a crash) and a property path (`Transform.position.x`, `Transform.rotation.y`, `Transform.scale`, `Light.intensity`, `Material.emissiveIntensity`, `AudioSource.volume`). Property paths are a fixed, documented list — a track that addresses a property not on the list is a load error naming the property, because a silently ignored track is an animation that "doesn't work" for a week. Clips are assets (`assets/animations/*.anim.json`), so they are versioned, hot-reloaded (Chapter 13), and reusable across entities.

## 11.3 The Animator component and the state machine

```java
public final class Animator implements Component {
  public String controllerAssetId; // "animations/player.controller.json"
  public float speed = 1f; public boolean applyRootMotion = false;
}
public final class AnimationController { // loaded from JSON
  public List<AnimationState> states; public List<AnimationTransition> transitions;
  public String defaultState; public Map<String, Float> parameters; // "speed", "grounded", …
}
```

A controller is a **state machine**: states (Idle, Walk, Run, Jump, Open, Close), each bound to a clip (or a blend tree, 11.4), and transitions with conditions (`speed > 0.5`, `grounded == false`, `trigger:open`) and a blend duration (default 0.2 s, per transition). The runtime (`AnimationSystem`) evaluates the parameters each frame (written by the player controller, the AI, or a script — the animator never reads input directly), follows transitions, and samples the active clip(s). **Root motion:** off by default (the character controller moves the entity, the animation only moves limbs — the sane default for a game with a physics controller). Root motion (the animation's hip movement drives the entity) is supported as a flag for cutscenes, with the explicit warning that it fights the character controller if both are on. **Events:** a clip can carry events (`{ "time": 0.5, "event": "footstep", "parameter": "left" }`) — the system fires them as engine events (Chapter 01 `EventBus`), so a footstep sound, a particle puff, or a camera shake can be timed to the animation without code. An event at a time beyond the clip duration is a load error.

## 11.4 Skeletal animation — bones, skinning, and the honest scope

A skeletal mesh is a mesh with: a bone hierarchy (names, parent indices, bind-pose matrices), per-vertex bone indices (up to 4 per vertex) and weights (normalised to sum to 1 — a vertex whose weights sum to 0.5 is a load error, because it would shrink), and animation tracks that are bone-local rotations/translations. Skinning is done on the GPU (vertex shader, up to 32 bones per mesh as a uniform array — 32 × mat4 ≈ 2 KB of uniforms, within the OpenGL 3.3 minimum uniform limits; a design decision (b) for the cap policy, with the number 32 as (d), to be verified on the reference hardware in Phase 13 — a mesh with more bones is split or rejected with a named error). **Scope honesty:** Phase 9 ships skeletal animation for **simple rigs** (a humanoid with ~20 bones, a walk/idle/run cycle, imported from glTF — Chapter 13). It does **not** ship in Phase 9 itself: inverse kinematics and retargeting are Chapter 11a (Phase 9a — two-bone analytic IK and skeleton retargeting, specified there, after animation), and procedural animation / ragdoll is physics work (Chapter 09 / Phase 8B Jolt integration), not animation work. A character whose feet float above the stairs is a known limitation until Chapter 11a lands, documented — not hidden.

## 11.5 Blend trees — the walk/run blend, precisely

A blend tree is a node that blends two or more clips by a parameter. The shipped trees:

- **1D blend (speed):** Idle (speed 0) → Walk (speed 2) → Run (speed 6). Sampling: find the two neighbouring clips, blend by the parameter's position between their thresholds, with the blend weights normalised. A parameter outside the range clamps to the nearest clip (no extrapolation — extrapolating a walk cycle produces a grotesque run, and the clamp is documented).
- **2D blend (direction):** for strafing — forward/back/left/right walk cycles blended by the move vector. Phase 9 ships the 1D tree and the data format for 2D; the 2D tree's clips (strafe cycles) are content work, not engine work, and are listed as such.
- **Layered blending:** a base layer (locomotion) plus an additive layer (wave, point, carry) masked by bone group (upper body only) — the mask is a list of bone names, and the additive layer's weight is a parameter. This is how the player waves while walking, and it is implemented as a second sample pass, not as a second skeleton.

Blend evaluation cost is budgeted (d): sampling two clips and blending ≤ 0.05 ms per animated entity; a scene with 20 animated characters must stay under 1 ms. The system caches the sampled pose per entity per frame (an entity sampled twice in one frame — once for rendering, once for a debug view — is a bug, and the cache is what prevents it).

## 11.6 Timelines — cutscenes and the door sequence

A **timeline** is a clip that addresses many entities at once (camera, lights, doors, characters) plus dialogue/audio events, used for cutscenes and scripted sequences (the win sequence: the exit door opens, the camera pulls back, the light brightens, the win sting plays). The timeline editor is a track view in the level editor (a later editor phase — in Phase 9, timelines are JSON, edited by hand, with a preview that plays them in the viewport). The timeline player (`TimelinePlayer`) supports play, pause, scrub (set the time and evaluate — scrubbing must be deterministic, so evaluating at time `t` twice gives the same pose), and skip (jump to the end state — a cutscene the player cannot skip is a design bug, and the skip is wired to the Interact/Pause action from the start). Timelines are not gameplay: while a timeline plays, player input is suspended (except Skip), and the game state is CUTSCENE — the state machine in Chapter 08 gains this state in Phase 9. A timeline that fires a Lua event on scrub must not double-fire: events fire once per forward pass.

## 11.7 Worked example — the shadow's patrol and the door

The shadow has a controller with states Idle / Walk, a 1D blend on `speed`, and a script (Chapter 12) that sets `speed` and the facing direction from its patrol waypoints. Its walk cycle is a 1.0 s loop, 24 keyframes per leg (imported from glTF, or procedurally generated as a placeholder sine-based cycle in Phase 9a if no artist asset exists — a procedural placeholder walk is explicitly allowed, labelled `placeholder`, so the game is playable before the art exists, and the placeholder is replaced, not kept, when the real cycle lands). The door has a clip `Door Open` (11.2), triggered by the Interact action when the player has 3 lanterns; the clip's audio track fades the creak in and out; the door's hinge is its pivot (the mesh's origin is at the hinge — a modelling rule from Chapter 14, enforced by the importer with a WARN if the origin is at the centre of a door). The lantern swing is a 2-second pendulum clip (rotation.z, sine curve, ±8°) applied to each lantern entity, looped, with a random phase offset per lantern so they do not swing in unison (a phase offset is a per-entity `Animator.speed` jitter, not a separate clip). The procedurally generated placeholder walk cycle is replaced by an imported glTF cycle in ACTION_PLAN Issue 23 (checklist item, owned there) — or the placeholder ships. The property-path list in §11.2 is enumerated in full in the implementation (examples only in this chapter is not an API).

## 11.8 Test cases and acceptance criteria

Unit: curve evaluation (linear midpoint, step hold, cubic Hermite at a known tangent); clip sampling at t=0, t=duration, t beyond duration (loop wraps, non-loop clamps); blend-tree weights at thresholds and midpoints (weights sum to 1.0, always — assert it); event firing (an event at 0.5 s fires exactly once when the playhead crosses it, not twice if the frame straddles it). Integration: load the shadow's controller, run 10 s of patrol, assert the walk cycle advances and the entity moves along the waypoints; play the door clip, assert the rotation reaches −90° at 1.2 s and the audio event fired; scrub a timeline to 3 random times twice, assert identical poses (determinism). Manual: watch the shadow patrol for a full loop — feet must not slide (foot sliding is the visible sign of a walk-cycle speed mismatch, and the fix is to tune the cycle's stride length to the movement speed, a named tuning step in the docs, not a code change).

**Acceptance:** the shadow patrols with a walk cycle, the door opens with sound and ease, lanterns swing with phase offsets, timelines play and skip, and all Phase 0–8 tests still pass.

## 11.9 What Phase 9 deliberately does NOT do

No IK or retargeting in Phase 9 itself — both are Chapter 11a; no motion matching, no facial animation, no cloth simulation, no procedural locomotion beyond the placeholder walk cycle. Animation is clips, blend trees, and timelines — the three tools the example game needs, done well.


# 11a — Skeleton / Rigging / Schelet și rigging (Phase 9a)

> **Grounding note.** (a) Verified: Chapter 11 §11.4 already defines the skeletal-mesh data (bone hierarchy, bind-pose matrices, up to 4 bones per vertex, weights normalised to 1, GPU skinning, 32-bone cap) and Chapter 13 imports skeletons from glTF — this chapter adds the *rigging* (building the skeleton and the skinning weights), it does not redefine the mesh. (c) To verify: no external rigging library is named anywhere in this plan — auto-rigging is in-house, gated by the prototype in ACTION_PLAN Issue 46; if an evaluation finds a usable Java rigging library, it is recorded in an ADR and this chapter is amended, not silently assumed. (d) Unmeasured estimate / placeholder: every budget and threshold in this chapter.

## 11a.1 Phase 9a goal

Let a character move like a character: every 3D character in the engine has a skeleton (bones + joints), a rig (the mapping from mesh vertices to bones), and a skinning step that deforms the mesh when the bones move — so an imported glTF character, a modeller-built character, and a voice-generated character (Chapter 14 §14.11) all animate through the same Chapter 11 animation system, and an animator never hand-assigns a weight. At the end of Phase 9a, a simple humanoid can be rigged (automatically, or semi-automatically with the user placing joints), skinned, and played through a walk cycle from Chapter 11 without foot sliding beyond the Chapter 11 tolerance. Tinu cannot model a skeleton by hand — that is the premise of this chapter, not a footnote: the engine must do the rigging, and the user verifies the result.

## 11a.2 Skeleton structure — bones, joints, hierarchy

A **skeleton** is a tree of **bones** (segments with a length, a rest orientation, and a name) connected by **joints** (the pivot points; a joint is where rotation happens). Each bone has: a name (see the convention below), a parent bone (or none, for the root — conventionally `hips` / `root`), a bind-pose transform (position + rotation relative to its parent, taken from the T-pose/A-pose the model was built in), and a length (distance to its first child joint). The skeleton is data in the asset (`skeleton.json`, versioned like the scene format): bone names, parents, bind poses, and the joint limits (a hinge joint's allowed rotation range, e.g. elbow 0–150° — limits are data, enforced by the IK solver in 11a.5, not by hope).

**Naming convention (design decision, binding):** humanoid bones use a fixed vocabulary — `root`, `hips`, `spine`, `chest`, `neck`, `head`, `shoulder.L/R`, `upperArm.L/R`, `forearm.L/R`, `hand.L/R`, `thigh.L/R`, `shin.L/R`, `foot.L/R` — with `.L`/`.R` suffixes, left/right mirrored. A skeleton that does not use these names is still loadable, but retargeting (11a.6) only works between skeletons that share the vocabulary, and the auto-rigger (11a.3) only emits these names. Non-humanoid skeletons (quadruped: `frontLeg`/`hindLeg` vocabulary, defined in the implementation) follow the same rule: a fixed vocabulary per body plan, recorded in the asset.

## 11a.3 Rigging — automatic first, semi-automatic when it fails

**Automatic rigging (the default):** given a mesh in a T-pose/A-pose, the auto-rigger (a) finds the body's proportions from the mesh bounds and symmetry plane (the mesh is assumed roughly symmetric about the Y-axis — an asymmetric mesh is rejected with a named error, not silently rigged crooked); (b) places joints by proportion rules (shoulder at ~87% of height, hip at ~52%, knee at ~28% — indicative proportions (d), tuned against the test models); (c) assigns skinning weights by distance to bones with a smooth falloff, normalised to sum to 1 per vertex (the Chapter 11 rule), capped at 4 bones per vertex (the strongest four win, the rest are dropped and the weights renormalised); (d) runs a self-check — every vertex has a weight, no bone has zero vertices, the skeleton fits inside the mesh bounds — and reports a rig-quality score (percentage of vertices whose strongest bone is the anatomically nearest one, on the test models).

**Semi-automatic rigging (the fallback and the correction path):** the editor shows the skeleton over the mesh; the user drags a joint to move it, clicks to add a joint, or picks a template rig (humanoid, quadruped, bird — templates are skeletons with proportions, scaled to the mesh bounds) and the weights are recomputed. Every correction is stored as data (joint overrides in the asset), so re-running the auto-rigger does not erase the user's work. **Acceptance rule:** if the auto-rig quality score is below the threshold in 11a.8, the asset is flagged 'needs manual review' and the editor opens it in the semi-automatic view — the engine never ships a bad rig silently.

## 11a.4 Skinning — from bones to deformed mesh

Skinning is the Chapter 11 §11.4 mechanism, restated here once so the owner is unambiguous: linear blend skinning on the GPU (vertex shader, up to 32 bones per mesh as a uniform array — justification in Chapter 11 §11.4), up to 4 bones per vertex, weights normalised to 1 (a vertex whose weights sum to 0.5 is a load error). This chapter owns the *weights* (computed by the rigger in 11a.3, stored in the asset); Chapter 11 owns the *playback* (sampling clips onto bones). A mesh with more than 32 bones is split or rejected with a named error (the Chapter 11 rule). Skinning cost is budgeted: ≤ 0.05 ms per skinned character (d), measured in the Phase 13 profiler.

## 11a.5 IK — inverse kinematics, two-bone analytic, no magic

**Two-bone analytic IK (limbs):** for arms and legs — given a target position for the hand/foot, the elbow/knee angle is solved analytically (law of cosines), with the pole direction (which way the elbow points) as data on the rig. This is the workhorse: feet on stairs, hands on a door handle, a character reaching for a lantern. Longer chains are out of scope for Phase 9a: two-bone analytic IK covers arms and legs — every limb the shadow has. IK runs after the clip is sampled and before skinning, in the animation system (Chapter 11) — it is a pose adjustment, not a second animation system.

## 11a.6 Retargeting — one walk cycle, many characters

Retargeting replays an animation clip authored for one skeleton onto a different skeleton: (a) bone mapping by name (the 11a.2 vocabulary — a clip's `thigh.L` drives the target's `thigh.L`); (b) proportion scaling — rotations are copied, translations are scaled by the ratio of bone lengths (a tall character's walk is not a short character's walk stretched, it is the same rotations on longer bones); (c) root motion is scaled by the leg-length ratio, and foot-contact events (Chapter 11) are re-timed if the target's stride differs by more than 10% (d). Unmapped bones keep their bind pose and are listed in a WARN at import. A retarget that loses the walk's foot contacts (feet sliding, feet under the floor) fails the acceptance test in 11a.8 — retargeting quality is measured, not assumed.

## 11a.7 Integration — animation (Chapter 11) and NPC/AI (Chapter 12a)

The rig is the contract between the three chapters: Chapter 11 samples clips onto bones; this chapter builds the bones and the weights; Chapter 12a drives the bones (an NPC that patrols plays the walk clip on its rig; an NPC that reaches for a lantern uses the IK target from 11a.5). The NPC chapter never builds a skeleton and the animation chapter never assigns a weight — if a character cannot walk, the fault is found in exactly one of the three chapters. The editor shows the rig in the viewport (bones as lines, joints as spheres, weights as a heatmap on the mesh) so a bad rig is seen, not inferred from a broken walk.

## 11a.8 Worked example, tests, acceptance

**Worked example:** the shadow character from *Lantern Hall* — a simple humanoid mesh (~20 bones, Chapter 11 scope) is auto-rigged, the rig-quality score is recorded against a pass threshold of ≥90% (d) of vertices whose strongest bone is the anatomically nearest one (on each test model, to be re-baselined at implementation), the Chapter 11 walk cycle is retargeted onto it, and the shadow patrols the hall (Chapter 12a) with feet on the floor. **Tests:** unit — weight normalisation (every vertex sums to 1.0 within 1e-4); two-bone IK (a known target gives the hand-computed elbow angle); retargeting (same rotations, scaled translations, foot contacts preserved within 1 cm (d)); integration — auto-rig three test models (humanoid, quadruped, a modeller-built boxy character), assert each passes the self-check and the walk cycle plays without foot sliding beyond the Chapter 11 tolerance; manual — a user corrects a bad auto-rig in the semi-automatic view in under 5 minutes. **Acceptance:** auto-rig passes the self-check on all three test models; the walk cycle retargets with foot contacts preserved; IK reaches a lantern-height target within 1 cm (d); all Phase 0–9 tests still pass.

## 11a.9 What Phase 9a deliberately does NOT do

No facial rigging (a face rig is a separate, later system — the shadow has no face); no muscle/soft-tissue simulation; no motion capture import (clips come from glTF or the Chapter 11 timeline); no automatic rigging of non-T-pose meshes (the mesh must be in a T-pose/A-pose, stated in the import error); no cloth/hair simulation on the rig. Rigging is bones, weights, IK, and retargeting — the four tools a character needs to walk, reach, and be reused.

# 12 — Scripting / Scriptare (Phase 10)

> **Grounding note.** (c) To verify: LuaJ's current version, maintenance status, and instruction-limit/debug-hook support before relying on it; see Chapter 24.

## 12.1 Phase 10 goal

Let the game be written in the game, not in the engine: a scripting layer where level logic (the door opens when 3 lanterns are collected, the shadow patrols, the win screen appears at the exit) lives in small, hot-reloadable scripts attached to entities, with a safe, documented API — so a level designer can change the game without recompiling the engine, and a bad script can never crash the engine. At the end of Phase 10, *Lantern Hall*'s rules are scripts, not Java in `Main`, and changing a rule is an edit-and-save, not a rebuild.

## 12.2 Language choice

**LuaJ 3.0.1 (April 2015), implementing Lua 5.2 only** — `org.luaj:luaj-jse:3.0.1` (the latest release on Maven Central; 3.0.2 exists only as a GitHub release jar). Consequences, stated here so no reader assumes Lua 5.4: no integer division `//`, no bitwise *operators* (`bit32` library only), and an eleven-year-old codebase whose build is reported broken on modern JDKs/ant. The honest pedigree is 'Lua is proven in games (World of Warcraft uses Lua in C); LuaJ is a pure-Java implementation of Lua 5.2'. The instruction limit (100,000 instructions, §12.5) is a **spike**: prove LuaJ 3.0.1 exposes a usable debug hook for it, or drop the claim. The `luajava` library is **excluded** from the sandbox, or the 'no reflection' claim is false. All §12.5 budgets (1 ms/script, 5 ms total, 1,000-key `self` cap, 100,000 instructions) are (d) unmeasured placeholders. Hot reload preserves plain data fields; tables/functions/coroutines are stated in the implementation (the boolean example does not generalise). The scripting guide (one example per API function, §12.8) is owned by ACTION_PLAN Issue 24.

## 12.2a Language choice — the decision, with alternatives

| Option | Pros | Cons | Verdict |
|---|---|---|---|
| **Java (the engine language), scripts as compiled classes loaded at runtime** | No new language, full API access, fast, debuggable in the IDE | Recompiling a script means recompiling Java (slow iteration), a script can call anything (no sandbox), hot reload is classloader surgery | Rejected as the *scripting* language (Java remains the engine language) |
| **Lua (via LuaJ, pure Java)** | Small, proven in games (World of Warcraft uses Lua in C), fast enough, easy sandbox, hot reload is trivial (reload a text file) | A new language for the user to learn, LuaJ is pure-Java (slower than native Lua, but fast enough for level logic), debugging is weaker than Java | **Chosen for level/gameplay scripting** |
| **JavaScript (GraalVM JS)** | Familiar syntax, good tooling | Heavy runtime, slow startup, large dependency, sandbox is harder, overkill for level logic | Rejected |
| **Visual scripting (Blueprint-style)** | No code at all, the UE5 promise (Chapter 20) | A large editor project in itself (node graph, code generation, debugging) — built *on top of* Lua, not instead of it | **Built in a later phase, compiling to Lua** (see 12.7) |
| **Kotlin scripting** | Nice language, JVM-native | Another JVM language, compilation cost, sandbox as hard as Java | Rejected |

**Decision: Lua via LuaJ, recorded in ADR `0009-scripting-lua.md`.** Lua is the language of game scripting for a reason: it is small, it is designed to be embedded, and a level script is 30 lines, not 300. The engine exposes a deliberately small API (12.3); the script cannot import Java classes directly, cannot touch the filesystem, and cannot spawn threads. If a script needs something the API does not offer, the answer is to add it to the API (a reviewed engine change), not to punch a hole in the sandbox.

## 12.3 The Script API — the contract

A script is a file, `assets/scripts/<name>.lua`, attached to an entity via the `Script` component (`{ "scriptAssetId": "scripts/lantern.lua" }`). Lifecycle callbacks, called by the `ScriptingSystem` in the fixed frame order (Chapter 02 — after input, before physics):

```lua
-- scripts/lantern.lua — attached to each lantern entity
function onStart(self)   -- called once, when the entity enters the scene
  self.collected = false
end
function onUpdate(self, dt) -- called every frame
  -- swing is animation (Chapter 11); the script only handles collection
end
function onInteract(self, player) -- called by the interaction system when the player presses Interact nearby
  if not self.collected then
    self.collected = true
    Game.setFlag("lanterns", Game.getFlag("lanterns") + 1) -- engine API call (see below)
    Audio.play("audio/sfx/collect-chime.wav", { volume = 0.8, pitch = 1.0 + Game.getFlag("lanterns") * 0.1 })
    Particles.spawn("particles/collect-burst.json", self:position())
    self:destroy() -- removes the entity (deferred to end of frame, see 12.5)
  end
end
function onTriggerEnter(self, other) -- called when another entity enters this entity's trigger volume
end
```

**Engine API exposed to Lua (the complete list for Phase 10 — nothing else is exposed):**

| Namespace | Functions | Notes |
|---|---|---|
| `self` (entity) | `position()`, `setPosition(x,y,z)`, `rotation()`, `setRotation(x,y,z)`, `getComponent(name)`, `destroy()` | `destroy()` is deferred to end of frame |
| `Game` | `setFlag(name, value)`, `getFlag(name)`, `win()`, `lose(reason)`, `time()`, `setState(state)` | Game rules only — no engine internals; lantern counting lives in `game.lua` via `setFlag("lanterns", n)` |
| `Audio` | `play(clipId, params)`, `playMusic(clipId, fade)`, `stopMusic()` | Params: volume, pitch, loop — validated |
| `Particles` | `spawn(effectId, position)`, `stop(emitter)` | |
| `Camera` | `setMode(mode)`, `getMode()` | Added in Phase 10 (Chapter 15 §15.2); modes: first-person, third-person, isometric, top-down, free |
| `Input` | `wasPressed(action)`, `axis(action)` | Read-only — a script never injects input |
| `Scene` | `find(name)`, `spawn(prefabId, position)`, `destroy(entity)` | `find` by name, returns nil if absent |
| `Log` | `info(msg)`, `warn(msg)`, `error(msg)` | Goes to the engine log with the script name |
| `Time` | `deltaTime()`, `time()` | |
| `Math` | `lerp`, `clamp`, `random(seed)` | `random` is seeded per script instance (determinism, Chapter 09) |

Rules: every API function validates its arguments and returns a Lua error (not a Java exception) on bad input, with the script name and line number in the message. A script that calls a function that does not exist gets a Lua error naming the function and listing the closest matches ("did you mean `Game.win`?"). The API is versioned (`Script API v1` — the version is in the docs and in the error messages); adding a function is a minor version bump, removing one is a major bump and a migration note.

## 12.4 Hot reload — edit, save, see it

When a `.lua` file changes on disk (watched by the asset watcher, Chapter 13), the engine reloads it: the new script is compiled, and if compilation succeeds, every entity using that script gets the new code with its per-entity state **preserved where possible** (the `self` table's plain data fields — numbers, strings, booleans — are carried over; functions and engine handles are not). If compilation fails, the old script keeps running and the error is shown in the editor console and the log, naming the file, line, and column — a typo must never kill the game. Hot reload works in play mode and in the editor. A script that fails at runtime (an error in `onUpdate`) is disabled for that entity (its `onUpdate` is not called again that session), the error is logged with a full Lua stack trace, and the game continues — one broken lantern must not freeze the hall. The editor shows a red dot on any entity whose script is currently in error, with the error message in its Details panel.

## 12.5 Sandboxing and safety

The sandbox is enforced, not assumed: the Lua environment has no `os`, no `io`, no `require` of arbitrary files, no `loadfile`, and no access to Java reflection. `require` is replaced by an engine `require` that only loads scripts from `assets/scripts/` (and only `.lua` files, with `..` in the path rejected). CPU: a script's `onUpdate` is given a budget (1 ms per script per frame, 5 ms total for all scripts); exceeding it logs a WARN with the script name and disables the script for the rest of the frame (it runs again next frame — a slow script is a performance bug, not a crash). Memory: a script's `self` table is capped (1,000 keys — a script that grows a table forever is a leak, and the cap turns it into an error). Infinite loops: LuaJ is given an instruction counter (a debug hook that aborts after N instructions per call, default 100,000 — enough for any level logic, far below an infinite loop). These limits are documented in the scripting guide with the exact numbers, so a scripter knows the envelope they are working in.

## 12.6 Worked examples — Lantern Hall's rules as scripts

- `lantern.lua` (above): collection, chime pitch rising per lantern, particle burst, self-destruction.
- `door.lua`: `onInteract` checks `Game.getFlag("lanterns") >= 3`; if not, shows the message "The door is locked — find 3 lanterns (you have N)" and plays a locked rattle; if yes, plays the open animation (Chapter 11) and the creak, and sets the door's collider to a trigger (so the player can walk through).
- `shadow.lua`: patrol waypoints (a list of positions in the script's data, editable in the Details panel as a `Script` component field), speed, and the catch rule: if the distance to the player is < 1.0 m, call `Game.lose("caught")`. The patrol is a state machine in 40 lines of Lua — the proof that level logic belongs in scripts.
- `exit.lua`: a trigger volume; `onTriggerEnter(player)` calls `Game.win()` — the win screen shows the time, which the script reads from `Game.time()`.
- `game.lua` (a scene-level script, attached to an empty `Game` entity): owns the lantern count, the timer, the music transitions (menu → game → win), and the best-time save (Chapter 16). One scene script, not five systems that each own a piece of the rules.

## 12.7 Visual scripting (Blueprint-style) — the later phase, honestly scoped

Visual scripting is **not** Phase 10. It is a later phase that compiles a node graph to Lua (the same Lua the text scripts use, so a visual script and a text script can call each other, and the generated Lua is readable and debuggable). The node graph editor is a retained-mode island inside the immediate-mode UI (Chapter 08's revisit condition). Nodes are the Script API functions (12.3) plus control flow (sequence, branch, loop, event) — no new API is invented for visual scripting, which is what keeps it shippable. The plan for it is: Phase 10 ships Lua + the API + hot reload; the visual-scripting phase ships the graph editor + the Lua code generator + the debugger (breakpoints, variable inspection); until then, the docs say "visual scripting is planned, Lua is the scripting language today" — an honest roadmap, not a missing feature discovered by surprise.

## 12.8 Test cases and acceptance criteria

Unit: the Lua sandbox (a script that tries `os.execute` fails with a named error; a script that tries to require `../../secret` fails); the API validation (calling `Audio.play` with no clip id returns a Lua error, not a Java exception); hot reload (edit a script's constant, reload, assert the new value is used and the entity's `collected` state survived); instruction-limit abort (an infinite loop is stopped within the frame budget — gated on spike S1 proving the LuaJ debug hook, §12.2; until then this is a spike outcome, not acceptance). Integration: run *Lantern Hall* with scripts only (no Java game logic in `Main` beyond the engine): collect 3 lanterns, open the door, reach the exit, assert the win screen appears and the time is recorded; break the door script (a syntax error), assert the game keeps running, the door shows a red dot, and the error is in the log. Manual: write a new script from scratch (a "press E to toggle a light" switch) in under 15 minutes using only the scripting guide, without reading engine source.

**Acceptance:** all of *Lantern Hall*'s rules are Lua scripts; hot reload works in play mode; a broken script never crashes the game; the scripting guide documents the full API with an example per function; all Phase 0–9 tests still pass.

## 12.9 What Phase 10 deliberately does NOT do

No visual scripting editor yet (12.7), no script debugger (breakpoints are the visual-scripting phase's work; Lua errors give a stack trace, which is enough for Phase 10), no multiplayer scripting, no script-driven rendering (a script cannot create a mesh or a shader — it can only use the API), no access to the filesystem or the network from scripts.


# 12a — NPC / AI / NPC și inteligență artificială (Phase 10a)

> **Grounding note.** (a) Verified: no NPC or AI system exists in the repo today; the pieces it stands on do exist in this plan — Scene/ECS (Chapter 02), physics raycasts and the character controller (Chapter 09), animation clips and blend trees (Chapter 11), skeletons and rigs (Chapter 11a), and the Lua Script API (Chapter 12). (c) To verify: navmesh generation from level geometry is in-house and is proven by the prototype in ACTION_PLAN Issue 44 — no navmesh library is named or assumed; the performance budgets are (d) until measured on the reference hardware. (d) Unmeasured estimate / placeholder: every budget, count, and distance in this chapter.

## 12a.1 Phase 10a goal

Let the hall be inhabited: non-player characters that perceive the player, decide what to do, and move through the level like they belong there — patrolling, chasing, fleeing, waiting — so *Lantern Hall* has a shadow that hunts, and so any game built on this engine can have NPCs without writing a pathfinder from scratch. At the end of Phase 10a, an NPC patrols a waypoint loop, spots the player inside its sight cone and line of sight, chases along a path that goes around obstacles (not through them), loses the player and returns to patrol, and does all of it inside the frame budget. An NPC that walks through a wall is not an AI bug — it is a missing system, and this chapter is that system.

## 12a.2 Behaviour model — states first, behaviour trees later (design decision)

**Finite-state machine (FSM) first.** Each NPC is a state machine with named states — `Idle`, `Patrol`, `Chase`, `Search`, `Flee`, `Return`, `Talk` — and transitions with conditions (`seesPlayer`, `lostPlayerFor > 5 s (d)`, `health < 30% (d)`, `reachedWaypoint`). The FSM is data (a JSON asset per NPC type, editable in the editor), not code: a designer adds a state by adding a row, not by recompiling. The runtime (`NPCSystem`, a Chapter 02 system) evaluates transitions once per tick (10 Hz (d) — NPC decisions do not need 60 Hz, and the tick rate is the first performance lever), and the active state's *actions* (move along a path, play a clip, emit a sound) run every frame.

**Behaviour trees are the later phase, honestly scoped.** A behaviour tree (selector/sequence/decorator nodes over the same actions) is strictly more expressive than an FSM for complex NPCs, but it is also a second editor and a second debugger. Phase 10a ships the FSM; the behaviour-tree phase (after Windows ships) reuses the same actions and perception, so FSM NPCs keep working. The plan does not promise trees in Phase 10a and does not fake them with an FSM that has grown a tree's complexity.

## 12a.3 Perception — sight, hearing, and line of sight

An NPC perceives through two channels, both computed against the physics world (Chapter 09): **sight** — a cone (range 15 m (d), half-angle 30° (d)) plus a line-of-sight raycast against colliders (a wall blocks sight; a lantern does not — the raycast uses the Chapter 09 layer filter, and the layers that block sight are data, not hard-coded); a player inside the cone *and* with a clear raycast is *seen*, with a detection meter that fills over 0.5 s (d) (so a player flashing across a doorway is not instantly spotted) and drains when unseen. **Hearing** — noise events (footsteps, a door creak, a dropped object) carry a position and a radius; an NPC inside the radius hears the event and investigates the position (the `Search` state). Perception results are events on the Chapter 01 `EventBus` (`NPCSeesPlayer`, `NPCHeardNoise`), so a script (Chapter 12) can react to them without polling the NPC. A perception system that polls every NPC against every player every frame is a performance bug — perception is evaluated on the 10 Hz tick, and raycasts are budgeted (≤ 1 raycast per NPC per tick (d)).

## 12a.4 Decision-making — utility scoring over the FSM (design decision)

Transitions are chosen by **utility scoring**: each candidate transition has a score (0–1) computed from the NPC's state (distance to player, detection meter, health, time since last seen), and the highest-scoring transition above its threshold wins. Utility scoring is chosen over a hard-coded `if/else` chain because it is data (weights in the NPC asset, tunable in the editor) and because two NPCs with different weights behave differently from the same FSM — a guard that is brave and a guard that is cowardly are the same states with different numbers. The weights are (d) until tuned against playtests; the tuning is a design task, not a code change. Utility scoring chooses between simultaneously-true FSM transitions; it does not add states and does not replace the FSM.

## 12a.5 Pathfinding — Dijkstra and A* (the algorithms, implemented in-house)

**The problem, stated once:** given a start, a goal, and a walkable surface with costs, find the cheapest path. **Dijkstra's algorithm** explores outward from the start in order of increasing cost and guarantees the cheapest path on non-negative edge weights — it is the correct baseline and the fallback when no heuristic exists. **A*** is Dijkstra plus an *admissible heuristic* (an estimate that never overestimates the remaining cost — Euclidean distance on open ground, octile distance on a grid), which focuses the search toward the goal and is the algorithm used in practice. Both are implemented in-house in package `ai.pathfinding` (no library is claimed); both operate on the same graph (nodes + weighted edges), with a grid graph adapter (consumed by click-to-move, ACTION_PLAN Issue 19) and a navmesh graph adapter, so they can be swapped and compared in a test, and the test asserts A* returns the same cost as Dijkstra on the same graph (A* is faster, not cheaper — if it returns a cheaper path than Dijkstra, one of them is wrong). **Dynamic replanning:** if the path is blocked after it was computed (a door closed, a box pushed into the corridor), the NPC replans from its current position; replanning is rate-limited (at most once per second per NPC (d)) so a blocked corridor does not become a pathfinding storm.

## 12a.6 Navigation mesh — walkable surfaces, built from the level

A **navmesh** is a mesh of convex polygons covering the walkable surfaces of a level; nodes are polygons (or their centroids), edges are the shared borders between adjacent polygons (portals), and a path is a polygon sequence smoothed into waypoints (string-pulling through portals). The navmesh is **generated in-house from the level geometry** (walkable = a surface the character controller can stand on: slope below the controller's max slope, clearance above the NPC's height — both from Chapter 09) at import time, and stored as an asset (`assets/nav/<level>.navmesh`) so it is built once, not every load. Generation quality is proven by the prototype in ACTION_PLAN Issue 44 (a test level with a corridor, a doorway, a staircase, and a blocked passage — the navmesh must route through the door, up the stairs, and around the blockage). **Terrain costs (§12a.10)** plug into the navmesh as per-polygon costs; the terrain chapter (Chapter 22) provides the cost field when it exists, and the navmesh works without it (flat cost) before then.

## 12a.7 Obstacle avoidance and steering — the last metre

A path gets the NPC to the right area; **steering** gets it through the last metre without walking into a moving box. Steering behaviours (design decisions, implemented in-house): **seek** (accelerate toward the next waypoint), **flee** (away from a threat), **avoidance** (a short raycast ahead; if an obstacle is within 2 m (d), steer around it), **separation** (push apart from nearby NPCs so two NPCs do not stack into one body). Steering outputs a desired velocity; the character controller (Chapter 09) turns it into movement, so an NPC and the player obey the same collision rules — an NPC that clips through a wall has a steering bug, not a physics exemption. A stuck detector (no progress toward the waypoint for 3 s (d)) triggers a replan (12a.5) and then a 'give up and return to patrol' fallback — an NPC that vibrates against a wall forever is a failed acceptance test.

## 12a.8 Patrol, tracking, fleeing — the behaviours that ship

- **Patrol:** a waypoint loop (positions in the NPC asset, editable in the editor); the NPC walks the loop, pauses at each waypoint (2 s (d)), plays the idle clip, and resumes. Waypoints are data, not code.
- **Tracking (chase):** on `seesPlayer`, the NPC requests a path to the player's position, re-requests it every 1 s (d) while the player is visible (the player moves; a stale path chases a ghost), and plays the run clip. On losing sight, it goes to the last seen position (`Search`), looks around (2 s (d)), and returns to patrol (`Return`) if nothing is found.
- **Fleeing:** on `health < threshold` or a scripted scare, the NPC picks a flee target (the waypoint farthest from the threat, or a scripted safe point) and paths there, playing the run clip. Fleeing is a state, not a special case of chasing in reverse.
- **Waiting / talking:** an NPC with no task idles at its post and, if the player comes within 2 m (d) and presses Interact, enters `Talk` (a script event, Chapter 12 — the dialogue itself is a script, not AI).

## 12a.10 Terrain costs — walking is not free everywhere

Each navmesh polygon carries a **cost multiplier**: A* minimises *cost*, not distance. The cost field is a pluggable interface (`TerrainCostProvider`); the terrain chapter (Chapter 22, Issues 30–31) implements it from the heightmap/biome data when terrain exists, and the flat level works with a constant cost before then. The integration is owned by Issue 31's checklist (a one-line hook), not by this chapter — this chapter defines the interface, the terrain chapter fills it.

## 12a.11 Performance — the budget that decides

NPC/AI runs on the 10 Hz tick: ≤ 2 ms per tick for 10 NPCs (d), ≤ 0.5 ms per A* query (d), ≤ 1 raycast per NPC per tick (12a.3). Pathfinding runs on the **logic thread** (Chapter 00 §0.2.3 — the fixed-timestep simulation thread), from a queue: an NPC requests a path, the request is processed in tick order on the logic thread, and the result is applied on the next 10 Hz tick, so a slow query delays an NPC by one tick, never by a frame hitch. If the budget is exceeded, the levers are, in order: fewer NPCs ticking per frame (stagger the tick), cheaper perception (fewer raycasts), and simpler paths (fewer replans) — never a silent removal of obstacle avoidance.

## 12a.12 Worked example, tests, acceptance

**Worked example:** the shadow in *Lantern Hall* — a rigged character (Chapter 11a) patrols a 4-waypoint loop around the hall, spots the player in its sight cone, chases along the navmesh around the central table (not through it), loses the player behind a pillar, searches the last seen position, and returns to patrol. **Tests:** unit — A* vs Dijkstra on the same graph (same cost, A* expands fewer nodes); navmesh generation on the test level (route exists through the door and up the stairs, none through the blocked passage); steering (an NPC with a box pushed into its path steers around it, never clips); integration — the shadow scenario above, scripted end-to-end, asserting the NPC never penetrates a wall by > 1 cm (the Chapter 09 tolerance) and never takes longer than the budget; manual — watch the shadow patrol for 5 minutes and confirm it never vibrates against a wall. **Acceptance:** patrol/chase/search/return all work on the test level; A* matches Dijkstra's cost; no wall penetration; budgets hold (d — recorded as diagnostics until re-baselined); all Phase 0–10 tests still pass.

## 12a.13 What Phase 10a deliberately does NOT do

No behaviour trees (the later phase, 12a.2); no dialogue system (dialogue is a Chapter 12 script); no learning/adaptation (no NPC remembers the player across sessions beyond the save data in Chapter 16); no flying/swimming NPCs (the navmesh is walkable surfaces only — a flying NPC is a different navigation problem); no crowd simulation. NPCs patrol, chase, flee, and talk — the four behaviours the example game needs, done well. NPC groups (leader/follower, formation, alert propagation — formerly §12a.9) were deleted in Iteration 2 and are not in Phase 10a; the section number is retired, not renumbered — see Issue 45 (5 points). Groups may return as a later scope decision, at a cost of Issue 45 back to 8 points (core 335 → 338, grand 514 → 517).

# 13 — Asset Pipeline / Import de asseturi (Phase 11)

> **Grounding note.** (c) To verify: glTF 2.0 tooling and the `.skp` position stated in the chapter (no stable open Java reader in 2026) at implementation time.

## 13.1 Goal

Make assets boring: a file dropped into `assets/` appears in the Content Browser, is validated, converted to the engine's runtime form, hot-reloads when edited, and is packaged correctly for every platform — with no manual step, no restart, and no "it works on my machine". At the end of Phase 11, dropping a new PNG, OBJ, OGG, or Lua file into the project makes it usable in the editor within seconds, and a broken file produces a named error, not a crash or a silent pink cube.

**Phase 11 split (11a early / 11b late) — defined here.** 11a (early) is the asset database + texture/audio import + hot reload (ACTION_PLAN Issue 07): it ships early because the editor (Phase 3) and audio (Phase 4) need assets before the renderer is complete. 11b (late) is mesh/glTF import + prefabs (Issue 22): it ships after animation (Phase 9), because meshes with skeletons need the animation system. The split is a scheduling fact, not two different pipelines — one asset database, one id rule (§13.1a).

## 13.1a Canonical asset-id rule — decided

**One rule:** asset ids are **path-relative** (`textures/brick.png`, `audio/sfx/door.ogg`) — the prefixed forms below are *built-in* ids only, and this is the one table of them (no other prefixed form exists): `primitive:triangle`, `primitive:quad`, `primitive:cube`, `primitive:plane`, `primitive:sphere`, `primitive:cylinder` (engine primitives); `material:white` (the built-in white material); `audio:sfx/<name>` (built-in engine sounds only, e.g. `audio:sfx/click`). A file asset never uses a prefixed id: `audio/sfx/footstep-01.wav`, not `audio:sfx/footstep-01.wav`. Every example in Chapters 02/03/05/13 is read against this rule; where an example used a prefixed id for a file asset, the path-relative form wins. **Compression owner:** texture compression is owned by Chapter 13 (this chapter), with Chapter 14 §14.8 referencing it — not described in three places that disagree. **KTX2:** LWJGL bundles no KTX2 loader; a KTX2 importer needs a named new library or a hand-written parser (to verify), or KTX2 is dropped from the format list. **Blender export settings:** the exact Blender export settings promised for FBX→glTF conversion are given in the implementation docs (ACTION_PLAN Issue 22) or the promise is deleted. **`.assetdb.json` locking:** a single file rewritten by editor and game — state the locking/merge rule (single-writer + atomic rename; crash mid-write leaves the previous file intact) in the implementation. **Mesh validation:** missing normals → computed with WARN; missing UVs on a mesh with a *textured* material is a named error, not a WARN with zero UVs (zero UVs produce a lit-but-black / stretched mesh that looks like a bug).

## 13.2 The asset database

Every asset has an **id** (a stable string, e.g. `textures/brick.png`, `meshes/chair.obj`, `audio/sfx/footstep-01.wav` — the id is the path relative to `assets/`, so it is human-readable and survives a move only if the move is done through the editor, which updates references), a **type** (texture, mesh, material, audio, scene, script, particle, animation, font), a **source path**, a **runtime form** (the converted/imported data), a **hash** of the source (to detect changes), and a **dependency list** (a material depends on its textures; a scene depends on its meshes/materials; a prefab depends on its parts). The database is a single file, `assets/.assetdb.json`, regenerated by scanning `assets/` — it is a cache, not a source of truth, and deleting it must be safe (the engine rebuilds it on next start, logging the rebuild). References between assets are by id, never by absolute path, and the editor's rename/move operation rewrites all referencing files (scenes, materials) in one transaction, with undo. A reference to a missing asset is shown in the editor with a red badge and the missing id; at runtime it becomes the magenta placeholder (Chapter 03) or silence (Chapter 05), never a crash.

## 13.3 Importers — one per type, each with validation

| Type | Source formats (Phase 11) | Imported form | Validation / rejection |
|---|---|---|---|
| Texture | PNG, JPG | GPU texture + mipmaps, sRGB flag per use (Chapter 03) | Zero-size, > driver max (downscale with WARN, Chapter 03), non-power-of-two is allowed (no NPOT restriction on 3.2 core) |
| Mesh | OBJ, glTF 2.0 (.gltf/.glb) | `Mesh` (positions, normals, UVs, indices, bone data if present) | Missing normals → computed with a WARN; missing UVs on a mesh with a *textured* material → named error (per §13.1a); missing UVs on an untextured mesh → WARN, UVs default to zero; degenerate triangles removed and counted; > 65,536 vertices uses 32-bit indices (logged) |
| Mesh — door | OBJ, glTF 2.0 (.gltf/.glb) | `Mesh` (door) | Door mesh origin at the hinge, enforced with a WARN (Chapter 11 §11.7) |
| Audio | WAV, OGG | Decoded PCM or streamed OGG (Chapter 05) | Unknown format, 0 duration, stereo positional → downmix WARN |
| Material | `.material.json` | `Material` (Chapter 03) | Unknown map id → WARN + magenta; metallic/roughness outside 0–1 → clamped with WARN |
| Font | TTF | SDF atlas (Chapter 03) | Missing glyphs for Romanian diacritics → ERROR at import (the font must cover ăâîșț) |
| Scene / script / particle / animation | JSON / Lua | As specified in their chapters | Schema version check, per their chapters |

FBX is **not** an importer in Phase 11: the format is proprietary, the SDK is closed, and a correct FBX importer is a project in itself. The honest path is glTF 2.0 (open, the industry interchange format in 2026, exported by Blender, Maya, and the modelling chapter) plus OBJ (simple, universal). FBX files are converted by the user in Blender to glTF before import, and the docs say so with the exact Blender export settings. `.skp` (SketchUp) import is covered in the modelling chapter (Chapter 14): direct `.skp` reading is not feasible in pure Java without Trimble's SDK, so the supported path is SketchUp → export OBJ or COLLADA natively, or glTF via a named extension (verify which one, in the user's SketchUp version) → import here, plus the engine's own modeller (Chapter 14) as the native alternative.

## 13.4 Hot reload — the watcher

A file watcher (JDK `WatchService`, or a 1-second poll on platforms where it is unreliable — decide once, document it) monitors `assets/` recursively. On change: re-import the file, update the asset database, and notify every system that holds the asset — the renderer swaps the texture/mesh (the old GPU resource is deleted after the swap, not before, so there is no frame with a missing texture), the audio manager reloads the clip, the scripting system reloads the Lua (Chapter 12), the scene reloads the material. If re-import fails, the old version keeps running and the error is shown in the editor console with the file and line — the Chapter 12 rule, applied to every asset type. Hot reload is disabled in a shipped build (a shipped game does not watch its own files) via a single flag, `engine.hotReload`, default on in the editor and in development, off in release. **Determinism note:** hot reload during a determinism test (Chapter 09) invalidates the test — the test harness disables the watcher, documented in the test setup.

## 13.5 Prefabs — linked copies, done properly

A **prefab** is a scene fragment saved as `assets/prefabs/<name>.prefab.json` (the same entity/component JSON as a scene, Chapter 02, plus a `prefabVersion`). Instantiating a prefab creates entities that **reference** the prefab: editing the prefab in the prefab editor updates all instances; an instance can **override** a field (e.g. one chair is red), and the override is stored on the instance as a diff (`overrides: { "MeshRenderer.material": "material:red" }`), shown in the Details panel with a "revert to prefab" button per field. Breaking a prefab link ("Unpack") converts the instance to plain entities. This is the design that Chapter 04 deferred — it arrives here because it needs the asset database (to track which scenes use which prefab) and the importer (to load the fragment). The asset database records prefab usage, so deleting a prefab lists every scene that uses it and refuses without confirmation.

## 13.6 Textures in the pipeline — atlas, packing, mipmaps, compression (this section owns compression detail; Chapter 14 §14.8 references it)

The pipeline generates mipmaps on import (not at load time, so load is fast), packs small UI/sprite textures into atlases (with a padding of 2 px to prevent bleeding, and a packing report naming the atlas fill rate), and compresses per platform at **build** time (Chapter 18): BC7/BC3 on Windows, ASTC/ETC2 on Android, ASTC on iOS — the source stays PNG, the shipped form is platform-specific, and the choice is made by the packaging step, not by the artist. The modelling chapter (Chapter 14) specifies how a texture painted onto a modelled object flows through this pipeline with no manual re-import: the modeller writes the texture into `assets/textures/` and the material into the asset database in the same operation, so the level editor sees it immediately.

## 13.7 Test cases and acceptance criteria

Unit: importer validation for each type (one valid, one corrupt file per type — corrupt produces a named error, not an exception that escapes); reference rewriting on rename (rename a texture, assert the material file's id changed and the old id appears nowhere); prefab override diff (apply an override, save, reload, assert the override survives and reverting restores the prefab value). Integration: drop 20 mixed files into `assets/`, assert all appear in the Content Browser within 5 s; edit a texture in an external editor, assert the viewport updates without a restart; delete the asset database, restart, assert it rebuilds and the scene still loads. Manual: the "new artist" test — a person who has never seen the project imports a Blender glTF model and a PNG texture and places them in a level, using only the docs, in under 20 minutes.

**Acceptance:** all importers work, hot reload works for every type, prefabs link and override correctly, and all Phase 0–10 tests still pass.

## 13.8 What Phase 11 deliberately does NOT do

No FBX importer, no direct `.skp` reader (see 13.3 and Chapter 14), no asset store / online marketplace, no version control inside the editor (Git is the version control — the plan documents the `.gitignore` for generated files: thumbnails, the asset database, logs, user settings, autosaves), no procedural asset generation beyond the primitives (terrain/vegetation are Chapters 22–23).


# 14 — 3D Modelling Engine / Modelare 3D (SketchUp-like) — dedicated chapter

> **Grounding note.** (c) To verify: SketchUp's export formats in the user's version, the `.skp` openness claim, and the per-platform texture-compression formats at build time; see Chapter 24.

## 14.1 Goal and the bar

Build a **built-in 3D modeller** inside the engine — not a separate program, not a plugin for Blender — with the controls and ease of use of Google SketchUp. The bar, set by the user, is explicit and testable: **a beginner must be able to make a simple house/room in minutes, like in SketchUp.** If a first-time user cannot build a house (four walls, a floor, a pitched roof, a door hole, a window hole) in under 15 minutes with no tutorial beyond the toolbar tooltips, the modeller has failed, however powerful its internals are. The modeller lives in the editor (Chapter 04) as a mode: `Editor → Modelling` (or a toolbar tab), sharing the viewport, the undo stack, the asset database, and the renderer — a model created here is an asset the moment it is saved, with no export/import step (see 14.8).

## 14.2 Why built-in, and what it is not

The modeller is for **architectural and prop modelling**: rooms, houses, furniture, crates, doors, fences, simple characters-as-boxes — the geometry a level needs. It is **not** a replacement for Blender for organic sculpting, high-poly characters, or film-quality assets; those are imported as glTF (Chapter 13). The modeller's geometry is **polygonal, face-based, with push/pull as the primary operation** — the SketchUp paradigm — not a sculpting or a CAD-parametric paradigm. Its data model is a **mesh with faces, edges, and vertices, plus groups/components and per-face materials** (14.5–14.6). A model is stored as `assets/models/<name>.model.json` (the engine's native format, human-readable, versioned like a scene) and can be exported as OBJ/glTF (14.7). The modeller is a large feature; it is therefore split into 14A (draw + push/pull + inference, the house in minutes), 14B (groups/components, materials, measurements), and 14C (textures/UV, import/export, polish). Each sub-phase ends with the house test passing a little better.

## 14.2a Geometry engine — stated, not implied

Push/pull that 'cuts a hole' is a Boolean operation. This chapter specifies the *gesture*; the geometry engine underneath (B-rep kernel / CSG library / algorithm) is a named evaluation gated inside ACTION_PLAN Issue 25 (14A) as a checklist item — there is no standalone B-rep/CSG spike issue; no modeller sub-phase starts until the kernel is named. **Axis colours in the engine's Y-up convention:** X red, Y green (up), Z blue — matching Chapter 04 gizmos. SketchUp is Z-up; the difference is stated explicitly wherever SketchUp colours are quoted, and the old 'Up = blue/Z' mapping does not apply. **Open geometry:** 'Orient Faces' / back-face tint state the rule for open surfaces (a single wall has no outward direction). **Modeller performance budget:** a house with 10,000 faces, inference evaluated per mouse move — budget stated in the implementation (d). The house test (§14.9) is owned by this chapter; the release checklist runs it (see §14.9) — only when the stretch modeller is done, otherwise skipped and recorded as skipped. It is run on every modeller sub-phase with a recorded baseline.

## 14.3 Tools — the SketchUp toolset, faithfully

| Tool | Shortcut | Behaviour |
|---|---|---|
| Select | Space | Click a face/edge/vertex/group; drag a box to select (left-to-right = fully inside, right-to-left = touching — the SketchUp convention, shown in the status bar); Shift adds, Ctrl toggles |
| Line | L | Click to place points; each click adds a segment; a closed loop of coplanar edges creates a face automatically (the SketchUp rule — a face appears the moment a loop closes, with a small highlight preview of the face that *would* be created) |
| Rectangle | R | Click two corners (or type `3,2` + Enter for exact size — see 14.4); creates a face immediately |
| Circle | C | Centre + radius (type a radius, or a segment count e.g. `24s` for a 24-sided circle, like SketchUp); creates a face |
| Arc | A | Centre, start, end; creates an edge chain, closes a face when combined with lines |
| Push/Pull | P | Click a face, drag (or type a distance + Enter) to extrude it along its normal; push a face into a solid to cut a hole (a door/window opening); push/pull on a face with a hole in it extrudes the ring correctly; double-click repeats the last push/pull distance on another face |
| Move | M | Drag a selection; inference (14.4) applies; arrow keys lock to an axis (Up = green/Y, Left = blue/Z, Right = red/X — the engine's Y-up convention from §14.2a, not SketchUp's Z-up; the axis is shown in the status bar) |
| Rotate | Q | Click a centre, drag to rotate around the axis normal to the current view plane; type an angle + Enter; hold Ctrl to copy-rotate |
| Scale | S | Drag a corner/edge/face handle; type a factor (`2` or `0.5`); hold Ctrl to scale about the centre |
| Eraser | E | Click an edge to delete it (and merge its two faces if coplanar — the SketchUp softening rule); Shift-click hides an edge instead of deleting it |
| Tape Measure | T | Click two points to measure (shows the distance in the status bar and in the Measurements box); Ctrl-click creates a guide line/point; typing a value after measuring resizes the model (the SketchUp "resize the world" behaviour, with a confirmation dialog because it is destructive) |
| Paint Bucket | B | Click a face to apply the current material (see 14.6); Alt-click samples the material of the clicked face |
| Orbit / Pan / Zoom | Middle-drag / Shift+middle-drag / wheel | Always available, whatever tool is active (14.4) |

Every tool shows its current state in the **status bar** ("Line: click the first point", "Push/Pull: drag the face, or type a distance") and the **Measurements box** (bottom-right, the SketchUp "VCB" — it always shows what the active tool is expecting: a length, an angle, a radius, or a scale factor, and typing a number + Enter applies it). A tool with no status-bar text is unfinished. Keyboard shortcuts are shown in the toolbar tooltips and in the Tools menu, and are remappable through the same bindings file as the game (Chapter 06 — the editor's shortcuts are actions in the same `ActionMap`, so a user who remaps a key does not break the editor).

## 14.4 Inference, snapping, and navigation — the SketchUp feel

**Inference** is the feature that makes SketchUp feel intelligent, and it is the modeller's highest-priority system after push/pull. While drawing or moving, the engine continuously infers: **endpoints** (a vertex — green dot), **midpoints** (cyan dot), **face centres**, **on-face** (the cursor is on a face — the face highlights), **on-edge**, **parallel/perpendicular to an axis** (a coloured dashed line, red/green/blue, with the tooltip "On Red Axis"), **parallel to an existing edge**, and **intersection** (two inference lines crossing — a black dot). Inferred points snap: the cursor's 3D point is the inferred point, not the raw raycast point, when an inference is active, and the inference is shown as a coloured line + dot + tooltip naming it ("Endpoint", "Midpoint", "On Face", "Parallel to Red Axis"). Inference can be locked (hold Shift to lock the current inference direction — the SketchUp Shift-lock, essential for drawing a line parallel to a wall). **Snapping:** length snapping (default 0.1 m, configurable) and angle snapping (15° for rotate) — both toggleable in the toolbar, with the current values visible. **Navigation (SketchUp-like mouse controls, exactly):** orbit = middle-mouse drag (or left-drag with the Orbit tool); pan = Shift + middle-drag; zoom = wheel (toward the cursor point, Chapter 04 rule); zoom extents = Shift+Z (frames the whole model); previous view = the editor's camera history (Backspace steps back through camera positions — a small feature that saves real time). The ground plane shows the red/green axes through the origin (the SketchUp origin axes), and the grid is 1 m with 0.1 m minor lines. A beginner who has used SketchUp must feel at home in under a minute; a beginner who has not must be able to orbit, draw a rectangle, and push/pull it into a box from the tooltips alone.

## 14.5 Groups and components

A **group** is a set of faces/edges that move and edit as one (double-click to enter the group and edit inside it; click outside to exit; the rest of the model fades to 50% while editing a group — the SketchUp isolation cue). A **component** is a group with a definition: every instance shares the definition, so editing one window updates every window in the house — the feature that makes a house with 8 identical windows a 2-minute job instead of a 20-minute one. The Outliner (Chapter 04) shows groups/components with their names; the Details panel shows a component's instance count and a "Make Unique" button (which breaks one instance off into its own definition). Copying a component (Ctrl-C / Ctrl-V, or Move + Ctrl for a copy) creates a new instance, not a new definition. A component's definition is an asset (`assets/models/components/<name>.model.json`) so it can be reused across levels. **Nesting:** groups inside components inside groups, to a reasonable depth (the UI warns beyond 5 levels — deep nesting is a modelling smell, and the warning is a nudge, not a block).

## 14.6 Materials — per-face, and the measurements box

Materials are assigned **per face** (a wall's outside face can be brick, its inside face plaster, its top face plain — the SketchUp per-face rule, and the reason a house looks right). The material is a reference to the engine's `Material` (Chapter 03): the Paint Bucket applies it, the Details panel shows the selected face's material, and a face with no material shows the default (light grey, with a subtle face-orientation tint: front faces white-ish, back faces blue-grey — the SketchUp back-face colour, so an inside-out wall is visible immediately). **Face orientation matters:** the modeller enforces consistent winding (a face's normal points outward from the solid it bounds, where the solid is detectable); the "Orient Faces" command fixes a selection's winding, and the "Show Back Faces" viewport toggle makes reversed faces obvious. **Measurements:** the Measurements box (14.3) accepts lengths in metres (default), centimetres (`150cm`), and millimetres, and the model has a unit setting (metres, the engine's unit — the modeller never works in inches internally, and a user who types inches gets a conversion with a note). The Tape Measure tool reports distances, and the Entity Info panel (Details) reports a selection's area, volume (for a closed solid), and edge/face counts.

## 14.7 Import / export — honest format limits

| Format | Import | Export | Notes |
|---|---|---|---|
| OBJ | Yes (Chapter 13 importer, reused) | Yes | Loses groups/components structure (becomes one mesh + per-face materials as groups) — documented |
| glTF 2.0 | Yes (Chapter 13) | Yes | The recommended interchange format; preserves materials (PBR), groups as nodes |
| FBX | No (Chapter 13 rule) | No | Convert in Blender to glTF; the docs give the exact steps |
| `.skp` (SketchUp) | **Not directly, honestly** | No | `.skp` is a proprietary Trimble format; no stable open Java reader exists in 2026, and the SDK is C++ with a licence. Supported path: in SketchUp, File → Export → glTF/OBJ/COLLADA, then import here (Chapter 13). The modeller itself is the native alternative: a user who wants a SketchUp-like workflow uses this modeller, not a `.skp` file. If Trimble later publishes an open reader, the import is a new phase, not a hidden assumption. |
| Engine native `.model.json` | Yes (native) | Yes (native) | Full fidelity: groups, components, per-face materials, UVs, guides |

Export writes the file, logs the path, and reports what was lost (e.g. "Exported as OBJ: 3 components flattened, 2 guide lines omitted") — an export that silently loses data is a bug, an export that reports it is a tool.

## 14.8 Textures — painting, UV mapping, and the direct-to-game pipeline (mandatory)

**The rule: a texture attached to a modelled object goes directly into the final game's resources / asset bundle — no manual re-import step.** The modeller and the asset pipeline are one system, and this section is the contract for it.

**Painting / UV mapping (simple, SketchUp-like):** each face has a UV mapping generated automatically from its geometry (planar projection from the face's plane, scaled by the texture's real-world size — e.g. a brick texture at 1 m = 1 tile, so a 3 m wall shows 3 bricks across, and the scale is editable per material as `textureScale` in metres). The user can: paint a texture onto a face with the Paint Bucket (pick a texture from the Content Browser or import one — see below); adjust the mapping by dragging the texture on the face (position), dragging a corner (scale/rotate — the SketchUp texture-position pins, simplified to drag-to-move and a rotate handle), and choosing "Projected" vs "Wrapped" for curved faces (cylinders get a cylindrical projection). There is no manual UV unwrapping in the modeller — unwrapping is a Blender job, and the plan says so; the modeller's UVs are automatic, predictable, and editable in the simple ways a house needs. **Material slots per face:** a face holds one material id; the material holds up to four texture slots (albedo, normal, roughness, metallic — Chapter 03). The Details panel for a selected face shows all four slots with thumbnails and a "clear" button per slot.

**Texture import (PNG/JPG):** drag a PNG/JPG from the OS onto the viewport or the Content Browser → the file is **copied into `assets/textures/`** (never referenced from its original location — a texture that lives in Downloads is a texture that breaks on another machine), imported through the Chapter 13 pipeline (validated, mipmaps generated, hash recorded), and appears in the Content Browser immediately, ready to paint. The copy preserves the original file name (sanitised to lower-case hyphenated) and logs the destination path. A JPG is accepted (lossy, but users have JPGs) with a note in the import log that PNG is preferred for albedo; a texture over 4096 px on any side is downscaled to 4096 with a WARN (the driver limit, Chapter 03).

**Atlas / packing:** at **build** time (Chapter 18), the packaging step packs the small textures of a level (icons, decals, and any texture flagged `atlas: true` in its import settings) into atlases (2048×2048, 2 px padding, max 90% fill (d) — the packing report lists the fill rate and any texture that did not fit). Large textures (walls, floors) are **not** atlased — atlasing a 2048 px brick texture wastes memory and breaks tiling (a tiled texture cannot live in an atlas, because its UVs wrap). The modeller flags a material's texture as `tiling: true` by default when its UVs repeat, and the packer respects the flag. **Mipmaps:** generated at import (Chapter 13), stored with the texture, and shipped — the runtime never generates mipmaps at load time in a shipped build. **Compression per platform (build time):** owned by Chapter 13 §13.6 — the formats (Windows BC7/BC3, Android ASTC/ETC2, iOS ASTC) are specified there, not repeated here. The compression is lossy and is therefore **previewed in the editor**: the Content Browser's texture preview has a "Show compressed (Android)" toggle that shows the ASTC-compressed version, so an artist sees the compression artefacts before shipping, not after. **Packaging into the shipped game:** the build/publish pipeline (Chapter 18) collects, for the target platform, every texture referenced by the shipped scenes/materials/models (the asset database's dependency graph, Chapter 13 — an unreferenced texture is not shipped, and the build log lists the shipped set with sizes), converts each to the platform's compressed form, and writes them into the platform bundle (Windows: `game/assets/` next to the exe; Android: the APK/AAB `assets/`; iOS: the app bundle's resources). The modeller's part of this contract is small and absolute: **when a texture is painted in the modeller, the modeller writes the texture file, the material, and the asset-database entry in the same save operation, and the level editor sees the result without a restart.** If any of those three writes is missing, the texture is not "in the game" — it is a preview, and the UI must not claim otherwise.

## 14.9 Undo, and the house test

Undo is the editor's `UndoStack` (Chapter 04) with modeller commands: `DrawFaceCommand`, `PushPullCommand`, `MoveGeometryCommand`, `PaintCommand`, `GroupCommand`, `DeleteGeometryCommand` — each storing before/after geometry (as a serialised fragment, so undo is exact, not approximate). A push/pull drag is one command (committed on release, Chapter 04 rule). **The house test (acceptance):** a beginner, with only the toolbar tooltips, builds: a 6×4 m floor, four 2.6 m walls, a pitched roof (two rectangles + push/pull + a ridge), a door hole (rectangle on a wall + push/pull through), a window hole, paints the outside brick and the inside plaster, groups the roof as a component, and saves — in under 15 minutes, with the result rendering correctly in the level editor and in play mode. The test is run on every modeller sub-phase, and the time is recorded; if the time rises, the modeller got harder, and that is a regression.

## 14.10 What this chapter deliberately does NOT do

No sculpting, no subdivision surfaces, no parametric/CAD history tree, no UV unwrapping, no rigging in the modeller itself — rigging is Chapter 11a (the modeller produces the mesh; the rig is built there) — no direct `.skp` reading (14.7), no texture painting in 3D with a brush (painting is per-face, SketchUp-style — a brush-based texture painter is a later phase, gated on a game that needs it).



## 14.11 Voice-dictation generation — Tinu dictates, the engine builds (stretch, after Windows ships)

> **Grounding note.** (a) Verified: nothing in this plan generates a mesh from speech today; the pieces it composes do exist in this plan — the modeller's primitives and procedural rules (this chapter), auto-rigging (Chapter 11a), the asset pipeline and basic textures (Chapter 13), the editor (Chapter 04), and NPC/AI (Chapter 12a, which consumes the generated characters). (c) To verify: the speech-to-text engine is **not named** in this plan — it is chosen by the spike inside ACTION_PLAN Issue 49 (on-device vs cloud, Romanian + English support, offline behaviour, licence/cost); no STT library, cloud service, or model is claimed to exist or to work until that spike reports. No large language model is claimed or required anywhere in this pipeline. (d) Unmeasured estimate / placeholder: every accuracy and time budget in this section.

**The requirement (Tinu's words, restated):** when the game engine exists, Tinu wants to dictate with his voice what he wants to make — what object or character — and the engine realises the mesh and the object, including the skeleton with automatic rigging. There is **no separate agent that models the skeleton** — the engine itself does it, on dictation. This section is that requirement, specified as a system.

**The pipeline (voice → object):** (1) **Capture** — the editor (or a dictation panel in the game) records speech (microphone permission is the user's, per OS; recording is explicit — a push-to-talk button or a record toggle, never ambient listening). (2) **Speech-to-text** — the recording is transcribed to text (Romanian **and** English, because Tinu dictates in both — the spike in Issue 49 must demonstrate both languages on the same engine, or the engine is rejected). (3) **Interpretation** — an in-house, rule-based intent parser maps the transcript to generation parameters: *what* (object/character type — 'a wooden chair', 'a guard', 'a house'), *size* (numbers in the dictation, or defaults from the type), *material* ('wood', 'brick', 'metal'), and *pose* ('standing', 'sitting' — for characters). The parser is rules + a synonym table, not a language model — its vocabulary is the modeller's own catalogue of types and materials, so an unrecognised word is a named error ('I did not understand "gazebo" — known types are …'), never a hallucinated object. (4) **Generation** — the parameters drive the modeller's procedural generation (primitives + the rules of this chapter for objects; a body-plan template + proportions for characters), the skeleton is built by the Chapter 11a auto-rigger, and basic textures are applied from the Chapter 13 catalogue (procedural wood/brick/metal, or a flat colour where no texture exists — 'basic textures' means the object is never untextured, not that it is beautifully textured). (5) **Draft, then verify** — the generated object lands in the editor as a **draft entity**, highlighted, *never* auto-added to the shipped scene: the user inspects it (scale, proportions, rig check with a walk-cycle preview for characters — Chapter 11a), edits it with the normal modeller tools, and presses **Accept** (it becomes a normal asset) or **Discard** (it is deleted, and the dictation + parameters are logged so a repeated failure is visible). A generated object the user has not accepted cannot ship. Dictated characters are generated in a T-pose/A-pose (Chapter 11a §11a.9), or the auto-rigger cannot rig them.

**What it does NOT do (v1):** no photorealistic generation; no voice-driven animation or scripting ('make him dance' is not a v1 command — animation is Chapter 11 clips, scripting is Chapter 12); no voice control of the editor itself beyond the dictation panel ('delete that wall' is a later phase); no cloud dependency promised — if the chosen STT engine needs the network, the plan says so and the offline behaviour (dictation unavailable, editor unaffected) is specified in Issue 49. **Acceptance:** dictation in Romanian and in English each produce the intended object type on the test phrase list (10 phrases per language, recorded in Issue 49); a dictated character is auto-rigged and plays a walk cycle (Chapter 11a acceptance); no generated object reaches a shipped scene without an explicit Accept; all Phase 0–14 tests still pass.

# 15 — Camera Modes / Moduri de cameră — first-person AND isometric, first-class

> **Grounding note.** (c) To verify: no external library is claimed here; the isometric angle is a geometric definition, checked by the projection test in the chapter.

## 15.1 The commitment

The engine supports making **first-person games AND isometric-view games** — both first-class, not an afterthought. "First play" in the user's words means **first-person**. This chapter is the contract for both, plus the other modes a complete engine needs, as **switchable camera modes in the engine and in the editor**. A game that can only be first-person is not a general engine; a game whose isometric mode is a hacked perspective camera with a long lens is not an isometric mode. Both modes have their own controller, their own projection, their own input mapping, their own editor tooling, and their own worked example — *Lantern Hall* built twice, once in first-person and once in isometric, proving the same level, the same scripts, and the same assets serve both.

## 15.2 The mode system — one camera component, five modes

```java
public final class Camera implements Component { // extends the Chapter 03 Camera
  public CameraMode mode = CameraMode.FIRST_PERSON;
  public float fovDegrees = 60f; public float nearPlane = 0.1f; public float farPlane = 1000f;
  public float orthoSize = 10f; // orthographic half-height in metres (isometric / top-down)
  public boolean isMain = true;
}
public enum CameraMode { FIRST_PERSON, THIRD_PERSON, ISOMETRIC, TOP_DOWN, FREE }
public interface CameraController { void update(Scene scene, Entity camera, float dt); }
public final class CameraDirector {
  public void setMode(CameraMode mode); public CameraMode mode();
  public void setTarget(Entity target); // the entity the camera follows (player, or a focus point)
  public void transitionTo(CameraMode mode, float seconds); // smooth blend, not a cut (unless instant is requested)
}
```

Rules: the mode is a property of the **camera entity in the scene** (so a level can start isometric and switch to first-person for a cutscene, and the switch is data), and the `CameraDirector` is the runtime that owns the active controller and the transitions. Switching modes never recreates the camera entity and never reloads the scene — it swaps the controller and blends the transform over the transition time (default 0.8 s, ease-in-out), because a hard cut on a mode switch feels like a bug. The editor can switch modes at any time (a toolbar dropdown + keys 1–5), and the game's mode is set by the scene's camera component, overridable by a script (`Camera.setMode(...)` — added to the Lua API, Chapter 12) and by the settings (a "preferred camera" option for games that offer both).

## 15.3 First-person — the mode, precisely

**Projection:** perspective, FOV 60° default (50–110° in settings, Chapter 07), near 0.1, far 1000. **Position:** the camera sits at the player entity's eye height (1.6 m above the feet, configurable per character in the `CharacterController` component), at the player's position + eye offset, with no visible player body by default (a first-person game where you see your own legs is a feature, not the default — a viewmodel, e.g. hands holding a lantern, is a separate `Viewmodel` component, rendered with a second pass that ignores the main camera's depth, and is deleted unless a task owns it — no milestone or issue owns it as written). **Rotation:** yaw from the mouse X (or right stick X), pitch from the mouse Y (or right stick Y), clamped to ±89° (looking straight up/down flips the view — the clamp is a named rule, not a tuning accident), with the Chapter 06 sensitivity and invert-Y settings applied. **Movement:** the camera follows the character controller exactly (Chapter 09) — the controller moves, the camera is parented to its eye position, and there is no lag or smoothing on the camera itself (smoothing a first-person camera causes motion sickness; the only smoothing is on the *player's* velocity, in the controller). **Head bob:** a tiny, optional bob (amplitude 0.02 m, frequency tied to step rate, disabled by default, with an accessibility toggle in Chapter 16's save/localisation chapter — head bob is a motion-sickness trigger, so it is off unless the player asks for it). **Interaction:** the interaction raycast (Chapter 06/09) fires from the camera centre — the centre dot in the HUD (Chapter 08) is the first-person interaction point. **Lantern Hall in first-person:** the player walks the hall at eye level, the lanterns glow at eye height, the shadow appears around a corner at the end of a corridor — the horror/exploration feel comes from what you *cannot* see, and the lighting (Chapter 03) does the work.

## 15.4 Isometric — the mode, precisely (not a long-lens perspective)

**Projection:** **orthographic** — this is the defining technical fact, and the plan states it without hedging. A perspective camera with a narrow FOV and a long distance is *not* isometric: it still has perspective convergence (parallel lines meet), and a level built for it looks wrong at the edges. Isometric uses an orthographic projection with a fixed rotation: yaw 45°, pitch 35.264° (the true isometric angle, `arcsin(tan 30°)` — the angle where the three axes are equally foreshortened), looking at the focus point. The plan also supports the common 2:1 dimetric variant (yaw 45°, pitch 26.565° (arctan(1/2)), the angle for 2:1 tiles) as a setting (`isometricAngle: TRUE_ISO | DIMETRIC_2_1`), because a tile-based game needs 2:1 and a free-form game needs true isometric, and the engine must not force one. **Ortho size:** the orthographic half-height in metres (default 10 m — the visible height of the hall at the default zoom), adjustable by zoom (wheel: ortho size 4–30 m, smooth, with the zoom centred on the cursor's ground point — the Chapter 04 rule). **Position:** the camera orbits the focus point at the fixed isometric rotation, at a distance that is irrelevant to the picture (orthographic has no distance falloff) but matters for culling and shadows — the engine places it at a fixed 50 m along the view direction, and the shadow camera follows it. **Rotation:** the view can be rotated in 90° steps (Q/E or the editor's rotate buttons — rotating an isometric view by 90° shows the other side of the building, the essential isometric navigation action), with a smooth 0.5 s rotation animation between steps; free rotation is the FREE mode (§15.5), not isometric. **Movement:** the camera pans (WASD / arrow keys / middle-drag / edge-of-screen on desktop, with edge-pan toggleable and off by default because it steals the mouse), and follows the player (the focus point lerps to the player position, with a dead zone of 1 m so the camera does not jitter on small movements, and a look-ahead of 1 m in the movement direction so the player is not always dead-centre). **Input in isometric:** click-to-move is the expected interaction (click the ground → the character pathfinds/walks there — the pathfinding is the shared A* implementation (ACTION_PLAN Issue 44, `ai.pathfinding`) via its grid graph adapter in this phase (straight-line + wall-slide was cut: it gets the player stuck behind furniture)), click an entity to select/interact with it (the interaction raycast fires from the click point through the orthographic frustum — a different ray construction from perspective, and a named test), and the HUD prompt changes from "Press E" to "Click to interact" when the mode is isometric (the prompt reads the mode, it is not hard-coded). **Lantern Hall in isometric:** the same hall, the same lanterns, the same shadow — seen from above at 45°/35.264°, the roof hidden (a "hide roof / cutaway" toggle, see 15.6, because an isometric player cannot see inside a roofed room without it), the player a small figure walking between the lanterns, the shadow a visible patrol route on the floor. The game is the same; the *reading* of the game is different — and that is the point of proving both modes on one level.

## 15.4a Transition input, cameras

During the 0.8 s mode transition, input is *ignored for movement* (stated here; the player cannot move mid-blend). **Cameras:** Chapter 03 §3.2.1 ('exactly one camera may have `isMain = true`') is clarified — any number of `isMain=false` cameras may exist; the `CameraDirector` chooses between them by mode, and the fallback is FREE if the target is destroyed.

## 15.5 Third-person, top-down, and free — the other three modes

**Third-person:** perspective, FOV 60°, the camera behind and above the player, looking at the player's head. Third-person uses a shoulder offset with wall pull-in, minimum 0.5 m from the player (Issue 18). **Top-down:** orthographic, pitch 90° (straight down), the mode for a map view or a level-overview in the editor. **Free (editor / spectator):** perspective, WASD + QE + mouse-look, no collision, no target — the editor's camera (Chapter 04) and the spectator mode after death/win.

## 15.6 Cutaway, occlusion, and the isometric room problem — solved, not ignored

An isometric camera looking at a room with a roof and four walls sees the roof, not the room. The engine solves this with three tools, all in the same phase as isometric: **(a) Cutaway / hide-roof:** any entity tagged `roof` (a tag, not a collision layer — see Issue 20) is hidden when the camera is isometric/top-down and the roof is between the camera and the focus point (a per-frame check: raycast from the camera to the focus; any roof entity hit is faded out over 0.3 s). **(b) Wall fading:** walls on the camera side of the focus point (the south and east walls in the default orientation) fade to 30% opacity when they occlude the player (same raycast, per wall, with a hysteresis of 0.5 m so walls do not flicker at the boundary). **(c) X-ray toggle:** in the editor, a "Show interior" button hides all roofs and camera-side walls at once. The fading is by material opacity (the material's `transparent` flag is set dynamically — the renderer already sorts transparent objects, Chapter 03), and the fade is a material property change, not a shader hack. A level that is unplayable in isometric because of its roof is a level-design bug the engine must help the designer see, and the cutaway tools are that help.

## 15.7 Controls table — all modes, one place

| Action | First-person | Third-person | Isometric | Top-down | Free |
|---|---|---|---|---|---|
| Look / orbit | Mouse / right stick | Mouse / right stick | Q/E rotate 90° | Q/E rotate 90° | Mouse (RMB held) |
| Move camera | (follows player) | (follows player) | WASD/arrows pan, wheel zoom | WASD pan, wheel zoom | WASD+QE fly |
| Zoom | FOV setting only | Wheel (distance 2–8 m) | Wheel (ortho 4–30 m) | Wheel (ortho 4–30 m) | Wheel (speed) |
| Interact | E / centre raycast | E / centre raycast | Click entity / click-to-move | Click entity | — |
| Switch mode | Keys 1–5 (editor + debug) / script / settings | same | same | same | same |

## 15.8 Worked example — Lantern Hall, both ways, and the switch

The scene `lantern-hall-01.scene.json` has **two** camera entities: `Camera_FirstPerson` (mode FIRST_PERSON, isMain) and `Camera_Isometric` (mode ISOMETRIC, isMain=false). The game starts first-person. A script (`camera.lua`, or a settings toggle "Camera: First-person / Isometric") calls `CameraDirector.transitionTo(ISOMETRIC, 0.8)`: the view pulls up and out over 0.8 s, the roof fades, the walls on the camera side fade, the HUD prompt changes to "Click to move", and the player clicks the ground to walk — the same character controller (Chapter 09), the same lantern scripts (Chapter 12), the same win condition. The acceptance test plays the level to completion **twice**, once in each mode, and both must be winnable. A mode in which the level cannot be completed (e.g. the isometric camera cannot see the exit) is a failed mode, and the fix is a level or cutaway change, not a note in the docs.

## 15.9 Tests and acceptance

Unit: isometric projection matrix (a cube at the origin projects with the three visible faces equally foreshortened — assert the projected edge lengths are equal within 1%); ortho zoom (ortho size 10 → 5 halves the visible height, assert via the projection matrix); mode-transition blending (at t=0.4 of a 0.8 s transition, the camera transform is the midpoint, within tolerance); cutaway raycast (a roof between camera and focus is detected and faded, a roof elsewhere is not). Integration: load *Lantern Hall*, switch through all five modes, assert no crash and the main camera is always valid; play the level to completion in first-person and in isometric (scripted inputs, Chapter 06's fake input). Manual: a player completes the level in isometric with click-to-move only, and reports the roof/wall fading as "I could always see the player".

**Acceptance (M5 — first-person, with input):** first-person is first-class — its own controller, projection, input, and a completed playthrough of *Lantern Hall*; all Phase 0–6 tests still pass.

**Acceptance (M10a — all five modes):** first-person and isometric are both first-class — each has its own controller, projection, input, editor tooling, and a completed playthrough of *Lantern Hall*; the other three modes work; switching modes never crashes and never loses the player; all Phase 0–11 tests still pass.


# 16 — Save / Load, Localisation & Accessibility / Salvare, localizare, accesibilitate (Phase 12)

> **Grounding note.** (c) To verify: the exact user-data directory per OS (see 16.2) against the OS documentation at implementation time; no library version is claimed here beyond the verified Java 21 / LWJGL 3.4.1 baseline.

## 16.1 Goal

Let the player stop, come back, and continue — and let a player who does not speak English, cannot see small text, or cannot use a mouse play the game. At the end of Phase 12 the game saves progress and best time, loads it on start, offers English and Romanian, and ships the accessibility options in 16.5. Save/load is the feature players notice only when it fails; localisation and accessibility are the features that decide who can play at all.

## 16.2 Save/load — format, location, and safety

A save is one JSON file per slot, `save-slot-<n>.json`, format `engine-save`, versioned (same rules as scenes, Chapter 02: unknown version rejected with a named error, unknown fields warned and preserved). Contents: current level id, player position/rotation, lanterns collected (ids, not a count — a count cannot distinguish *which* lanterns), elapsed time, best time (separate, survives a new game), settings snapshot (so a save made on HIGH does not force HIGH on a different machine — the save stores the *game* state, the settings file stores the *player* state, and the two are never confused), so a loaded game continues the same patrol, not a reshuffled one. (No 'random seed state' is saved: no chapter defines a seed-state serialisation format for physics/particles/scripts.) **Location (to verify per OS):** the OS user-data directory — `%APPDATA%/<Game>/saves/` on Windows, `~/.local/share/<Game>/saves/` on Linux, `~/Library/Application Support/<Game>/saves/` on macOS, the app-private files directory on Android — never the install directory (which may be read-only) and never the project directory. The exact paths are resolved at implementation against the OS docs and recorded in the code comment; the plan does not assert them from memory. **Safety:** atomic write (temp + rename, Chapter 02), a backup of the previous save kept as `.bak` (one generation), a corrupt save loads the backup and warns, a corrupt backup starts a new game and warns — a player must never lose *both* copies. Quicksave (F5) and quickload (F9) are supported in play mode, with a 1-second debounce. Autosave at each lantern collected and at each level transition (so the worst loss is one lantern). Save slots: 3 manual slots + autosave, shown in the menu with level name, time, date, and lanterns — a slot with no data shows "Empty", never a crash.

## 16.3 Localisation — English and Romanian from the start

All user-visible strings go through `I18n.tr(key)` (Chapter 08). Tables: `assets/i18n/en.json` and `assets/i18n/ro.json`, one JSON object of `key: string`, with placeholders (`"You have {0} of {1} lanterns"`, formatted with the values, so Romanian word order — which differs from English — works: the translator reorders the placeholders, the code does not assume English order). Plurals: Romanian has different plural rules from English (1 lanternă (one); few: n = 0 or n % 100 = 1..19 (so 101–119 are few, per CLDR Romanian rules); other: the rest, including 100 and 200) — the tables therefore carry plural forms as objects (`"lanterns": { "one": "…", "few": "…", "other": "…" }`) and the lookup takes a count; a language whose plural rules are not yet implemented falls back to `other` with a WARN at import, not a crash. The language is a setting (Settings → Language, or the OS locale on first run — Romanian locale → Romanian, otherwise English, with a first-run confirmation). Switching language applies immediately, without a restart (every screen re-reads its strings on the next frame — the immediate-mode UI, Chapter 08, makes this free). Fonts: the SDF atlas must contain Romanian diacritics (Chapter 03/08 test) *and* the full Latin Extended-A range used by the two languages; a string containing a glyph not in the atlas renders as `□` in debug with a WARN naming the glyph, so a missing character is found in testing, not by a player. A translation-coverage report (a Gradle task that lists keys present in English but missing in Romanian, and vice versa) runs in CI and fails the build on release branches / milestone tags only if coverage drops below 100% for the shipped languages — a missing translation is a build failure, not a runtime surprise.

## 16.4 Worked example — the save/load story

The player collects 2 lanterns, presses Escape → Save & Quit to Menu, quits the game, reopens it a week later, clicks Continue: the hall loads, the player stands where they saved, 2 lanterns are already collected (their entities are absent, their hums silent), the timer resumes from the saved value, and the best time (from a previous win) is shown on the win screen when they finish. The test for this story is automated: play the scripted route to 2 lanterns, save, quit the process, restart, load, assert the state matches the pre-save snapshot field by field.

## 16.5 Accessibility — the list, with no faking

| Feature | Implementation | Default |
|---|---|---|
| Subtitles / captions | Every audio cue that carries gameplay information (door creak, shadow drone, collect chime) has a caption line ("[Door creaks]", "[A low drone grows louder]") shown for the clip's duration | On |
| Colour-blind modes | Deuteranopia / Protanopia / Tritanopia as a single post-process colour filter over the whole frame — not a filter *and* a per-icon recolour (the shadow is never identified by colour alone — it also has a distinct shape and a caption) | Off; a preview in settings |
| Text size | UI scale 100% / 125% / 150% (multiplies the logical-pixel scale, Chapter 08) | 100% |
| High contrast | Theme variant with stronger borders and text (Chapter 08 theme file) | Off |
| Reduced motion | Disables head bob (Chapter 15), camera shake, and the lantern-pop animation; transitions become cuts | Off; also honours the OS reduced-motion setting where the OS exposes it (to verify per platform) |
| Hold-to-toggle | Sprint and crouch can be toggles instead of holds (Chapter 06 Accessible profile) | Hold (toggle in Accessible profile) |
| Remapping | Full remapping (Chapter 06) — the single most important accessibility feature, because a player who cannot press a key can move it | — |
| Audio cues visualised | The interaction prompt and the shadow-proximity indicator have visual equivalents (a pulsing edge glow as the shadow nears, not just the drone) | On |

Each feature is tested by a person using it (keyboard-only playthrough, 150% text, deuteranopia mode) — an accessibility feature tested only by its author is not tested.

## 16.6 Tests and acceptance

Unit: save round-trip (save → load → assert every field, excluding the seed — no seed state is saved); corrupt-save fallback (corrupt the file, assert the backup loads; corrupt both, assert a new game starts with a WARN); plural selection for 0/1/2/5/21/100/101 in Romanian (hand-checked against a native speaker's judgement, recorded in the test comment); placeholder reordering (a Romanian string with `{1}` before `{0}` formats correctly). Integration: the Continue story in 16.4, automated end-to-end. Manual: complete the game with subtitles on and sound off; complete it at 150% text size; complete it with the Accessible input profile.

**Acceptance:** saves survive a process restart, corruption never loses both copies, English and Romanian are 100% covered in CI, and the accessibility list above is implemented and manually tested. All Phase 0–11 tests still pass.

## 16.7 What Phase 12 deliberately does NOT do

No cloud saves, no cross-platform save sync, no more than two languages (adding a third is a translation task, not an engine task, once the system exists), no screen-reader support for the 3D viewport (the menus are navigable by keyboard, which is the achievable bar in this phase; a screen reader for a 3D scene is research, stated as such).


# 17 — Profiling, Testing & Performance Budgets / Profilare și testare (Phase 13)

> **Grounding note.** (c) To verify: the exact profiler APIs (LWJGL/OpenGL timer queries, JVM profilers) and the GitHub Actions runner images at implementation time; the reference hardware in 17.3 is a proposal, not a measured machine.

## 17.1 Goal

Make performance visible, make regressions fail the build, and make "it feels slow" a number with a name attached. At the end of Phase 13 the engine has an in-game profiler overlay, per-system budgets that are measured in CI, a test suite that covers unit/integration/smoke/visual layers (Chapter 01) plus the fidelity tests (Chapter 20), and a CI matrix that builds and tests on every target platform. Profiling is not a phase that happens once; it is the discipline that keeps every other phase honest, and this chapter collects the practices that Chapters 01–16 have been assuming.

## 17.2 The profiler — in-game, always available

Press F3 (or the editor's Profiler panel) to show the overlay: a frame-time graph (last 120 frames, 16.6 ms line marked), and a table of the current frame's costs — `Frame total`, `Input`, `Scripting`, `Physics step`, `Animation`, `Particles`, `Render: culling`, `Render: draw`, `Render: post`, `Audio`, `UI`, plus GPU time (from OpenGL timer queries, `GL_TIME_ELAPSED`, around the scene render and the post chain separately) and memory (JVM heap, GPU memory estimate from the asset database's tracked allocations, draw calls, triangles, texture memory). The overlay also shows the current quality preset, resolution, and the worst frame in the last 10 seconds with its cause (the system that took longest that frame). **Sampling:** the profiler's own overhead is budgeted at < 0.1 ms — it samples with a ring buffer, it does not allocate per frame, and it can be compiled out of a release build with a flag (in release, the overlay is off and the data is not collected). A profiler that costs 2 ms is a profiler that hides the problem it is meant to find.

## 17.2a macOS / OpenGL, runner, reference hardware (added after review)

**macOS:** Apple deprecated OpenGL in macOS 10.14 and caps it at 4.1. The CI matrix requiring macOS green must state whether a 3.3-core renderer is supportable/testable on modern macOS runners, and what happens when GitHub's macOS runners drop OpenGL — to verify in Phase 13, recorded in Chapter 24 §24.5. **Performance CI runner:** the 600-frame / 10% tolerance job needs a *named* runner (dedicated / self-hosted) or the gate becomes a trend, not a gate — shared GitHub runners' neighbour load can exceed 10% and the quarantine policy would then quarantine the performance test itself. **Reference hardware:** name the actual machine(s) now, even if it is 'the developer's current laptop, model X', in `docs/reference-hardware.md` (ACTION_PLAN Issue 34). Until that file exists, **every performance budget in this plan is (d) — an unmeasured placeholder, re-baselined on the real reference machine in Phase 13 — and CI does not fail on it.** A minimal profiler (frame-time graph + per-system timings, no CI gating) lands in Phase 2, when the renderer budgets first need measuring; the full Chapter 17 stays at Phase 13.

## 17.3 Budgets — the numbers, in one place

Reference hardware (proposal — to be fixed at the start of Phase 13 and recorded in `docs/reference-hardware.md`): a mid-range laptop with integrated graphics (the LOW/MEDIUM machine) and a desktop with a dedicated GPU from the last five years (the HIGH machine). Budgets are per frame at 1080p/MEDIUM on the dedicated-GPU machine, 720p/LOW on the integrated machine, for the reference scene and for *Lantern Hall*: Each budget is an individual ceiling for its system, not a simultaneous sum.

| System | Budget (dedicated, 1080p) |
|---|---|
| Frame total (60 fps) | ≤ 16.6 ms |
| Render CPU (culling + submission) | ≤ 2 ms |
| Render GPU (scene + post) | ≤ 8 ms |
| Physics (100 dynamics, Chapter 09) | ≤ 1.5 ms per fixed step |
| Particles (1,000, Chapter 10) | ≤ 1 ms |
| Animation (20 characters, Chapter 11) | ≤ 1 ms |
| Scripting (all scripts, Chapter 12) | ≤ 5 ms total; 1 ms per script (Chapter 12 cap) |
| Audio update | ≤ 0.5 ms |
| UI | ≤ 0.5 ms |
| Draw calls (reference scene) | ≤ 200 |
| Triangles (reference scene) | ≤ 500,000 |
| Texture memory | ≤ 512 MB |
| Load time (Lantern Hall, cold) | ≤ 5 s to the menu; ≤ 3 s level load |

A budget overrun is a **bug with a name**: the CI performance test (17.4) fails, the overrun is filed as an issue naming the system and the measurement, and the phase that introduced it is not "done" until the budget holds or the budget is formally revised with a reason (a revised budget is a decision, recorded in an ADR, not a quiet edit).

## 17.4 CI — per platform, per layer

GitHub Actions (verified: the project already uses it with `xvfb-run`) runs on every push and pull request: **build** (compile + unit tests, < 5 min), **integration + smoke** (headless GL via `xvfb-run`, < 10 min), **visual** (golden images at 16:9/4:3/1:1 plus the reference-scene fidelity numbers, Chapter 20 — the visual job is allowed to be the slowest, but it must be green before merge), **performance** (the reference scene rendered headlessly for 600 frames, frame times recorded, compared against the budgets in 17.3 with a 10% tolerance for runner variance — recorded as a trend, not a CI failure, until `docs/reference-hardware.md` exists and budgets are re-baselined per §17.2a; after that, a regression beyond tolerance fails the build), and **packaging smoke** (Chapter 18: the Windows package builds, the Android APK builds — the iOS path is documented, not CI-built, until the iOS decision in Chapter 18 is taken). Matrix: Ubuntu (primary), Windows, macOS — the same commit must pass on all three (or the macOS/OpenGL note (Issue 34 task) records the documented exception), because a Linux-only engine is not a Windows/Android engine. Flaky tests: a test that fails intermittently is quarantined (moved to a `quarantine` tag, with a tracked issue) within one week — a flaky test that stays in the suite teaches the team to ignore failures, and ignored failures are how regressions ship.

## 17.5 Testing beyond the layers — the checklists

**Determinism tests** (Chapter 09): the same scripted scene twice → identical hashes. **Fidelity tests** (Chapter 20): the reference scene vs the UE5 reference, PSNR/SSIM/ΔE*. **Save/load tests** (Chapter 16): the Continue story. **Input tests** (Chapter 06): scripted playthroughs with fake input. **Accessibility tests** (Chapter 16): keyboard-only and 150% text playthroughs, run manually per release. **Release checklist** (a document, `docs/release-checklist.md`, executed by a human before every milestone tag): the game completes start-to-finish on Windows (Android only after the deferred port — see Chapter 18), the settings persist, the editor's house test (Chapter 14 §14.9) passes (only when the stretch modeller is done, otherwise skipped and recorded as skipped), the golden images are reviewed (not just compared — a human looks at them, because a test can pass on a wrong-but-stable image), and the known-issues list is updated. A release without the checklist is not a release.

## 17.6 Optimisation — in order, with data

When a budget is missed, the order is fixed: (1) measure with the profiler and name the system; (2) fix the algorithm (culling, sorting, batching) before micro-optimising; (3) batch draw calls (instancing for repeated meshes — vegetation, Chapter 23 — and for particles, Chapter 10); (4) reduce overdraw (occlusion culling for interior levels, in that order: frustum → occlusion → LOD); (5) only then, lower the quality preset's defaults. **What is not done without profiler data:** a deferred renderer, a compute-shader particle backend, multithreaded physics, or dynamic resolution — each is a named research item, gated on a measurement that proves it is needed, with its cost estimated before it starts. Premature optimisation is the tax this plan refuses to pay; the profiler is what makes the refusal possible.

## 17.7 Acceptance

The profiler overlay exists and its numbers match an external measurement within 10% (cross-checked once with a JVM profiler — to verify — and with the GPU timer queries); the CI matrix is green on all three OSes (or the macOS/OpenGL note (Issue 34 task) records the documented exception); the performance test fails on a deliberately introduced 5 ms sleep in the render system once budgets are baselined (until then it records the regression as a trend — see §17.2a); and the release checklist has been executed once end-to-end for a milestone tag.


# 18 — Publishing / Publicare (Phase 14)

> **Grounding note.** (c) To verify — mandatory before promising a date: the Android Gradle plugin version compatible with Gradle 9.9.3, the current Google Play AAB requirements, Apple's App Store requirements for a Java-derived app, and whether a given GraalVM/native-image path supports LWJGL/GLFW/OpenAL on iOS. This chapter's honesty about iOS and Android is the point; do not soften it in a summary.

## 18.1 Goal

Ship *Lantern Hall* as a Windows desktop game first; an Android game on Google Play follows after Windows ships; iOS is a decision point, not a deliverable. At the end of Phase 14 a player can download the Windows build and run it with no Java installed, install the Android build from Google Play on a phone, and read a costed, honest document about what iOS would take. A publishing phase that hand-waves the hard platform is not a publishing phase.

## 18.2 Windows desktop — the straightforward platform

Gradle produces a self-contained package: the game JAR + a bundled Java runtime (jlink, Java 21 — the runtime is trimmed to the modules the game uses, so the download is tens of MB, not hundreds) + the LWJGL native libraries for Windows (`.dll`, resolved by LWJGL's own native loading) + `assets/` (Chapter 13: only the assets referenced by the shipped scenes, compressed per platform — Chapter 13 §13.6). The launcher is a native `.exe` (a small wrapper, or `jpackage` — to verify the exact `jpackage` flags for Java 21 at implementation time) that starts the bundled runtime, so the player needs no Java. Phase 14 produces a plain ZIP for itch.io-style distribution (the simplest to test); the MSI installer (via `jpackage`, placing the game in `Program Files`, Start Menu shortcut, uninstaller) is deferred to the first public release (§18.2a). Saves go to `%APPDATA%` (Chapter 16). Versioning: the version is a single source of truth in `gradle.properties` (`version=0.1.0`), stamped into the exe, the window title in debug, and the save files. The Windows build is the first to be automated in CI (Chapter 17), and it is the build the milestones are demoed on.

## 18.2a Windows packaging scope

ZIP is the Phase 14 deliverable; the MSI (Start Menu shortcut, uninstaller) is deferred to the first public release. **iOS:** ahead-of-time compilation (vendor to be chosen by spike — GraalVM Native Image and Gluon Substrate are the candidates). 'No JVM that Apple allows to ship inside an App Store app in the normal way' is retained as a summary.

## 18.3 Android — the real work, honestly

**The honest statement first: LWJGL/GLFW desktop does not run on Android as-is.** GLFW is a desktop windowing library; Android has Activities, a SurfaceView, an OpenGL ES context, touch input, and a lifecycle (pause/resume/destroy) that a desktop game never sees. Shipping on Android is therefore a **porting project inside the publishing phase**, not a Gradle flag. The work, in order: (1) **Android module:** a separate Gradle module using the Android Gradle plugin (version to verify against Gradle 9.9.3 — the plugin and Gradle versions must be compatible, and that compatibility is checked before any code is written, not discovered mid-phase), producing an APK for testing and an AAB (Android App Bundle — the format Google Play requires for new apps, to verify against the current Play policy at submission time) for release. (2) **Activity + GL surface:** an Android `Activity` hosting a `GLSurfaceView` (or a `SurfaceView` with a manually managed EGL context), creating an **OpenGL ES** context — not desktop OpenGL. The renderer must therefore have a **GLES backend**: the same scene, the same materials, but shaders written for `#version 300 es` (the ES equivalent of the desktop `#version 330 core`), with the differences (precision qualifiers, no geometry shaders, texture formats) isolated in a backend interface (`RenderBackend`: `DesktopGL` vs `GLES`) so the game code never sees them. This is the largest single piece of Android work, and it is why Chapter 03's renderer is written against a small backend interface from the start rather than calling GL directly everywhere. (3) **Touch input:** the Chapter 06 action map gains touch bindings (virtual joystick for move, drag for look, tap for interact, on-screen buttons for jump/pause) — a touch UI layer in the UI system (Chapter 08), with the layout tested on a real phone, not an emulator. (4) **Lifecycle:** Android can kill the Activity at any time; the game must save on `onPause` (autosave, Chapter 16) and restore the GL context and all GPU resources on resume (textures, buffers, shaders re-uploaded — the resource tracker from Chapter 01 is what makes this enumerable). (5) **Packaging:** assets compressed for Android (ASTC/ETC2, Chapter 13 §13.6 / Chapter 14 §14.8), the AAB split by ABI where it helps, the Play listing (screenshots, description, content rating, privacy policy — the non-code work, listed here so it is not discovered the week of submission), and closed testing (an internal track, then a closed track with real testers) before production. **Estimate:** the Android port is a multi-month phase for one developer, dominated by the GLES backend and the lifecycle work. That estimate is in the milestone table (Chapter 19) and is not compressed by optimism.

## 18.4 iOS — the honest answer (do not hand-wave this)

**The honest statement: Java/LWJGL does not natively target iOS.** There is no LWJGL for iOS, no GLFW for iOS, no JVM that Apple allows to ship inside an App Store app in the normal way, and no OpenGL on iOS at all (Apple deprecated OpenGL in favour of Metal in 2018; iOS devices run Metal, or OpenGL ES only via a compatibility layer that Apple does not support for new apps — to verify against Apple's current documentation at the time of the decision). The options, with costs, are:

| Option | What it takes | Verdict |
|---|---|---|
| **Ahead-of-time compilation (GraalVM Native Image / Gluon Substrate — vendor to be chosen by spike)** | Compile the Java game to a native iOS binary, with a Metal rendering backend written for the engine (a second backend, like the GLES backend, but for Metal — a large, separate renderer), plus iOS touch/lifecycle code | The only path that keeps the Java codebase; cost is very high (a Metal backend is a multi-month project, and GraalVM's support for LWJGL's native libraries and for reflection-heavy code must be verified — to verify — before committing). Long-term research, not Phase 14. |
| **A separate native/renderer path (rewrite the renderer for iOS in Swift/Metal, keep the game logic in a shared core)** | The game logic stays Java (or is ported), the iOS app is a native shell with a Metal renderer that reads the same scenes/assets | Also very high cost; it is effectively a second engine for one platform. Only justified if the game earns revenue on Android/Windows first. |
| **Do not ship on iOS in this plan** | Ship Windows + Android, document the iOS path and its cost, revisit after the game ships | **The plan's decision for Phase 14.** iOS is a documented, costed future phase, not a Phase 14 deliverable. |

The plan states this plainly because the user asked for Google Play, the App Store, *and* Windows, and the worst outcome would be discovering in Phase 14 that the App Store was never achievable on this stack. The milestone table (Chapter 19) therefore shows iOS as "M15 — decision point, gated on Android/Windows revenue and on a verified GraalVM/Metal spike", with the spike defined as: a minimal triangle rendering through the chosen iOS path on a real device, before any game code is ported. A spike that cannot render a triangle cannot render a game, and the spike is the cheapest way to learn that.

## 18.5 The build/publish pipeline — one command per platform

`./gradlew packageWindows` (ZIP only in Phase 14; MSI at the first public release), `./gradlew packageAndroid` (APK + AAB, after the deferred port), and later `./gradlew packageIos` (gated, 18.4). Each task: (1) runs the full test suite (a package built from failing tests is not shipped); (2) collects the referenced assets (Chapter 13 dependency graph), compresses textures per platform (Chapter 14), and writes the bundle; (3) stamps the version; (4) produces the artefact in `build/distributions/<platform>/` with a checksum file; (5) logs the shipped asset list with sizes, so a 2 GB accidental inclusion (e.g. an uncompressed video) is seen in the log. Release hygiene: a changelog (`CHANGELOG.md`, one line per user-visible change), a version bump, a Git tag (`v0.1.0`), and a GitHub Release with the artefacts attached. The first release is a closed test, not a public launch — the plan's first public release is Milestone M6 (Chapter 19), and it is a Windows closed test only (Android only after the deferred port), not a store launch.

## 18.6 Acceptance

Windows: a clean machine with no Java installs the ZIP, runs the game, and saves (MSI install/uninstall is a first-public-release check, not Phase 14). Android: deferred — the AAB checks below apply only after the deferred Android port (Chapter 18.3), not as Phase 14 acceptance: the AAB passes Play's pre-launch checks, installs on two real devices (one mid-range, one low-end — to verify the models at the time), and the game completes with touch controls. iOS: the decision document exists, with the spike defined and costed, and no claim of iOS parity is made anywhere in the store listing, README, or plan. All Phase 0–13 tests still pass.


# 19 — Milestones / Etape (roadmap)

> **Grounding note.** (c) To verify: every effort estimate is a spare-time estimate and must be re-estimated at the start of each milestone; no date is a promise.

## 19.1 How to read the table

Order is load-bearing: each milestone needs the previous one green. Sizes are in spare-time effort (a "weekend" = ~8 focused hours, spread as life allows). "What good looks like" is the demo a stranger can run at that milestone. The first shippable step is deliberately tiny — a fixed README and a green triangle — because a multi-year project that starts with a month of invisible work is a project that gets abandoned.

| # | Milestone | Phases | Size | What good looks like (the demo) |
|---|---|---|---|---|
| M0 | Foundations green | Phase 0 | 1 week | Clean checkout → README → triangle + tests green; no new features |
| M1 | A world, not a triangle | Phase 1 | 2–3 weeks | Three triangles from a scene file; a 100-entity scene loads |
| M2 | A lit, textured scene | Phase 2A–2B | 6–8 weeks | The PBR reference scene: spheres, steel cube, shadows, fog, sky |
| M3 | Post, sprites, text | Phase 2C | 2–3 weeks | Reference scene with bloom + tone mapping; "Școala înțeleaptă" renders crisply |
| M4 | The editor | Phase 3 | 6–8 weeks | A beginner builds a lit room in the editor in < 10 min and plays it |
| M5 | Sound + input + video | Phases 4–6 | 6–8 weeks | *Lantern Hall* v0.1: walk, listen, remap, change resolution — playable |
| M6 | Menus, HUD, first public test | Phase 7 | 3–4 weeks | Main menu → game → pause → settings → win screen; first closed test (Windows) |
| M7 | Physics + particles | Phases 8A–8B | 6–8 weeks | Boxes fall and sleep; lantern flame, dust, collect burst; the shadow patrols physically |
| M8 | Animation + scripting + rigging + NPC/AI | Phases 9–10a | 10–11 weeks | The shadow walks (rigged, Chapter 11a) and patrols (Chapter 12a); the door opens by script; a designer changes a rule without rebuilding |
| M9 | Assets + modeller 14A (stretch) | Phase 11 + 14A | L (9 wk indicative — Phase 11 only; 14A stretch, additional and uncounted) | Asset pipeline green; a beginner models a house in the modeller in < 15 min (14A stretch only; 14B/14C after Windows ships) |
| M10a | Cameras (first-person + isometric) | Chapter 15 | L (10 wk indicative) | *Lantern Hall* in first-person AND isometric |
| M10b | Weather & daylight | Chapter 21 | L, stretch — not counted in the core total; to be estimated when the outdoor game is planned | A sunrise (date-dependent); rain on the roof — after Windows ships |
| M10c | Terrain + vegetation | Chapters 22–23 | XL, stretch — not counted in the core total; to be estimated when the outdoor game is planned | A real-map hillside with conifers — after Windows ships |
| M11 | Save, languages, accessibility | Phase 12 | 3–4 weeks | Continue after a week; Romanian UI; keyboard-only playthrough |
| M12 | Fidelity: gated review (first measurement) | Chapter 20 (gated review) | Review + rework block (8 wk) | First measurement recorded, gap named per criterion; no 'beat' thresholds until that measurement exists |
| M13 | Performance + CI per platform | Phase 13 | 4–6 weeks | Profiler overlay; CI green on 3 OSes (or the macOS/OpenGL note (Issue 34 task) records the documented exception); budgets hold |
| M14 | Ship Windows (Android deferred) | Phase 14 | L (10 wk indicative) | Windows ZIP (+ MSI at first public release) on a clean machine; Android is a separate, re-estimated port after Windows ships |
| M15 | iOS decision point | Chapter 18.4 | Spike: 2–4 weeks | A triangle on a real iOS device via the chosen path — or a documented no-go with reasons |

**Re-scoped reading.** The milestone midpoints sum to **~96.5 weekends / ~770 focused hours, core milestones + the M15 decision spike (spike *time* is counted, spike *points* are not — M15 is Issue 42, excluded from the 335 core points); stretch M10b/M10c excluded** (M0 1 + M1 2.5 + M2 7 + M3 2.5 + M4 7 + M5 7 + M6 3.5 + M7 7 + M8 10.5 + M9 9 + M10 10 + M11 3.5 + M12 8 + M13 5 + M14 10 + M15 3; the M10 figure in the sum is M10a only — M10b/M10c are stretch and are not counted in it). That arithmetic already assumes no week is lost to life, no estimate is missed, and no phase is reworked after its first fidelity/profile measurement fails. On a realistic spare-time cadence with learning, debugging, art and interruptions, that is **4–7 years, not 2–4 years**. Sizes in the table are therefore read as **size classes (S/M/L/XL) + relative order**, with the week figures retained only as the *original indicative estimates* to be re-estimated at the start of every milestone in writing (`docs/estimates.md`, one entry per milestone, owned by ACTION_PLAN Issue 34 (review ref 25a+25b) / the milestone's first issue). **Shippable core (335 points across 31 non-spike issues, ACTION_PLAN):** every milestone M0–M14 except the stretch parts (14A in M9; M10b/M10c; the M14 Android part). **Stretch / after Windows ships:** the full modeller (Chapter 14 — 14A only as a stretch goal in M9), voice-dictation generation (Chapter 14 §14.11), weather/daylight (Chapter 21), terrain (Chapter 22), vegetation (Chapter 23), and the Android port (M14 Android part). **M10 is split:** cameras (M10a), weather (M10b, stretch), terrain + vegetation (M10c, stretch) — four chapters in one milestone was not a milestone. **M12 is a gated review with an 8-weekend rework allowance:** 'first measurement recorded, gap named per criterion', with no 'beat' target (Chapter 20). The 8 weekends in the total are that rework allowance, not a 'no work block'. **Cadence assumed behind '4–7 years':** roughly one focused weekend every 2–4 weeks — 96.5 weekends × 2–4 weeks = 193–386 weeks ≈ 3.7–7.4 years, rounded to 4–7 years allowing for gaps. At one focused weekend per week the same 96.5 weekends would be ~1.9 years; the plan does not assume that pace. **Points:** the shippable core is 335 points (see `ACTION_PLAN.md` header for the recomputed totals: 494 non-spike points, 159 stretch, 335 core, 20 spike points, 514 grand total); no points system is defined inside this chapter beyond that cross-reference. Total: 4–7 years at spare-time pace, with a playable game from M5 and a shippable game from M6. The plan is designed so that stopping at any milestone leaves a working engine and a playable game, not a half-built one.

## 19.2 Lantern Hall at each milestone — the growing game

- **M1:** three triangles. (The joke is the point: the game is three triangles, and it is honest about it.)
- **M2–M3:** a lit room with a floor, a steel lantern, and fog. No player yet; the camera orbits.
- **M4:** the room built in the editor; a player start marker.
- **M5:** the player walks, the lanterns hum, the door creaks, the settings work. This is the first version a friend can play and understand.
- **M6:** menus, HUD, timer, win/lose. The first version a stranger can play without the author present.
- **M7–M8:** the shadow patrols and walks, boxes can be pushed, the door opens by script, the flame flickers. The game feels alive.
- **M9:** the asset pipeline is green; the hall is built from assets, not a box room — a modelled house is the 14A stretch goal, not the M9 demo.
- **M10:** the hall is playable in first-person AND isometric (M10a); the garden, sunrise, rain and hillside are stretch (M10b/M10c), after Windows ships.
- **M11–M13:** the game saves, speaks Romanian, and runs at 60 fps on the reference hardware.
- **M14:** a player installs the Windows ZIP on a clean machine and finishes the game. No phone/store step — Android only after the deferred port.
- **M15:** the iOS question is answered with evidence, not hope.

## 19.3 Rules for the roadmap

1. Never start a milestone whose predecessor is not green. 2. Never compress the roadmap by cutting tests, the editor, or the example game at a milestone — those are the parts that make the next milestone possible. 3. Re-estimate at the start of every milestone, in writing, with the previous milestone's actual time as the calibration. 4. If a milestone takes twice its estimate, split it — do not work twice as long in silence. 5. Celebrate M5 and M6 publicly (a post, a video, a friend playing it): a multi-year project needs visible wins, and the first playable game is the biggest one.


# 20 — UE5 Fidelity: Match, Then Beat / Fidelitate UE5 — mai întâi egal, apoi mai bun

> **Grounding note.** (a) Verified: the user's words, in Romanian — "Nu ai greșit. Vrem să fie mai bun." ("You were not wrong. We want it to be better.") — so the long-term target is to **exceed** Unreal Engine 5, not merely match it. The verified baseline is Java 21 / LWJGL 3.4.1 / OpenGL 3.2-era triangle (`#version 150 core`) / one triangle. (c) To verify: every UE5 capability named here (Nanite, Lumen, Blueprint, the material model) is described from public UE5 documentation as understood in 2026 — the exact UE5 version, settings, and reference renders used for comparison must be fixed and recorded when the fidelity test is first run, and no UE5 version number is asserted here without that check. This chapter is a design proposal, not a report of an existing comparison.

## 20.1 The target, stated consistently

**Unreal-like in ambition and editor experience; parity is measured only on the fixed reference scene, and only as a diagnostic.** That is the plan's one position, reconciling Chapter 00 §0.3.3 ('Unreal-like is the ambition, not a claim of parity', 'will not chase photorealism') with this chapter's earlier 'minimum: match UE5 in performance, visualisation, and all its strengths'. The long-term *aspiration* — the user's words, 'We want it to be better' — is to exceed UE5 where a small engine can win (iteration speed, lightness, readability, editor start-up), and it is labelled **aspirational, not a claim of parity**. No 'match, then beat UE5' headline is a pass/fail gate. The fidelity *method* (reference scene, fixed camera, per-sphere / colour-checker comparison) is kept; the *thresholds* are not fixed until the first measurement exists (see §20.3).


## 20.2 What "UE5-like" means here — the experience, concretely

**Editor look and feel.** The editor (Chapter 04) has the UE5 layout: a central viewport, an outliner, a details panel, a content browser, a toolbar with Play/Stop/Pause, and a menu bar — the same five regions, in the same places, so a UE5 user can sit down and work. The viewport has the same shading modes (Lit / Unlit / Wireframe), the same grid, and the same gizmos (W/E/R, Chapter 04). The details panel edits components the way UE5's Details panel edits properties. **Play-in-editor:** press Play and the game runs in the viewport, with the editor UI around it, and Stop restores the scene exactly (Chapter 04). **Material editor:** none in this plan — materials are JSON + the Details panel until an issue owns a material editor (research backlog, Appendix §24.4). **Blueprint-style visual scripting:** a node graph that compiles to Lua (Chapter 12 §12.7) — a later phase; until it exists, scripting is Lua text (Chapter 12). **Real-time lighting / global illumination ambition:** real-time direct lighting + shadows from Phase 2, light probes for bounce (Chapter 03), and full real-time GI as long-term research (20.5). **Nanite-style virtualised geometry ambition and Lumen-style lighting ambition:** see 20.5 — named as ambitions, with honest feasibility ratings, not as Phase 2 features.

## 20.3 The measurable fidelity bar — "same accuracy as UE5" as a testable claim

The bar is measured on the **reference scene** (Chapter 03 §3.5: the PBR sphere row, brushed steel, red plastic, emissive lantern, directional + point light, fixed camera `(0, 1.2, 4)` → `(0, 0.8, 0)`, FOV 50°, 1920×1080) rendered **twice with identical inputs**: once in this engine, once in UE5 (a UE5 project built for this purpose, with the same material values, the same light colours/intensities/positions, the same exposure and an ACES-approximating tone-mapping curve in both (not bit-identical — see Chapter 24 §24.5) — and the same camera). The comparison is automated by a tool (`tools/fidelity-compare/`, a script in the repo) that produces a report. **Acceptance criteria for "match" (provisional targets until the first measurement exists — F1/F3/F5 are diagnostics only; F2/F4/F6 are provisional targets, not pass thresholds):**

| # | Criterion | Target (match) | Method |
|---|---|---|---|
| F1 | PBR material response | ΔE* (CIEDE2000) reported per sphere as a diagnostic (no pass threshold; ΔE* 5 is clearly visible, not a 'match'); ordering (rougher = dimmer/more diffuse) identical | Per-sphere mean colour vs UE5 render; mean over which pixels, specular highlights excluded, CIEDE2000 implementation named in the tool |
| F2 | Lighting / shadow accuracy | Shadow edge position within 2 px at 1080p (provisional target — not a pass threshold until the first measurement); no visible acne or peter-panning (human sign-off + diff image) | Edge detection on the calibration plane |
| F3 | Colour accuracy | Colour-checker plane (24 patches, known sRGB): mean/max ΔE* reported as diagnostics (no pass threshold until the first measurement) | Patch means vs known values |
| F4 | Anti-aliasing | Slanted-edge test: FXAA and MSAA 4× each reduce edge-step variance ≥ 50% vs no AA (provisional target — not a pass threshold until the first measurement); no visible blur on the text string | Edge variance measurement |
| F5 | Frame comparison | PSNR and SSIM reported as diagnostics only — no pass threshold until the first measurement exists (see Chapter 20 §20.3) vs the UE5 reference render, calibration shot | Full-frame comparison |
| F6 | Performance (match) | Reference scene at 1080p/High: ≥ 60 fps on the reference hardware (Chapter 17), ≤ 200 draw calls (provisional targets — not pass thresholds until the first measurement) | Profiler (Chapter 17) |
| F7 | Visualisation (human) | Replaced by a qualitative, labelled review: a named panel of ≥ 10 reviewers who did not write the renderer, side-by-side renders, recorded judgements — reported as qualitative feedback, not a pass/fail bar. If a powered protocol is ever wanted, it is designed and powered *before* it is run, with the protocol recorded. | Qualitative review, recorded |

**How the test is run:** the UE5 reference renders are stored in `tests/fidelity/reference-ue5/` (with the UE5 version — named, not assumed — project settings, and material values recorded in `tests/fidelity/README.md`; the reference is versioned, because a UE5 upgrade changes the reference). **No UE5 reference exists yet:** no UE5 version, no project file, no machine, no licence and no statement of who builds/runs UE5 are given in this plan — the first fidelity issue (ACTION_PLAN Issue 40, review ref 20a) must cost and record all of them, or the test cannot be run by anyone reading the plan. The comparison runs in CI as the visual/fidelity job (Chapter 17). **The first measurement will almost certainly fail** — the plan says so here, so that the first failure is expected, not a crisis: the gap is then worked down feature by feature (IBL, tone mapping, shadow bias, exposure), with each fix recorded against the criterion it improves. A fidelity test that is tuned until it passes (by changing the tolerance, the exposure, or the reference) is a falsified test; the tolerances above are provisional until the first measurement exists and they are baselined on the reference hardware — changing a baselined tolerance requires an ADR.

## 20.4 'Beat UE5' — provisional, aspirational, not a gate

There are no 'beat' targets set as pass/fail gates in this plan: beat targets are set only after the first measurement exists, on the named reference hardware. Workflow/lightness wins (room < 10 min, house < 15 min, hot reload, editor start, install size, RAM, 60 fps on integrated graphics at 720p/LOW) are retained as provisional targets in ACTION_PLAN Issue 41, to be calibrated after the first measurement on the named reference hardware. The 'read the renderer in an afternoon' test is a contributor-onboarding check, not a competitive claim.


## 20.5 Honest feasibility — what is realistic, research, and not achievable

| UE5 feature | Status in this plan | Honest note |
|---|---|---|
| PBR materials, direct lighting, shadows, fog, tone mapping, bloom | **Realistic — Phases 2–3** | The core of the fidelity bar (20.3); achievable in Java/LWJGL with a forward renderer |
| Nanite (virtualised micropolygon geometry, billions of triangles) | **Long-term research** | Nanite is a GPU-driven, cluster-based, software-rasterising pipeline with a dedicated research team. A Java/LWJGL reimplementation is a multi-year research project, not a phase. The honest equivalent in this plan is: mesh LOD + instancing + occlusion culling (Chapter 17), which handles the *games this engine will actually ship* (hundreds of thousands of triangles, not billions). Do not claim Nanite parity. |
| Lumen (real-time global illumination + reflections) | **Long-term research** | Lumen is a real-time GI system with surface caches, radiance probes, and software ray tracing. The honest equivalent is light probes + IBL (Chapter 03) and, later, a screen-space GI approximation (SSGI) as a research item. Real-time bounce light from arbitrary geometry is not a Phase 2 feature. |
| Blueprint visual scripting | **Realistic — after Lua (Chapter 12 §12.7)** | A node graph compiling to Lua is achievable because the API is small; the hard part is the graph editor and debugger, not the language |
| Material editor (node-based) | **Realistic — after Chapter 03** | A node graph over the PBR model; the preview sphere is the same renderer |
| Large-world streaming / World Partition | **Not achievable in this plan's scope** | A streaming system for kilometre-scale worlds is a separate engine subsystem; the engine targets small-to-medium levels, and the plan says so |
| Ray tracing / path tracing | **Not achievable on the OpenGL 3.3 target** | Requires a newer API (Vulkan/DXR) and hardware; listed as a research item only if the renderer ever moves to Vulkan |
| Console targets | **Not a goal** (Chapter 00 non-goals) | Consoles need licensed SDKs and a C++ native path; not in this plan |

## 20.6 The first playable demo — what "UE5-like" must look and feel like

The demo that counts as "UE5-like" is *Lantern Hall* at M6–M8: the player starts in a menu whose background is the hall itself, slowly orbiting, lit by a warm directional light through a window and cool point lights, with fog, dust motes in the light shaft, and a lantern flame flickering. Pressing Start cross-fades the music and drops the player into first-person (or isometric — Chapter 15) in the hall: shadows are soft and correctly placed, the steel lantern reflects the lights, the floor shows the roughness variation, the shadow patrols with a walk cycle, the door creaks open, and the win screen shows the time. A reviewer who has played a UE5 demo must be able to say: "the lighting, the materials, and the editor feel like a small UE5 game" — and the fidelity numbers in 20.3 must back up the lighting and materials part, while the timed tests in 20.4 back up the workflow part. If the demo looks right but the numbers fail, the demo is a mood piece, not a fidelity claim; if the numbers pass but the demo feels empty, the numbers are a lab result, not a game. Both are required, and the milestone review checks both.


# 21 — Weather & Daylight Engine / Vreme și lumină naturală — dedicated chapter

> **Grounding note.** (a) Verified: the starting point has a fixed clear colour and one directional light with no time concept (Chapter 00); the user requires a realistic day/night system with sun position from real time, date, and latitude/longitude. (c) To verify: the exact solar-position algorithm (its published name, coefficients, and accuracy) against its source at implementation time; the latitude/longitude defaults; and the OpenGL sky/cloud techniques against the 3.3 capability set. No algorithm is claimed as implemented — it is specified to be implemented and tested as below.

## 21.1 Goal

Make the sky true: the sun is where the real sun would be for the given time, date, and place on Earth, the light has the right colour, the night has stars and a moon, and the weather (clouds, rain, snow, fog, wind) changes the scene, the light, and the sound together. At the end of this chapter's work, setting the time to 06:00 on a summer morning shows a sunrise, setting it to 23:00 shows a night sky, and a player can tell the time of day from the picture alone — without a clock on the HUD.

## 21.2 Daylight — sun position from real time, date, and latitude/longitude

**The computation (specified, to verify against its published source at implementation):** the solar azimuth and elevation are computed from the date, the time of day, and the observer's latitude/longitude using the Solar Position Algorithm (NREL SPA, Reda & Andreas 2004), accurate to ±0.0003° (the implementation must cite the exact algorithm, its source, and its stated accuracy in the code comment and in `docs/decisions/`, and must be unit-tested against the algorithm's own published worked examples, not against the engine's own output). Inputs: `latitudeDegrees` (default 55.86 — Glasgow, where the user is based, to verify as the default and to make it a setting, not a hard-code), `longitudeDegrees` (default −4.25 — Glasgow), `date` (year/month/day), `timeOfDayHours` (0–24, local solar time with a timezone offset setting), and a `timeScale` (1 = real time, 60 = one game hour per real minute, 0 = frozen — the editor freezes time by default so a level does not change while it is being built). Outputs: solar elevation (negative = below the horizon = night), solar azimuth (0° = north, 90° = east, 180° = south, 270° = west — the convention is documented in one place and used everywhere), the sun direction vector (for the directional light), and a day/night flag. **The directional light *is* the sun:** the scene's sun light (Chapter 03) takes its direction, colour, and intensity from this computation every frame (or every second, with interpolation — the sun moves slowly, and updating once per second with a smooth lerp is cheaper and visibly identical). There is no separate "sun light" the artist places by hand and no "time of day" that is a different light: one sun, computed, driving the light, the sky, the shadows, and the exposure.

## 21.3 Light colour temperature, intensity, and exposure by time of day

The sun's colour and intensity follow its elevation, as a keyframed curve (the same curve type as Chapter 11, so the editor's curve widget edits it):

| Time / elevation | Sun colour (linear, indicative) | Intensity | Sky |
|---|---|---|---|
| Night (elev < −6°) | — (no sun) | 0 | Night sky, stars, moon (21.4) |
| Astronomical twilight (−6° to 0°) | Deep blue, low | 0–0.1 | Dark blue gradient, horizon glow |
| Sunrise/sunset (0° to 10°) | Warm orange-red (~2000–3000 K) | 0.3–1.0, rising | Orange horizon, long shadows |
| Morning/evening (10° to 30°) | Warm white (~4000 K) | 1.0–2.0 | Blue sky, soft shadows |
| Late morning / afternoon (30° to 50°) | White (~5000–6000 K) | 2.0–3.0 | Blue sky, short shadows |
| Noon (elev > 50°, summer) | White (~5500–6500 K) | 3.0 | Bright blue, short shadows |

Colour temperature is converted to RGB with a standard black-body approximation (to verify the formula at implementation; the conversion is a named unit test with hand-checked values at 2000 K, 4000 K, 6500 K). **Exposure:** the tone-mapping exposure (Chapter 03) is driven by the sun elevation (night 0.4, noon 1.0, with a smooth curve) plus the weather (overcast multiplies by 0.7) — the exposure is therefore a *consequence* of the time and weather, not a separate slider the player must manage, though the brightness setting (Chapter 07) still offsets it. **Shadows:** the sun's shadow camera (Chapter 03) follows the sun direction; at low elevation the shadows are long (the shadow camera's ortho bounds widen, documented, so a sunrise does not clip the shadows) and the shadow colour is cooler (the ambient/hemisphere light shifts blue at dawn/dusk — a hemisphere light, sky colour above, ground colour below, is the ambient model for this chapter, replacing the flat ambient term from Chapter 03).

## 21.4 Sky rendering — sun, moon, stars, clouds

**Sky:** a procedural sky dome (a fullscreen pass or a large inverted sphere, with a gradient computed from the sun elevation — zenith, horizon, and sun-disc colours from the same keyframed curves as 21.3 — plus a sun disc with a glow, so the sun is visible in the sky *and* is the light). **Moon:** a moon disc (position computed from a simplified lunar model — to verify the model's accuracy; the plan requires the moon to be *plausibly* placed, not survey-accurate, and says so) with a phase (computed from the date — new/full/quarter, shown as the lit fraction of the disc) and a faint moonlight (a second directional light, blue, intensity 0.05–0.15, only at night, casting shadows only on HIGH/ULTRA — moon shadows are a quality-gated feature, because a second shadow-casting light doubles the shadow cost). **Stars:** a procedural star field (a fixed set of ~2,000 star positions on the sky dome, generated from a seed so it is stable, with magnitudes and a subtle twinkle — the twinkle is a shader-time effect, not a per-star update) visible when the sun is below −6°, fading in as the sky darkens (the fade is driven by the sun elevation, not by a timer). **Clouds:** two layers — a cheap layer (a scrolling noise texture on the sky dome, for distant cloud cover, with a `cloudCover` 0–1 parameter) and, on HIGH/ULTRA, a volumetric-ish layer (billboarded cloud puffs, or a raymarched slab — to verify against the 3.3 capability set; the plan requires the cheap layer first and gates the expensive one on the profiler, Chapter 17, so clouds never cost the frame budget). Clouds affect the light: `cloudCover` scales the sun intensity (overcast = sun × 0.3, with the light becoming diffuse — the shadow softens, implemented as a larger shadow-map blur radius, not as a second light).

## 21.5 Weather — rain, snow, fog, wind (one system, not four)

A **weather state** is data in the scene (or driven by a script): `{ "preset": "Clear|Overcast|Rain|Snow|Fog|Storm", "cloudCover": 0.6, "precipitation": 0.5, "fogDensity": 0.02, "wind": { "speed": 5, "direction": 90 } }`, with transitions (a preset change blends over a configurable time, default 30 s in-game (d), instant in the editor — a weather change that snaps is a bug, and the blend is the fix). **Rain:** a particle system (Chapter 10 — rain streaks as instanced quads, falling with the wind vector, with splash particles on the ground plane, Chapter 10 §10.8) + a rain sound loop (Chapter 05, volume tied to `precipitation`) + wet surfaces (a material parameter: rain increases the smoothness/decreases the roughness of ground materials by a factor, so wet stone looks wet — the roughness modulation is a per-material `wetness` uniform — Chapter 03's `Material` carries the `wetness` field (§3.2.3), driven by the weather, not a separate material). **Snow:** the same particle system with slower, drifting flakes (higher drag, turbulence, no splashes, accumulation is *not* in this phase — snow that piles up is a later phase, and the plan says so). **Fog:** the Chapter 03 exponential fog, with density driven by the preset (Clear 0.005, Fog 0.08) and colour driven by the time of day (fog at sunrise is orange-grey, at noon white-grey, at night dark blue — the fog colour is computed from the sky horizon colour, not set by hand). **Wind:** a global vector (speed in m/s, direction in degrees) that drives: particles (Chapter 10), vegetation sway (Chapter 23), clouds (scroll speed), and audio (a wind loop whose volume and filter follow the speed). Wind gusts are a slow noise function (a 1D Perlin/noise over time, seeded) so the wind varies without a script.

## 21.6 The time-of-day editor control

The editor (Chapter 04) gains a **Time of Day panel**: a 24-hour dial (a circular slider, 00:00 at the top, clockwise) + a numeric time field + a date picker + latitude/longitude fields (with a "Use Glasgow" preset and a map-free numeric entry — a map picker is a later phase) + a time-scale slider (0 = frozen, 1×, 60×, 600×) + a Play button (advances time at the chosen scale) + preset buttons (06:00, 12:00, 18:00, 23:00 — the presets are the test cases in 21.7, one click away). Changing any control updates the viewport immediately (the sun, sky, shadows, fog, and exposure all follow). The panel shows the computed values read-only: solar elevation, azimuth, "Day/Night", and the sun colour temperature.

## 21.7 Test cases — 06:00, noon, 23:00 (with expected sun positions)

All tests use **Glasgow (55.86° N, 4.25° W — to verify the exact values at implementation) on 21 June 2026 (summer solstice, the longest day) and 21 December 2026 (winter solstice, the shortest day)**, so the expected values are season-dependent and the test names the date. The expected numbers below are **indicative, to be replaced by the algorithm's own published values when the reference table is generated** — the test asserts against the algorithm's reference table, not against the numbers in this paragraph, and the reference table is stored in the repo (`tests/daylight/solar-reference.csv`). The *shape* of the expectations, which the test must hold regardless of the exact algorithm, is:

Every case below asserts only against `tests/daylight/solar-reference.csv` once it exists (no numeric ranges are asserted in this chapter).

| Case | Expected (shape — exact values from the reference table) |
|---|---|
| **06:00, 21 June, Glasgow** | Sun just above the horizon in the north-east, warm orange light (~2500 K), long shadows pointing south-west, sky with an orange horizon band. |
| **Noon, 21 June, Glasgow** | Sun high in the south, white light (~6000 K), short shadows pointing north, bright blue sky. |
| **23:00, 21 June, Glasgow** | No sun — at 23:00 in June in Glasgow it is twilight, not full dark, and the test asserts *that* nuance: the sky is deep blue, not black, and the stars are faintly visible. The game must handle twilight correctly, not snap to "night = black". |
| **23:00, 21 December, Glasgow** | Full night: no sun, stars visible, moon (if the date has a moon above the horizon — the test checks the moon's computed elevation, not a fixed expectation), night exposure, moonlight as the only directional light. |
| **06:00, 21 December, Glasgow** | Still night (sunrise in Glasgow in December is 08:46 on 21 December 2026): no sun. The test asserts the engine does not assume "06:00 = sunrise" — the sunrise time depends on the date and latitude, and the test proves it. |

Additional tests: unit — the solar algorithm against its published worked examples (the algorithm's own test vectors); the colour-temperature conversion at 2000/4000/6500 K; the weather blend (Rain → Clear over 30 s, assert the precipitation value interpolates and the rain sound fades); the time-scale (600× advances 10 game-hours in 1 real minute, assert the sun elevation follows). Integration: set the editor time to each preset, render the reference scene headlessly, and compare against golden images per time of day (the golden set grows: `reference-0600.png`, `reference-noon.png`, `reference-2300.png`). Manual: watch a full day at 600× in the editor and confirm the transitions are smooth, with no snapping at sunrise/sunset or at the midnight wrap (23:59 → 00:00 must not flash).

## 21.8 Acceptance and what this chapter does NOT do

**Acceptance:** the 06:00/noon/23:00 tests pass against the reference table; the time-of-day panel works; rain/snow/fog/wind each change the picture, the light, and the sound together; the game at 23:00 in December is a night scene with stars and moonlight, not a darkened day scene; all Phase 0–12 tests still pass. **Not done:** snow accumulation, lightning (a flash + thunder delay is a later weather phase, listed, not faked — a lightning flash without the thunder-delay physics is a strobe, and the plan refuses it until it is done properly), a map-based location picker, or a weather *simulation* (the weather is a designed state with blends, not a meteorological model — the plan is honest that it is a game weather system, not a forecast).


# 22 — Terrain Generator from Real-World Maps / Teren din hărți reale

> **Grounding note.** (c) To verify — mandatory before downloading anything: the licence and offline-use terms of every real-data source (SRTM, OpenStreetMap, and any commercial elevation provider), the exact file formats and resolutions available, and the coordinate-projection library (name/version) at implementation time. Do not download or redistribute elevation data until its licence is checked and recorded.

## 22.1 Goal

Build terrain that is a real place: a hillside that is the actual hillside outside a real town, with the right height, the right slope, and the right biome — and, when no real data is available, a procedural fallback that is still believable. At the end of this chapter's work, the designer can pick a latitude/longitude rectangle, import its elevation, and walk a landscape that matches the map, with terrain tools to adjust it by hand afterwards.

## 22.2 Real elevation data — sources, licensing, and offline use (honest)

| Source | What it is (to verify at implementation) | Licence / offline note — CHECK BEFORE USE |
|---|---|---|
| **SRTM** (Shuttle Radar Topography Mission) | Global elevation, ~30 m resolution (SRTM1) / ~90 m (SRTM3), heightmap tiles | Public-domain (US government) as commonly understood — **verify** the exact dataset version and its terms in `docs/decisions/` before download; SRTM has voids (missing data) in steep terrain that must be filled (22.3) |
| **OpenStreetMap (OSM)** | Map data (roads, buildings, land use, water) — **not elevation** | ODbL licence — OSM gives *what is where*, not *how high*; it is used for roads/water/land-use overlays (22.5), with attribution required — verify the attribution wording |
| **Other elevation sources (to verify)** | National mapping agencies (e.g. Ordnance Survey in the UK, EU-DEM / Copernicus in Europe) and commercial providers | Each has its own licence, resolution, and cost — **no source is used until its licence is recorded**; a source that forbids redistribution cannot be shipped in the game, only used as a design reference |
| **Procedural fallback** | Perlin/simplex noise + erosion (22.4) | No licence issue; always available offline |

**Offline rule:** real-data import is a **design-time** operation (in the editor, with an internet connection, once). The game ships the imported heightmap (a project asset, Chapter 13), not a live download — a shipped game must not need the internet to load its terrain, and must not depend on a third-party server being up. The imported heightmap's source, licence, and attribution are stored in the terrain asset's metadata (`"source": "SRTM v3", "licence": "…", "attribution": "…"`) and shown in the editor and in the game's credits where the licence requires it. If a licence requires attribution, the attribution is in the shipped game — a missing attribution is a legal bug, not a cosmetic one.

## 22.3 Heightmaps — format, resolution, and the pipeline

A terrain is a **heightmap**: a grid of heights (metres above sea level, or above a local datum — the datum is recorded in the asset, because mixing datums is how a terrain ends up 50 m under the sea). Import: the source tile (GeoTIFF or a raw grid — format to verify per source) is read, reprojected to the engine's local coordinate system (a transverse-Mercator or a simple equirectangular projection for small areas — the projection is a named, tested function, with the error documented for areas larger than ~10 km, beyond which the flat-earth approximation breaks and the import warns), resampled to the engine's grid (default 1 m per vertex for a 1 km² tile at 1024×1024, or 2 m for a 2 km tile — the resolution is a setting, and the import reports the source resolution vs the chosen resolution so a 90 m source upsampled to 1 m is not mistaken for 1 m data), and **void-filled** (SRTM voids are filled by interpolation from the surrounding valid samples, with the filled area flagged in the editor as a hatched overlay — filled data is an estimate, and the designer must see where it is). The heightmap is stored as a 16-bit PNG or a raw float file in `assets/terrain/<name>.heightmap` (16-bit gives ~6 cm precision over a 4 km range — enough, and a named test asserts the round-trip error is < 0.1 m). **Chunks/tiles:** terrain larger than 1024×1024 is split into chunks (256×256 vertices each) with a shared border row (so chunk edges match exactly — a crack between chunks is a bug, tested by sampling the border), streamed by distance (chunks beyond the view distance are not drawn or simulated, Chapter 17 budgets apply). **Collision:** the physics world (Chapter 09) queries the heightmap directly (bilinear interpolation of the four surrounding heights) for the character controller's ground height — the player walks the real terrain, not a simplified mesh — with a lower-resolution collision heightmap (half resolution) as a performance option, and the difference between the two is logged at import.

## 22.4 Procedural terrain — the fallback, done properly

When no real data exists, the terrain is generated from **layered simplex noise** (to verify the noise library — name/version — at implementation; the noise must be seeded and deterministic, Chapter 09): a base frequency for mountains, a second for hills, a third for detail, combined with a **hydraulic-erosion pass** (a simplified droplet simulation, a few hundred iterations — enough to carve valleys and deposit sediment at valley floors) and a **thermal-erosion pass** (talus slopes: material slides down slopes steeper than the angle of repose, ~35°, so cliffs become scree). The generator's parameters are a preset (`Alpine`, `Rolling Hills`, `Plains`, `Coastal`) plus the seed — the same seed always gives the same terrain (determinism, tested). Procedural terrain is explicitly labelled in the editor ("Procedural — seed 1234"), so a designer never mistakes it for a real place.

## 22.5 Biomes — by altitude, climate, and latitude

Biomes are **rules, not paint**: a biome is assigned per terrain vertex (or per patch) from altitude, slope, latitude, and moisture (a moisture map, from the same noise as the terrain or from real climate data — to verify the source). The rule table (defaults, editable per terrain asset):

| Condition | Biome | Ground texture | Vegetation (Chapter 23) |
|---|---|---|---|
| Altitude > 1800 m (temperate) | Alpine | Rock, scree, snow above the snowline (snowline = altitude + latitude rule, not a fixed height) | Alpine shrubs, sparse conifers below the treeline |
| Altitude 800–1800 m, slope < 25° | Montane forest | Forest floor, moss | Conifers (spruce/fir), dense |
| Altitude 300–800 m, slope < 15° | Hills / mixed forest | Grass, leaf litter | Mixed broadleaf + conifers |
| Altitude < 300 m, slope < 5°, moisture high | Plains / fields | Grass, farmland (field pattern from OSM land use where available) | Grasses, small trees, hedgerows, crops |
| Near water (OSM water or a water level) | Riverside / lakeside | Sand, mud | Reeds, willows |
| Slope > 35° | Cliff / rock | Bare rock | None (a tree on a 40° slope is a bug, and the rule prevents it) |

Slopes of 25–30° carry only a few stunted pines on ledges (density ~0, otherwise rock/scree); above 30° there are no trees except a few stunted pines on ledges (§23.2 is operative, including on >35° Cliff ground, whose 'None' means no forest, not no ledge pine).

Latitude shifts the bands (a treeline at ~1800 m in the Alps is at ~600 m in northern Scotland (d) — the treeline falls with latitude and exposure, but no formula is asserted in this plan. Source a treeline dataset (a published treeline atlas / regional flora reference) and record it before the rule is relied on.) The biome map is shown in the editor as a colour overlay (toggleable), and the designer can paint biome overrides with a brush (Chapter 23's paint tools) — the rules are the default, the brush is the correction.

## 22.6 Editor tools — paint and adjust

The terrain editor (a mode in the level editor, Chapter 04) has: **Raise/Lower** (brush, size 1–50 m, strength, falloff smooth), **Flatten** (to a height, picked by clicking), **Smooth** (averages the neighbourhood), **Erode** (applies the erosion pass locally), **Paint biome / texture** (brushes for the ground layers — grass, rock, sand, snow — blended by a splat map, 4 layers per chunk, with the blend weights painted, not per-vertex colours), and **Import real data** (the dialog: enter a lat/lon rectangle, choose a source, see the licence + attribution before downloading, and watch the import progress). Every brush stroke is an undo command (Chapter 04). The terrain's heightmap is re-uploaded to the GPU after an edit (the chunk's mesh is rebuilt — a chunk rebuild is budgeted at < 50 ms, so a brush stroke does not hitch; a rebuild that takes longer is split across frames, documented). **Roads and water (OSM overlay):** OSM roads are imported as splines (flattened onto the terrain, with a road texture strip) and OSM water as a water plane at the recorded water level — both are *overlays* the designer can accept, edit, or delete, not automatic facts, because OSM data is sometimes wrong and the game must not ship a road through a house.

## 22.7 LOD, performance, and tests

**LOD:** terrain chunks use a geometry clipmap / chunked LOD (near chunks full resolution, far chunks half/quarter, with a skirt at the chunk border to hide cracks — the skirt is a named implementation detail, tested by the border-sampling test in 22.3). **Budgets:** a 2 km² terrain at 1 m resolution, viewed from a hilltop, renders in ≤ 4 ms GPU and ≤ 1 ms CPU (culling + LOD selection) on the reference hardware; the heightmap query for physics is ≤ 0.01 ms per call. **Tests:** unit — the projection (a known lat/lon maps to the expected local coordinates within 1 m for a 1 km area); void-filling (a synthetic void is filled and the filled values are within 10% of the surrounding trend); biome rules (a vertex at 2000 m in the Alps is Alpine, the same altitude in Scotland is not — the latitude rule is tested, not assumed); determinism (same seed → identical heightmap hash). Integration: import a real SRTM tile (a small, cached test tile in the repo — not downloaded in CI, because CI must not depend on an external server), build the terrain, walk the scripted route, and assert the player's ground height matches the heightmap within 0.05 m. Manual: the "real place" test — a person who knows the place walks the imported terrain and confirms the hill is where the hill should be.

**Acceptance:** a real-data import works end-to-end with its licence recorded; procedural terrain is deterministic; biomes follow the table; the editor tools work with undo; budgets hold. **Not done:** caves, overhangs (a heightmap cannot represent them — a cave is a mesh, not terrain, and the plan says so), or a terrain *simulation* (weathering over time is not simulated).


# 23 — Vegetation & Tree Generator / Vegetație și arbori

> **Grounding note.** (c) To verify: the tree/plant model source (procedural vs imported glTF — Chapter 13), the wind shader's OpenGL 3.3 support, and any real-world species-distribution data used as a reference. No species claim is presented as botanical fact beyond the logical rules stated here.

## 23.1 Goal

Fill the terrain (Chapter 22) with vegetation that is *right for the place*: conifers on the mountains, small trees and grasses on the plains, alpine shrubs above the treeline, reeds by the water — with density, species, size, and placement driven by altitude, slope, soil, moisture, and climate, so a player can read the landscape. At the end of this chapter, a hillside in the Alps and a plain in the lowlands look like different places, not the same trees pasted on different heights.

## 23.2 The rules — logical and realistic, by place

Vegetation placement is a **rule evaluation per patch** (a patch = a 4×4 m cell of the terrain), using the terrain's altitude, slope, biome (Chapter 22), moisture, and soil (a soil map: rocky / loam / sandy / wet, from the biome + noise, editable by brush). The default rule set (editable per terrain asset, and the *reason* for each rule is in the comment, so a designer can argue with it):

| Place | Species (examples, to verify against a regional flora reference) | Size | Density | Why (the logic) |
|---|---|---|---|---|
| Mountains, 1200–1800 m, slope < 25° | Conifers (spruce, fir, pine) | 15–25 m tall, trunk 0.3–0.6 m | Dense (200–400/ha) | Conifers tolerate cold, thin soil, and snow load; broadleaf cannot |
| Mountains, above the treeline (~1800 m temperate, lower at high latitude) | Alpine shrubs, dwarf pine, grasses | 0.3–1 m | Sparse patches | Above the treeline, trees cannot grow — a tree here is the bug the rule prevents |
| Mountains, slope > 30° | None, or a few stunted pines on ledges | — | ~0 | Steep slopes have thin soil and rockfall; vegetation cannot root |
| Plains, moist loam | Broadleaf (oak, beech, ash — regional mix), grasses, fields | Broadleaf 10–20 m; grass 0.3–0.8 m | Trees in copses (not uniform — see 23.3), grass everywhere | Broadleaf needs deep soil and moisture; plains provide both |
| Plains, dry/sandy | Smaller trees, shrubs, dry grass | Trees 5–10 m | Sparse | Water limits growth; trees are smaller and fewer |
| Riverside / lakeside | Willows, reeds, wet grass | Willows 8–15 m, reeds 1–2 m | Dense along the water's edge, fading with distance | Water-loving species cluster at the waterline |
| Fields (OSM farmland) | Crops (wheat/maize rows — a crop *type*, not a tree), hedgerows at the edges | Crops 0.5–2 m | Uniform rows inside the field, trees only on the boundary | A field is farmed, not wild — trees inside a wheat field are a bug |

**Size variation:** every plant's height/scale is randomised within its species range (seeded, deterministic — Chapter 09), with a bell-curve distribution (most plants near the mean, a few small, a few large), so a forest does not look like a clone army. **Age:** a species has a growth curve (a sapling is 20% of adult height); the generator can place a mixed-age stand (mostly adult, some saplings) — a forest of identical adults looks planted, a mixed stand looks grown.

## 23.3 Placement — clumping, not uniform random

Uniform random placement looks wrong: real vegetation **clumps** (a copse of oaks, a clearing, a dense spruce stand, a bare rock). Placement therefore uses: a **density noise** (a low-frequency noise map, so density varies smoothly across the landscape — dense here, sparse there), a **clumping step** (a second noise threshold that creates copses: where the clump noise is high, density is multiplied; where it is low, density is near zero, creating clearings), and **exclusion rules** (no vegetation on roads, in water, on buildings, or within 2 m of a path — the exclusion comes from the OSM overlay, Chapter 22, and from the level's placed objects). The generator runs **deterministically from the seed** (same seed + same rules = same forest, hashed in a test), and the result is stored as a **vegetation map** (per patch: species id, count, positions, scales — an asset, `assets/terrain/<name>.vegetation.json`, editable in the editor, not regenerated at runtime, so a designer's hand-placed tree is never overwritten by a re-run). **Hand editing:** the editor has a vegetation brush (add/remove a species, paint density, place a single tree by clicking, delete a tree by clicking it) — the generator is the starting point, the brush is the finish.

## 23.4 Trees and plants — how they are made

Trees are **procedural models** (a trunk + branches generated by a simple L-system / recursive branching rule — to verify the exact algorithm at implementation — with a leaf canopy as crossed quads or as a low-poly blob, per species) **or imported glTF models** (Chapter 13) for hero trees. The default is procedural for background trees (cheap, varied by seed, no artist time) and imported for the few trees near the player start (where the player looks closely). Grass is **instanced crossed quads** (two quads at right angles, a grass texture with alpha, swaying — 23.5) placed by the density map, with a per-patch count (e.g. 50 grass blades per m² in a meadow, 0 on rock). A tree model has LODs (23.5): the full model near, a billboard (a camera-facing quad with a rendered image of the tree) far. The billboard image is rendered once at import (from the 3D model, from 8 angles, so the billboard switches angle as the player orbits).

## 23.5 LOD, instancing, and wind sway

**Instancing:** all trees of one species and one LOD are drawn in **one instanced draw call** (per-instance position/scale/rotation/colour variation — the same instancing as Chapter 10's particles, the same GPU path, Chapter 03's 3.3 requirement). Grass is one instanced draw call per chunk. The budget: 10,000 trees + 100,000 grass blades in view must render in ≤ 3 ms GPU on the reference hardware (d) — the number is a budget, and the LOD system is what makes it hold. **LOD bands (per tree):** FULL (< 30 m: full model), MEDIUM (30–100 m: simplified model, half the triangles), BILLBOARD (100–300 m: 8-angle billboard), OFF (> 300 m or off-screen: not drawn). Grass: FULL (< 20 m), OFF beyond (grass that pops at 20 m is noticeable, so the fade is a 5 m cross-fade band, not a hard cut — the cross-fade is an alpha fade, documented, and the pop is a named visual test). **Wind sway:** the vertex shader bends each tree/grass instance by the global wind vector (Chapter 21) — the bend is proportional to height (the top sways more than the trunk) and to the wind speed, with a per-instance phase (seeded, so neighbouring trees do not sway in unison — a forest swaying in unison looks like a single object). The sway is a shader effect, not a CPU update: 10,000 trees swaying on the CPU would cost the frame; on the GPU it is free. **Shadows:** trees cast shadows only in the FULL/MEDIUM bands (billboards do not cast shadows — a billboard's shadow is a rectangle, and the plan refuses it); grass does not cast shadows at all.

## 23.6 Editor tools and tests

The vegetation editor (a panel in the level editor): a species list (with a thumbnail, the rule summary, and the density), a brush (paint density for a species, erase, place single), a "Regenerate" button (with the seed shown, and a warning that regeneration overwrites hand edits unless the "preserve hand edits" box is ticked — the default is ticked), and a "Show rules" overlay (the terrain coloured by the rule that placed each plant, so a designer can see *why* a tree is there). **Tests:** unit — the rule table (a patch at 2000 m in the Alps gets alpine shrubs, not oaks; a patch on a 40° slope gets nothing; a patch in a wheat field gets crops, not trees); determinism (same seed → identical vegetation hash); exclusion (no tree within 2 m of a road spline). Integration: generate a 1 km² dense-conifer test patch, assert the tree count is within 20% of the count expected from the fixed test density (20,000 trees/km² (d) — 200/ha, the low end of the §23.2 conifer band; a generator that places 100 trees where 20,000 were expected has a bug, and the count is the tripwire), render the scene headlessly, and compare a golden image. Manual: walk the terrain in first-person and in isometric (Chapter 15) and confirm the forest reads as a forest, the alpine zone reads as alpine, and no tree floats above the ground (a tree whose base is not on the terrain height is the most common vegetation bug, and the placement code snaps every plant's base to the heightmap — a named, tested rule).

**Acceptance:** the rule table holds, the counts hold against the fixed test density, the budgets hold (d — recorded as diagnostics until re-baselined), hand edits survive regeneration, and no tree floats or grows on a cliff. **Not done:** fruit/flowers as gameplay (picking an apple is a game feature, not a vegetation feature), or a full botanical simulation (growth over seasons is a later phase, listed, not faked).


# 24 — Appendix / Anexă: glossary, risks, non-goals, architecture, claims to verify

> **Grounding note.** (c) If any item in 24.5 turns out to be wrong, the chapter that uses it must be revised — the plan is not correct by assertion.

## 24.1 Architecture diagram in text (module map + dependencies)

```
applicationMain (Main, game loop, lifecycle)
  depends on: core, renderEngine, scene, input, audio, ui, editor, persistence, platform
core (math, time, logging, config, events, errors)
  depends on: JDK + JSON + logging only
renderEngine (Renderer, RenderManager, ShaderManager, ShaderProgram, Model, cameras, materials, lights)
  depends on: core, loader, assets
loader (Loader, VAO/VBO, GPU resource tracking)
  depends on: core
constants (AttributeList)
  depends on: core
scene (Scene, Entity, Component, SystemScheduler, SceneSerializer)
  depends on: core
assets (AssetDatabase, importers, hot reload, prefabs)
  depends on: core, loader
input (InputManager, ActionMap, bindings, calibration, profiles)
  depends on: core
audio (AudioManager, buses, clips, music, reverb)
  depends on: core, assets
physics (PhysicsWorld, custom solver, character controller; Jolt later behind the same interface)
  depends on: core, scene
particles (ParticleSystem, emitters, effects, backends)
  depends on: core, scene, renderEngine
animation (Animator, clips, blend trees, timelines, skeletal)
  depends on: core, scene
scripting (Lua via LuaJ — to verify, 24.5 — Script API, hot reload, sandbox)
  depends on: core, scene
ui (immediate-mode widgets, screens, theme, fonts, I18n)
  depends on: core, renderEngine, input
editor (viewport, outliner, details, content browser, gizmos, undo, play mode)
  depends on: scene, ui, renderEngine, assets
modelling (modeller tools, inference, groups/components, UV/texture pipeline)
  depends on: editor, assets, renderEngine
weather (solar position, sky, clouds, rain/snow/fog/wind)
  depends on: core, renderEngine, particles, audio
terrain (heightmaps, real-data import, procedural, biomes, LOD)
  depends on: core, renderEngine, assets
vegetation (rules, placement, instancing, LOD, wind sway)
  depends on: core, terrain, renderEngine
camera (CameraDirector, five modes — first-person, third-person, isometric, top-down, free)
  depends on: core, scene, renderEngine, input
persistence (saves, settings, localisation)
  depends on: core
profiling (profiler overlay, budgets, CI)
  depends on: core, renderEngine
platform (Windows jpackage, Android module/GLES backend, iOS decision document)
  depends on: everything above (packaging only — it never adds game logic)
```

**Dependency rule (binding):** lower modules never import upper modules. `core` imports nothing engine-specific. `editor` may import everything. A dependency pointing the wrong way is a design bug, caught in review.

## 24.2 Glossary

| Term | Meaning in this plan |
|---|---|
| AABB | Axis-aligned bounding box — a box whose faces are parallel to the world axes, used for broadphase collision and culling |
| ACES | Academy Color Encoding System filmic tone-mapping curve — the tone mapping used by UE5 by default and by this engine (Chapter 03) |
| ADR | Architecture Decision Record — a one-page file in `docs/decisions/` recording a decision, its context, and its consequences |
| Asset | Any file the game loads: texture, mesh, material, audio clip, scene, script, particle effect, animation, font |
| Blend tree | An animation node that blends clips by a parameter (e.g. speed) |
| Broadphase / narrowphase | Collision detection in two steps: broadphase finds *candidate* pairs cheaply (AABBs), narrowphase tests them exactly |
| BSP / CSG | Binary space partitioning / constructive solid geometry — used: push/pull that cuts a hole *is* a Boolean (CSG) operation (§14.2a); the geometry kernel (B-rep/CSG library/algorithm) is a named evaluation gated inside ACTION_PLAN Issue 25, not a standalone spike |
| Cook-Torrance / GGX | The PBR shading model (Chapter 03): GGX normal distribution, Schlick Fresnel, Smith geometry |
| Coyote time | The short grace period (0.1 s) after leaving a ledge during which a jump still works |
| Dead zone | The region around a stick's centre where input is ignored (Chapter 06) |
| Delta E (ΔE*) | CIEDE2000 colour difference — the unit of the fidelity bar (Chapter 20) |
| ECS | Entity-component-system (Chapter 02) |
| Fixed timestep | Physics advances in equal steps (1/60 s), never in variable frame time (Chapter 09) |
| Gimbal lock | (Avoided by the YXZ Euler order, Chapter 02 — the order is documented, not assumed) |
| Golden image | A reference PNG that a visual test compares the render against, within a tolerance |
| Hot reload | Re-loading an asset (script, texture, material) while the game runs, without a restart |
| IBL | Image-based lighting — lighting from an environment map (Chapter 03) |
| Instancing | Drawing many copies of one mesh in one draw call, with per-instance data |
| LOD | Level of detail — simpler versions of an object used at distance |
| Lumen / Nanite | UE5's real-time global illumination and virtualised-geometry systems — long-term research in this plan (Chapter 20), not Phase 2 features |
| Mipmap | Precomputed smaller versions of a texture, for minification and performance |
| PBR | Physically based rendering — the metallic-roughness material model (Chapter 03) |
| Prefab | A reusable scene fragment with linked instances and per-instance overrides (Chapter 13) |
| PSNR / SSIM | Peak signal-to-noise ratio / structural similarity — full-frame comparison measures (Chapter 20) |
| SDF font | Signed-distance-field font — a font rendered from a distance texture, crisp at any size |
| Splat map | A texture whose channels blend ground layers (grass/rock/sand/snow) on terrain |
| Treeline | The altitude above which trees cannot grow (a function of latitude, Chapter 22) |

## 24.3 Risks register

| # | Risk | Impact | Mitigation in this plan |
|---|---|---|---|
| R1 | One developer, multi-year scope, spare time | Burnout, abandonment | Tiny first milestone (M0), a playable game from M5, a working engine at every milestone; stopping anywhere leaves something shippable |
| R2 | iOS turns out to be unachievable on this stack | The App Store goal fails late | Honest Chapter 18.4, the iOS spike as a decision point (M15), no iOS claim in any listing until the spike passes |
| R3 | Android GLES backend is larger than estimated | Phase 14 overruns | The backend interface is designed in Chapter 03, the Android work is a separate milestone (M14), and the estimate is multi-month, not multi-week |
| R4 | Golden-image / fidelity tests are flaky across GPUs | CI noise, ignored failures | Documented tolerance + diff images (Chapter 01), fixed CI runner image, quarantine policy (Chapter 17) |
| R5 | A chosen library is unmaintained (JBullet, LuaJ, a noise library) | A foundation rots | The plan evaluates alternatives and records the decision (Chapters 09, 12); the custom physics path and the small Script API limit the blast radius |
| R6 | Scope creep ("UE5 has X, we must have X") | The plan never ships a game | Non-goals (24.4), the *Lantern Hall* test ("does this help the game?"), and the "deliberately does NOT do" list in every chapter |
| R7 | Real-data licences (SRTM/OSM) misunderstood | Legal exposure, a shipped game that must be pulled | Licence check before any download, attribution in the shipped game (Chapter 22) |
| R8 | Performance on integrated graphics | The game is unplayable for its audience | LOW preset + auto-detection (Chapter 07), budgets (Chapter 17), and the integrated-GPU reference machine |
| R9 | A script or asset breaks the game at runtime | A crash in front of a player | Sandboxing + per-script error isolation (Chapter 12), magenta/silence placeholders (Chapters 03/05), corrupt-file fallbacks everywhere |
| R10 | The fidelity bar is gamed (tolerances loosened to pass) | A false "beats UE5" claim | Fixed tolerances + ADR to change them (Chapter 20), labelled qualitative review (≥ 10 reviewers, not a pass/fail bar), the reference renders versioned |

## 24.4 Non-goals (complete list)

Consoles (PlayStation/Xbox/Switch); multiplayer networking; a full 3D modelling tool to replace Blender for organic/sculpted work; a full DAW; a terrain cave/overhang system (heightmaps cannot represent them); cloth/soft-body/fluid simulation; ray tracing on the OpenGL 3.3 target; cloud saves; voice chat; a plugin system for the editor in Phase 3; a node-based material editor; a visual-scripting graph editor (both unowned — research backlog, Chapter 20 §20.2); FBX import; direct `.skp` reading; iOS parity in Phase 14 (documented, costed, gated — Chapter 18.4); behaviour trees (after Windows ships, unowned — research backlog, Chapter 12a §12a.2); first-person viewmodel — deleted unless a task owns it (§15.3), unowned, research backlog. Photorealism as a goal in itself: the goal is a coherent, readable, well-lit stylised look at 60 fps, measured against UE5 on a fixed reference scene (Chapter 20), not an open-ended chase for realism.

## 24.4a Grounding labels — (d) added

(a) verified, (b) design decision, (c) to verify — plus **(d) unmeasured estimate / placeholder**: budgets, thresholds, densities and numbers described as indicative are (d) by that description, whether or not each carries the tag. (d) items are not measurements; they are placeholders to be replaced by a measurement or a named source, and no CI gate may fail on a (d) number until it is re-baselined. A (d) item can still be a design decision: the policy of having a budget is a design decision (b); the number is (d).

## 24.5 Claims to verify — consolidated list (mandatory before relying on any item)

Each item names what to check and where it is used. "To verify" means: check the primary source (documentation, licence, or a spike) and record the result in `docs/decisions/` or in the code comment at the use site. Nothing in this list is asserted as fact in this plan.

1. **Library availability/versions (to verify):** LuaJ's maintenance status and its instruction-limit/debug-hook support (Chapter 12); Jolt Java bindings' existence, version, and platform coverage (Chapter 09; Apple-silicon artifact `jolt-jni-MacOSX_ARM64`); the JSON library choice (Jackson vs Gson — version, Chapter 01); the logging choice (SLF4J + Logback versions, Chapter 01); a simplex/Perlin noise library (name/version, Chapter 22); the solar-position algorithm's published name, coefficients, and test vectors (Chapter 21); the black-body colour-temperature formula (Chapter 21).
2. **Platform capabilities (to verify):** the Android Gradle plugin version compatible with Gradle 9.9.3 (Chapter 18); the current Google Play AAB requirements and pre-launch checks (Chapter 18); Apple's current App Store rules for a Java-derived app and for Metal vs OpenGL (Chapter 18); GraalVM Native Image support for LWJGL/GLFW/OpenAL and for reflection-heavy code (Chapter 18); the OS user-data directory paths per OS (Chapter 16); the OS reduced-motion setting's availability per platform (Chapter 16); GLFW raw-mouse-motion availability per OS (Chapter 06).
3. **Format support (to verify):** glTF 2.0 exporter support in Blender for the features the engine uses (skeletal, PBR materials) (Chapters 11, 13); SketchUp's export formats (OBJ/COLLADA natively, glTF only via a named extension, in the user's SketchUp version) and the `.skp` format's openness (Chapter 14); SRTM's exact dataset version, resolution, voids, and licence (Chapter 22); OSM's ODbL terms and attribution wording (Chapter 22); any national mapping agency's licence before use (Chapter 22); the regional flora reference for the species in Chapter 23.
4. **UE5 reference (to verify when the fidelity test is first run):** the UE5 version, the project settings, the material/light/exposure values, and the reference renders (Chapter 20) — record all of them in `tests/fidelity/README.md` at that time; do not back-fill a version number into this plan from memory.
5. **Hardware and numbers (to verify):** the reference hardware definition (Chapter 17); the Glasgow latitude/longitude defaults and the solstice sunset time used in the daylight tests (Chapter 21 — assert against the solar algorithm's reference table, not against the indicative numbers in the chapter); the treeline rule (Chapter 22 — qualitative only; no formula is asserted; source a treeline dataset before relying on it).

6. **Starting-point facts (already verified, do not re-verify from memory):** Java 21, Gradle 9.9.3, LWJGL 3.4.1, OpenGL 3.2-era triangle (`#version 150 core`; 3.3 core is the Phase 2 target), GLFW, JUnit 5, CI with `xvfb-run`, the packages/files/golden PNGs in Chapter 00, and the stale README (LWJGL 2.9.3). If the repo changes, re-verify Chapter 00 first — it is the foundation every other chapter stands on.
