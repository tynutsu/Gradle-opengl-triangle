# ADR 0011 — Render backend boundary

Status: accepted as the Issue 08 spike design; backend implementations
remain future work.

## Context

Chapter 03 moves the renderer to OpenGL 3.3 core, while Chapter 18
targets Android OpenGL ES 3.0. Their shader versions differ
(`#version 330 core` vs `#version 300 es`), and ES also requires
precision declarations. Sharing one shader string or allowing GL
types to leak into renderer code would couple the Android port to the
desktop implementation.

## Decision

- Define the API in `core.render.RenderBackend`, with generic,
  implementation-owned program, texture and mesh handles.
- The boundary owns context lifecycle, shader compilation, texture
  upload/deletion, draw submission, close requests and presentation.
  Its public signatures use only JDK types.
- Each shader stage carries both source variants in
  `ShaderSourceVariants`. Implementations select the matching pair
  using their `shaderDialect()` and `ShaderProgramSource.forDialect`:
  DesktopGL selects GLSL 330 core; GLES selects GLSL 300 es. Callers
  supply the paired source object, not a dialect or native shader
  objects.
- Texture uploads use explicit dimensions, pixel format and packed
  read-only bytes, with the top row first. Draw commands carry opaque
  handles and a copied 4x4 model matrix. Mesh creation/upload remains
  outside this spike.
- The current `renderEngine` code is not migrated by this spike. No
  concrete backend or Android code is added.

## Evidence and limits

`RenderBackendTest` runs as a headless unit test on the project's
Java 21 toolchain. It verifies source-pair selection for both shader
dialects, texture payload validation and draw-matrix ownership. These
tests prove that profile-specific shader strings can be kept and
selected at the backend boundary; they do not compile GLSL.

Runtime compilation through both paths is not available in this
spike: the repository has no `RenderBackend` implementation, the
existing window requests desktop OpenGL 3.2 with GLSL 150, and the
build has no OpenGL ES binding or Android context. Consequently,
neither the new GLSL 330 path nor the GLSL ES 300 path is claimed as
driver-compiled. The GLES path requires the separate Android/backend
work in Chapter 18; desktop compilation should be added with the
DesktopGL implementation and a 3.3 context.

Review: self-reviewed the API and documentation against Issue 08;
runtime shader compilation is explicitly recorded as unverified.

## Consequences

- Phase 2 can implement the renderer against this API without
  importing LWJGL GL classes into `core.render`.
- The existing Phase 0–1 renderer remains unchanged until that
  migration is undertaken.
- The mesh-resource contract must be specified before a concrete
  backend is used; this spike deliberately does not define mesh
  upload.
