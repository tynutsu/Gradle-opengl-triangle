# Architecture

The module map, kept in sync with the code. The full map is in the
plan (`docs/ENGINE_PLAN.md`, Chapter 00 §0.4 and Chapter 24 §24.1);
this file is the short version for the code as it stands today.

Dependency rule: **lower modules never import upper modules.**
`core` imports nothing engine-specific. `renderEngine` never imports
`editor`. A dependency that points the wrong way is a design bug,
caught in review, not a style preference.

## Packages today

| Package | Contents | May depend on |
|---|---|---|
| `core` | Config, JSON loading, logging setup (via SLF4J) — the foundations every phase uses | Nothing engine-specific; only JDK + Jackson + SLF4J |
| `applicationMain` | `Main`: entry point, game-loop orchestration, startup/shutdown | `core`, `renderEngine`, `loader` |
| `renderEngine` | `RenderManager` (window/context), `Renderer`, `Model`, `ShaderManager`, `ShaderProgram` | `core`, `loader` |
| `loader` | `Loader` (VAOs/VBOs), `GpuResourceTracker` | `core` |
| `constants` | `AttributeList` (vertex attribute indices) | `core` |

Packages not yet created — one per system, created in its phase:
`scene`, `audio`, `input`, `editor`, `assets`, `physics`,
`animation`, `scripting`, `ui`, `persistence`, `platform`.

## What exists today (Phase 0)

One white triangle. `Main` loads the config, creates a GLFW
window (OpenGL 3.2 core, GLSL `#version 150 core`), creates one
triangle model, and loops clear → draw → swap buffers until the
window is asked to close, then deletes the VAOs/VBOs, the shader
programs and the window, and logs the run. There is no scene, no
editor, no audio, no input mapping, no settings screen, no physics,
no animation, no scripting, no asset importer, no save system and
no packaging. The move to OpenGL 3.3 core (`#version 330 core`) is
a Phase 2 decision, not a property of the triangle.

## Verified baseline (Phase 0, from `build.gradle`)

- Java 21, Gradle 9.9.3, LWJGL 3.4.1 (BOM), JUnit 5.11.4.
- LWJGL modules actually on the classpath: `lwjgl`, `lwjgl-glfw`,
  `lwjgl-opengl`, each with natives for Windows, Linux and macOS.
  The plan's Chapter 00 also names `lwjgl-openal` and `lwjgl-stb`;
  neither is a dependency yet — OpenAL arrives with Phase 4
  (audio), STB with the texture work. The list in `build.gradle`
  is the source of truth.
- JSON: Jackson Databind 2.18.2 (ADR 0002). Logging: SLF4J 2.0.17
  + Logback 1.5.18 (ADR 0001).
- Shaders live as files in `src/main/resources/shaders/`, never
  hardcoded in Java. `ShaderManager` (in `renderEngine`) owns
  shader program lifecycle.

## Naming conventions (binding)

Packages are lower-case single words. Classes are `PascalCase`
nouns (objects) or verb-nouns (`ShaderManager`, `Loader`). Methods
are `camelCase` verbs. Constants are `UPPER_SNAKE_CASE`. Test
classes are `<Class>Test` in the same package under `src/test`.
Resources are lower-case hyphenated
(`golden-triangle-16x9.png`). A class over ~400 lines is a smell —
split it. A method over ~40 lines is a smell — extract it.
