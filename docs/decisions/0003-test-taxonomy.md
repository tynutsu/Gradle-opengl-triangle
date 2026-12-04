# ADR 0003 — Test taxonomy: unit / integration / smoke / visual

Status: accepted (Phase 0, Issue 05).

## Context

Tests were a flat list in `src/test/java`, with no way to run the
fast layer while editing and the slow GL layer in CI separately.
The plan requires four layers, each tagged and runnable on its
own, and one shared GL-context helper.

## Decision

- Layers and tags: `unit`, `integration`, `smoke`, `visual`
  (JUnit 5 `@Tag`). See `docs/testing.md` for the table.
- Gradle tasks: `testUnit`, `testIntegration`, `testSmoke`,
  `testVisual` (defined in `build.gradle` with tag filtering);
  `test` runs every layer. Speed budgets: unit < 5 s,
  integration < 30 s, smoke < 60 s, visual < 60 s.
- GL tests obtain their context through the one shared helper,
  `TestGlContext` (`src/test/java/renderEngine/`): GLFW init once
  per class, one hidden window per test. No test duplicates
  window-creation code.
- The old `@Tag("gl")` on `RenderContentTest` is replaced by
  `@Tag("visual")` — the taxonomy has four names and `gl` is not
  one of them.
- Tests run with `java.awt.headless=true`: no test opens an AWT
  window (GLFW owns the windows; AWT is only `BufferedImage` /
  `ImageIO` in the visual test), so the suite also runs on
  machines without the X11 client libraries AWT's natives need.

## Consequences

- A test that creates a GLFW window or GL context but is tagged
  `unit` is misclassified and must be moved.
- `TestGlContext` is test-only code; production code must never
  depend on it.

## Alternatives rejected

- `-D` includes instead of Gradle tasks: works, but is harder to
  discover than `./gradlew testUnit`. The tasks are thin wrappers
  over the same tag filter.
- One `test` task with everything: the status quo; rejected —
  the fast layer must be runnable in seconds during editing.
