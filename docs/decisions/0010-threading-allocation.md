# ADR 0010 — Threading / allocation model, JPMS, LWJGL modules

Status: accepted (Phase 0, Issue 05). The threading model is the
target; the single-threaded note below is the honest current state.

## Context

The engine will grow a simulation, a renderer, audio and asset
decoding. Those must not step on each other, and the hot loop must
not allocate. The decisions are taken now so Phases 1+ do not
each invent their own threading.

## Decision

- **Render thread:** the GLFW/main thread owns the GL context.
  Only that thread makes GL calls. (Today this is also the only
  thread: `Main` runs the loop on the main thread. The logic
  thread below does not exist yet.)
- **Logic thread:** one thread stepping the fixed-timestep
  simulation (Phase 1, with the scene/ECS). It never makes GL
  calls; it hands the render thread a snapshot to draw.
- **Audio thread:** one dedicated thread, decided in Phase 4.
  Audio is not decoded or mixed on the main thread.
- **Decoding** (textures, audio, meshes) happens off the main
  thread; the main thread only uploads already-decoded data.
- **Allocation rule:** no allocation in the hot loop — no
  per-frame `new` in render/physics/particle inner loops.
  Pooled / struct-of-arrays data where the chapters specify it.
  GC stutter is a Phase 13 profiling item, not a surprise.
- **JPMS vs classpath:** classpath. No `module-info.java` in
  Phase 0. `jlink` packaging is deferred to Phase 14
  (publishing), when the module list below becomes the `jlink`
  module list. Adding JPMS now would tax every phase for a
  benefit that only arrives at packaging time.
- **LWJGL modules** (verified from `build.gradle`, the source of
  truth): `lwjgl`, `lwjgl-glfw`, `lwjgl-opengl`, each with
  natives for Windows, Linux and macOS. `lwjgl-openal` and
  `lwjgl-stb` are named in the plan but are not dependencies yet
  (audio is Phase 4, STB texture loading comes with the texture
  work); they are added by the phase that first uses them, with
  this ADR updated.

## Consequences

- Any code that calls GL from a non-main thread is a bug.
- The fixed-timestep simulation and the render interpolation
  (Phase 8) are designed against this model; changing the model
  later means re-deciding, by ADR.

## Alternatives rejected

- One thread for everything, forever: simple today, but it
  cannot hold 60 fps once physics, audio and decoding arrive.
  Rejected as the long-term model; kept as the Phase 0 reality.
- JPMS now: rejected (see above); revisit at Phase 14.
- Multithreaded physics solver in Phase 8: deferred to Phase 13
  and must preserve determinism or it does not ship (plan
  Chapter 09).
