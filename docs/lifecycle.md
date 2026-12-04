# Lifecycle

What is created, in what order, what is destroyed, in what order,
and what happens if creation fails halfway. This is the audit of
`Main`, `RenderManager`, `Renderer`, `Loader` and `ShaderManager`
(Chapter 01 §1.2.5).

## Normal startup (`Main.main`)

1. `Config.loadDefault()` reads `config/engine.json`, then
   `config/user-settings.json` (user wins; missing or corrupt
   files fall back to defaults with a WARN — never a crash).
   On first run the user file is generated with the effective
   settings. The configured log level is applied.
2. Startup is logged: Java version, LWJGL version, window size
   and vsync.
3. `RenderManager.createDisplay(config)` — GLFW init, window
   hints (OpenGL 3.2, core profile, forward compatible), window
   creation, context current, vsync, window shown, GL
   capabilities created, viewport set. OpenGL version, vendor
   and renderer are logged.
4. `Loader.createModel(positions)` — one VAO and one VBO are
   created and registered with `GpuResourceTracker`.
5. The loop runs: clear screen, draw (the shader program is
   created lazily on the first draw by `ShaderManager` and
   registered with the tracker), swap buffers, poll events.

## Normal shutdown

1. `Loader.cleanMemory()` — deletes every VAO and VBO, unregisters
   each from the tracker, clears the lists.
2. `Renderer.cleanUp()` → `ShaderManager.cleanUp()` — deletes every
   shader program, unregisters each from the tracker.
3. `RenderManager.closeDisplay()` — destroys the window, resets
   the window handle, terminates GLFW.
4. Shutdown is logged: frames rendered, elapsed time, then
   `GpuResourceTracker.reportLeaks()` — `INFO` with zero leaks on
   a clean exit, `WARN` naming each leaked resource otherwise.

## If creation fails halfway

- GLFW init fails: `createDisplay` throws `IllegalStateException`
  before any window exists; the JVM exits non-zero with the
  exception. Nothing is left to clean up.
- Window creation fails: GLFW is terminated and a
  `RuntimeException` is thrown, same as above.
- Shader compile fails: `ShaderProgram` throws
  `IllegalStateException` naming the shader and its info log.
  The partially created program is **not** deleted in that path
  (the program id was registered with the tracker, so the leak is
  visible in the log if the process survives), and the window is
  **not** destroyed by the shader code — the exception propagates
  out of `Main.main` and the JVM exits. This is a known gap, not
  a silent success: a failed shader is a startup failure, and
  the process does not pretend otherwise. A later phase that
  reloads shaders at runtime must delete the partial program
  and keep the window alive; Phase 0 does not.
- Config corrupt: not a failure — defaults apply with a WARN
  (see `core.Config`).

## Out of scope for the tracker

A run killed mid-loop (SIGKILL, power loss, debugger stop) is
not tracked: the OS reclaims the GL context, and no leak report
is produced. That is documented here, not silently claimed as
clean. Only a normal exit through the shutdown path above can
log "0 leaked GPU resources".
