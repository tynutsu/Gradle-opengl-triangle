# Testing

## Layers (ADR 0003)

| Layer | Location | What it proves | Needs | Speed budget |
|---|---|---|---|---|
| Unit | `src/test/java/...`, mirroring `src/main` | Pure logic: config rules, the leak tracker, `Model` data, attribute indices, shader source loading; scene math, ECS rules, scheduler order and clamping, serializer round-trips and rejection cases (no GL context) | JVM only, no GL context | < 5 s total |
| Integration | `src/test/java/.../*IntegrationTest.java` | Two or more real classes together, still no window: e.g. `Loader` + `Model` VAO creation in a headless GL context; `SceneRenderIntegrationTest` loads the three-triangles scene, runs the scheduler and renders it, then compares with its golden image | Headless GL via `TestGlContext`, under `xvfb-run` | < 30 s |
| Smoke | `SmokeTest` in `applicationMain` | The application starts, creates a window, runs frames, exits, no uncaught exception, zero leaked GPU resources in the log | `xvfb-run` | < 60 s |
| Visual / golden | `RenderContentTest` (parameterised), `ReferenceSceneVisualTest` | Rendered pixels match the golden PNGs within tolerance, at 16:9, 4:3 and 1:1 | `xvfb-run`, fixed viewport sizes | < 60 s |

Rules: unit tests must never create a GLFW window or GL context —
if one does, it is misclassified and must be moved. Integration
tests that need GL must obtain the context through the one shared
helper, `TestGlContext` (`src/test/java/renderEngine/`), not by
duplicating window-creation code in each test. Every test class has
a one-line Javadoc stating which layer it is and what would make it
fail. Tests never open an AWT window; the build sets
`java.awt.headless=true` for test JVMs (AWT is only used for
`BufferedImage`/`ImageIO` in the visual test).

## Running the tests

```sh
./gradlew test              # every layer
./gradlew testUnit          # fast layer only, while editing
./gradlew testIntegration   # needs xvfb-run on headless Linux
./gradlew testSmoke         # needs xvfb-run on headless Linux
./gradlew testVisual        # needs xvfb-run on headless Linux
```

On headless Linux, prefix with `xvfb-run -a`, e.g.
`xvfb-run -a ./gradlew test`. The CI workflow does this. If GLFW
cannot start (no display), the GL tests skip with an assumption
instead of failing, so the rest of the suite still runs.

## Golden-image discipline

The golden PNGs in `src/test/resources/renderEngine/` are the
project's visual contract:

- `golden-triangle-16x9.png` — 512×288
- `golden-triangle-4x3.png` — 512×384
- `golden-triangle-1x1.png` — 256×256
- `golden-three-triangles-16x9.png` — 512×288, the three-triangles
  scene (Phase 1): left triangle scale 1, middle scale 0.5, right
  scale 2 — compared by `SceneRenderIntegrationTest`, which also
  checks individual points inside and outside each triangle, so
  a wrong transform fails even if the golden were regenerated
  from a wrong render.
- `golden-reference-pbr-16x9.png` — 512×288, `golden-reference-pbr-4x3.png` —
  512×384, `golden-reference-pbr-1x1.png` — 256×256: the Phase 2A
  reference PBR scene, compared by `ReferenceSceneVisualTest`.
  The test also checks individual points — sky, ground, centre
  calibration sphere, red cube, lantern, and the glass blend —
  so a wrong material or light fails even if the golden were
  regenerated from a wrong render. The glass point is computed:
  the test derives the expected blended pixel from `Brdf` and
  `Srgb` in Java, so it cannot pass by construction.

How they were captured: a hidden window at the fixed size above,
clear colour RGB (31, 0, 247) — `Renderer`'s RED 0.12, GREEN 0.00,
BLUE 0.97 — no camera, triangle shader `#version 150 core`,
painted white. The comparison rule, as implemented in
`RenderContentTest`: a pixel counts as different only if some
channel differs by more than 10 (0–255), and the test fails if
more than 0.5% of pixels differ. That tolerance is looser than the
plan's placeholder (≤ 4 per channel, ≤ 0.1% of pixels) and was kept
because it is what the test has always used; tighten it once the
CI runner's rendering is known to be stable, and record the change
in an ADR, not by silently editing the test.

Regeneration is deliberate, never a side effect of a failing test:

```sh
xvfb-run -a ./gradlew testVisual -DupdateGolden=true
```

That rewrites the golden PNGs from the current render. Review
them as a diff before committing — a regenerated golden that was
never looked at is not a test. A missing golden image fails the
test loudly, naming the aspect ratio, the pixel-difference count
and the path of the written actual screenshot
(`build/test-screenshots/`).
