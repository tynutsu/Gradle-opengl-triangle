# ADR 0006 — RenderBackend interface: DesktopGL vs GLES split

Status: accepted (spike, Issue 03). The interface is specified and
proven for the desktop path; the GLES path is specified and
source-verified, not compiled on a real ES context — see "What was
not proven".

## Context

Chapter 18's Android port needs a `RenderBackend` interface that
Chapter 03 never specified: the same scene and materials, but
shaders written for `#version 300 es` (the ES equivalent of the
desktop `#version 330 core`), with the differences isolated in a
backend interface so game code never sees them. Before the
renderer is written against anything (Issue 08), the split has to
exist as code, and the version split has to be proven isolable —
not asserted in prose.

## Decision

- **Interface** `core.render.RenderBackend`, in code, owning four
  areas and nothing else: context (`createContext`, window + GL
  context, swap, close), shader compilation (`compileShader`,
  `linkProgram`), texture upload (`uploadTexture`, sRGB vs linear
  in the `TextureSpec`), and draw submission (`createMesh`,
  `drawMesh`, `clear`). Texture upload preserves the active unit's
  existing 2D binding. Handles are plain `int` native ids, so
  the Chapter 01 resource tracker can enumerate them (ADR 0010).
- **Dialect** `core.render.GlslDialect`: the version line and the
  header lines live here and nowhere else. Desktop:
  `#version 330 core`, no precision lines. GLES:
  `#version 300 es` plus precision lines (`highp float` in the
  vertex header; `mediump float` + `mediump sampler2D` in the
  fragment header — GLSL ES requires a default float precision in
  the fragment shader; there is no default to fall back on).
- **Shader bodies are written once**, in the shared subset of
  GLSL 330 core and GLSL ES 3.00, with no `#version` line.
  `GlslDialect.prepare()` enforces the subset in code: it rejects
  bodies carrying a `#version` line, and rejects legacy
  constructs (`attribute`/`varying`, `gl_FragColor`,
  `texture2D`/`textureCube`). A body that needs something in
  only one dialect is a design error in the body, not a reason
  to fork the shader.
- **No geometry stage.** The interface compiles VERTEX and
  FRAGMENT only: GLES has no geometry shaders, so no Phase 2 code
  can ask for one.
- **First implementation** `DesktopGlBackend`: GLFW window +
  OpenGL 3.3 core via LWJGL — 3.3, not the triangle's 3.2,
  because a 3.2 context cannot compile `#version 330 core`
  shaders. Attribute locations follow the existing layout
  (positions 0; normals 1, UVs 2 when present — Issue 08 should
  promote 1 and 2 into `AttributeList`).
- **Second implementation** `GlesBackend`: dialect-correct, but
  every GL-calling method throws `UnsupportedOperationException`
  naming Issue 36. It is not a working backend and does not
  pretend to be one (see below).
- **Errors carry the driver log.** `ShaderCompileException`
  names the backend, the stage, and the info log verbatim; a
  failed compile deletes the shader instead of leaking it.

## What was proven, with evidence

Run in this sandbox (Mesa llvmpipe under `xvfb-run`, Gradle
9.9.3, JDK 21, 2026-12-04), on branch
`spike/issue-03-renderbackend` from `main` 6be60cf:

- The spike shader pair (`src/test/resources/shaders/
  spike-pair.vert/.frag` — the triangle's bodies, version line
  removed) compiles and links through `DesktopGlBackend` on a
  real 3.3 core context, draws a triangle, and reports no GL
  error: `RenderBackendIntegrationTest`, 4 tests, 0 failures.
  The driver reported an OpenGL 4.5 context for the 3.3 core
  request, which accepts `#version 330 core`.
- The same two bodies prepare for GLES from the same code
  path, differing only in the header: unit tests assert the
  desktop source is exactly `#version 330 core` + body and the
  ES source is exactly `#version 300 es` + precision lines +
  body (`RenderBackendTest`, 11 tests, 0 failures). The
  existing triangle shaders, once their `#version 150 core`
  line is stripped, also prepare cleanly under both dialects.
- Full suite after the spike: 109 tests, 0 failures (94 on
  `main` + 15 new), and a fresh-clone check of the spike branch
  also passes 109/109.

## What was not proven

- **The ES pair was not compiled on a real ES compiler or
  device in this sandbox.** There is no EGL/GLES runtime here
  (no `libEGL`/`libGLESv2`), no GLES bindings on the classpath
  (only `lwjgl-opengl`), and no `glslangValidator` — `apt`
  has no glslang package in its current lists (update still
  running when the spike was written). The ES source is
  therefore verified at the source level only: same body, ES
  header, nothing outside GLSL ES 3.00. Real ES compilation
  and a rendered triangle on a real Android device are Issue
  36's acceptance test, and this spike does not claim them.
- **The interface is not yet wired in.** `Renderer`,
  `ShaderProgram` and `Loader` still call GL directly; Issue
  08 rewrites them against `RenderBackend`. Until then the
  interface is a specified, tested boundary with one real
  implementation — not the renderer's implementation.

## Consequences

- Issue 08 (Rendering 2A) is unblocked: it can write the
  renderer against `RenderBackend` and compile one shader pair
  per backend, with no `#ifdef` in game code.
- Issue 36 (Android GLES backend) still has to implement
  `GlesBackend` for real, on a device, and prove the ES pair
  compiles there. Nothing in this spike makes that work smaller
  except that the interface and the shader bodies already exist.
- Shader bodies from now on must stay in the shared subset;
  `GlslDialect.prepare()` will reject a body that breaks it at
  compile time, on either backend.

## Alternatives rejected

- **One backend with `#ifdef` / string switching in game
  code:** the version split would leak into every shader and
  every caller, and the GLES path could only be tested by
  building for Android. Rejected: the split is the backend's
  job, and the spike proves it can be.
- **Two shader files per shader (one per dialect):** doubles
  every shader edit and guarantees the two copies drift apart.
  Rejected: one body, two headers.
- **Deferring the interface until Issue 36:** Chapter 18
  depends on it, and Issue 08 would then write a renderer
  that calls GL directly and has to be rewritten for Android.
  Rejected: specify it now, while the renderer is still small.
