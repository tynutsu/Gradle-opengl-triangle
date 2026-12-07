# ADR 0014: imgui-java spike — build the Phase 7 UI in-house

- **Status:** Accepted (spike verdict; Issue 17 follows it)
- **Date:** 2026-12-07
- **Context:** Plan Issue 04 (GitHub #9), spike S4, 3 points
- **Note on numbering:** the plan names ADR 0007 for this verdict, but
  0007 was already used by Issue 08 (rendering 2A), so 0014 is the
  next free number. (Housekeeping, noticed while numbering: 0010 is
  used twice — `0010-play-mode.md` and `0010-threading-allocation.md`.)

## Decision

Build the Phase 7 UI system **in-house**, on top of the `ui-minimal`
toolkit that already ships in the editor, with the widget catalogue
cut to the six widgets Chapter 08 §8.3 names: label, button, toggle,
slider, text field, panel/window. Do **not** adopt imgui-java.

## What was proven

The spike built a minimal imgui-java window (one button, one slider)
on the engine's own stack, on branch `spike/issue-04-imgui`:

- **Version:** imgui-java 1.92.7.1 (SpaiR binding, Dear ImGui 1.92.7,
  docking branch), from Maven Central. MIT licensed (binding and
  Dear ImGui). Active upstream: 74 releases, last release July 2026.
- **LWJGL compatibility:** no version fight. The `imgui-java-lwjgl3`
  1.92.7.1 POM already imports the LWJGL BOM 3.4.1 — the project's
  version — and dependency resolution confirms LWJGL 3.4.1 everywhere.
  The demo ran against LWJGL 3.4.1 on an OpenGL 3.3 core context
  (llvmpipe, under xvfb).
- **It renders:** `./gradlew runImguiSpike --args="--frames=10
  --screenshot=docs/spike-04-imgui/screenshot.png"` — frame 1 onward
  produces 1 draw list, 256 vertices, 420 indices per frame; the
  screenshot in `docs/spike-04-imgui/screenshot.png` shows the window,
  button and slider. (Frame 0 legitimately produces zero draw lists:
  Dear ImGui skips a newly appearing window's first draw while its
  size is computed.)
- **It responds to input:** 4 integration tests pass headlessly —
  frames render real pixels, a synthetic press+release over the
  button registers a click, a synthetic drag moves the slider from
  0.5 to ~0.8, and the context can be destroyed and recreated.
  (GLFW has no synthetic input API; the tests inject Dear ImGui
  mouse events through a pre-frame hook. The hidden window is never
  focused under xvfb, so the backend never polls a cursor position —
  that had to be injected too.)
- **Navigation and clipboard exist in the binding:** verified in the
  jar, not just the docs — `ImGuiConfigFlags.NavEnableKeyboard` /
  `NavEnableGamepad` / `DockingEnable` are present and distinct, the
  demo enables keyboard and gamepad nav, `ImGuiImplGlfw` has
  `updateGamepads()` polling GLFW gamepads, `inputText` /
  `inputTextMultiline` / `combo` exist, and the backend wires the
  clipboard through `glfwGetClipboardString` /
  `glfwSetClipboardString`.
- **Catalogue depth:** Dear ImGui ships far more than the six
  widgets — tables, trees, combos, colour editors, docking,
  multi-viewport — plus bundled extensions (ImPlot, ImNodes,
  imgui-node-editor, ImGuizmo, ImGuiFileDialog). All real.

Two integration bugs were found and fixed during the spike, both in
the spike's own code, neither a defect in the library:

1. `ImGuiImplGl3.newFrame()` must be called every frame before
   `ImGui.newFrame()` or Dear ImGui aborts the process with the
   "font atlas is not built" assertion.
2. `ImGuiImplGl3` / `ImGuiImplGlfw` in 1.92.7.1 shut down with
   `shutdown()`, not `dispose()` (the older name from tutorials).

One environment quirk, also in the spike's code, not the library:
loading AWT's native libraries (ImageIO) in the same process as the
imgui JNI library aborts this sandbox with a glibc double-free, and
`libXtst` is absent here. The spike's screenshot writer is pure Java
for that reason; it is a spike-only workaround, not an engine rule.

## Comparison

| Concern (Chapter 08) | imgui-java 1.92.7.1 (proven) | In-house on ui-minimal (proven) |
|---|---|---|
| Six widgets (label, button, toggle, slider, text field, panel) | All exist, plus dozens more | Five exist (no toggle); toggle is a checkbox variant of button |
| Focus model (focus ring, Tab order, Enter/Space, arrow-key sliders) | Built in, with keyboard nav | Only text-field focus exists; a full model is still to build |
| Gamepad navigation | Built in (`updateGamepads`, one focus path shared with keyboard) | Not built; would ride the Issue 15 action map, one focus path |
| Text input | `inputText` with cursor, selection, undo | Text field exists; selection/clipboard are partial |
| Clipboard | Built in via GLFW | Not built; the same two GLFW calls (`glfwGet/SetClipboardString`) |
| Theming | `ImGuiStyle` in code; default dark theme | `assets/ui/theme.json` data, per Chapter 08 §8.8 |
| Fonts, Romanian diacritics | Default atlas is ASCII-only — the spike screenshot renders the em-dash in the window title as `?`. Romanian needs a TTF with Latin Extended-A loaded via `addFontFromFileTTF`, a second font system | SDF atlas already carries Romanian diacritics (Chapter 03 golden test) |
| Rendering path | Own GL backend (desktop GL + GLFW only) | The engine's own `RenderBackend` — the same path as the game |
| Android / GLES (Issue 36) | No path: no GLFW and no desktop GL on Android; adopting now means a second UI implementation for mobile later, or a custom ImGui ES backend | Ports for free with the GLES backend |
| Editor integration | Replaces ui-minimal: every editor panel (outliner, details, content browser, Controls, toolbar) reworked to ImGui calls; the fixed five-region layout becomes docking or custom layout | Already integrated — Issues 11–13 shipped on it |
| Dependencies | 3 Maven artifacts + 3 native artifacts; JNI native library per platform | None new |
| Future widgets (node graph, timeline) | ImNodes / imgui-node-editor bundled | Each new widget is new code to write and maintain |

## Test-suite interaction found (matters for adoption)

The imgui JNI library does not share a JVM with the engine's other
native libraries in this sandbox:

- Combined `test` task (all layers, one JVM): aborts with
  `double free or corruption (fasttop)` — AWT (BufferedImage /
  ImageIO in the visual tests) plus the imgui JNI library. The
  same crash hit the spike's screenshot writer until it was
  rewritten in pure Java (no ImageIO/AWT). Verified against a
  fresh clone of main `4db2fa6`: `test` is green there (591 tests,
  0 failures, 1 skipped), so the crash is introduced by the spike.
- Combined `testIntegration` task (one JVM): aborts at shutdown
  with `free(): invalid pointer` after all 16 classes pass
  (87 tests, 0 failures) — the imgui JNI library plus the audio
  (OpenAL) and render (LWJGL) natives. The imgui tests pass alone
  (4/4, BUILD SUCCESSFUL), and the task goes green with
  `forkEvery = 1` (89 tests, 0 failures, 1 skipped, 2m 49s).
- The `test` task on this branch excludes `spike/imgui/**` for the
  AWT clash; `testIntegration` forks one JVM per class. Both are
  spike-branch-only workarounds, documented in `build.gradle`.

This is sandbox evidence only (llvmpipe, this glibc) — it may not
reproduce on a developer machine — but it is real: adopting
imgui-java would force test-suite surgery (per-class forking or
splitting the imgui tests out) from day one, on top of the
replacement work. It is a further, small point for in-house.

## Why in-house wins for this engine

1. **The engine is multi-platform by design.** Windows, Android and
   (as a decision) iOS are all in the plan, and the GLES backend is
   a committed piece of work (Issue 36). A UI that renders through
   `RenderBackend` reaches every platform the renderer reaches.
   imgui-java's backend is desktop-only; adopting it now buys a
   second UI implementation for mobile later.
2. **The in-house toolkit is already proven, not estimated.**
   `ui-minimal` is 944 lines including its renderer, and the whole
   editor — five regions, details panel, gizmos, remapping UI, play
   mode — ships on it across three merged issues. Its call
   convention is already the one Chapter 08 specifies.
3. **The remaining gap is bounded and fits Issue 17's 8 points:**
   a toggle widget, a focus model (ring, Tab order, activation,
   arrow-key sliders), gamepad navigation through the existing
   action map, and clipboard through the two GLFW calls. The hard
   parts — rendering, fonts, input plumbing — already exist.
4. **Fonts and theming are already solved in-house** (SDF atlas
   with Romanian diacritics; theme as JSON data). Adopting would
   add font-loading work and a second font system for no gain in
   Phase 7's scope.
5. **The cost of adopting exceeds the cost of finishing.**
   Replacing every editor panel, styling ImGui to the game's look,
   loading Romanian fonts, and carrying a JNI native per platform is
   more work than the focus/gamepad/clipboard gap — and it lands
   right before the 8-point Phase 7 issue.

## Revisit conditions

Revisit this decision (adopt imgui-java, or adopt it for the
retained island only) if any of these becomes true:

- Phase 7's scope grows beyond the six widgets — e.g. tables,
  trees or a file dialog are needed in a menu.
- The Chapter 12 visual-scripting node-graph editor is planned:
  ImNodes / imgui-node-editor is the candidate for that retained
  island, per Chapter 08's own revisit condition.
- The in-house focus / gamepad work overruns Issue 17.

## Consequences

- Issue 17 (Phase 7 UI system, GitHub #22) proceeds in-house with
  the six-widget catalogue from Chapter 08 §8.3. Its scope follows
  this verdict, as the spike's acceptance criteria require.
- The spike code stays on `spike/issue-04-imgui` and is never
  merged. The imgui-java dependencies in `build.gradle` on that
  branch are spike-only and do not carry to `main`.
- Dear ImGui writes `imgui.ini` next to the working directory by
  default; if imgui-java is ever adopted, redirect it
  (`io.setIniFilename`) instead of letting it land in the repo root.

## Evidence

- Demo: `src/main/java/spike/imgui/ImguiSpikeDemo.java`,
  `ImguiSpikeMain.java` (`./gradlew runImguiSpike`, `--frames N`,
  `--screenshot <path>`).
- Tests: `src/test/java/spike/imgui/ImguiSpikeDemoTest.java`
  (integration, 4 tests), `ImguiVersionTest.java` (unit, 3 tests).
- Screenshot: `docs/spike-04-imgui/screenshot.png`.
- Full suite on the spike branch (measured, xvfb-run):
  `test` 591 tests, 0 failures, 1 skipped (spike tests excluded —
  see the interaction note above; equals the fresh-main baseline
  of 591); `testUnit` 497, 0 failures (includes the 3 imgui
  version tests); `testIntegration` 89, 0 failures, 1 skipped
  (85 baseline + 4 imgui demo tests, with `forkEvery = 1`);
  `testVisual` 11, 0 failures; `testSmoke` 2, 0 failures.
  Fresh-clone check passed with identical counts.
- Machine/setup: Linux sandbox, Temurin JDK 21, Gradle 9.9.3,
  LWJGL 3.4.1, llvmpipe via xvfb-run, imgui-java 1.92.7.1.
