# ADR 0013 — Video settings: one source of truth, presets as summaries, benchmark per preset

## Status

Accepted (Issue 16, Phase 6).

## Context

Chapter 07 needs video settings the player can change
from a menu and the game remembers: resolution, display
mode, VSync, FPS cap, quality presets, anti-aliasing,
brightness, field of view, render scale, shadows, texture
quality, view distance, fog density. Two facts shaped the
implementation:

1. **The review finding: VSync was hardcoded on.**
   `DesktopGlBackend.createContext` called
   `glfwSwapInterval(1)` unconditionally, and the
   config-honouring code lived on the `RenderManager`
   path, which `Main` and `EditorApp` do not use — both
   create their window through `DesktopGlBackend`.
   `Config.vsync()` also read only the legacy top-level
   `"vsync"` key, not the video block.
2. **The plan contradicts itself in two small places.**
   §7.2's code sketch shows defaults of 1280×720 with a
   MEDIUM preset, while the §7.3 table says MEDIUM is
   1920×1080; and §7.9 says the benchmark "renders the
   reference scene at 1080p/MEDIUM and measures the
   average frame time" while its own selection rule
   ("if HIGH measures 15 ms, pick MEDIUM") needs a
   measurement per preset.

## Decision

- `VideoSettings` is the single source of truth, persisted
  in `config/user-settings.json` under `"video"` and
  applied through `apply(context, renderer)`. The FPS cap
  is the exception: it belongs to the frame loop
  (`FramePacer`), not the renderer.
- `Config.vsync()` reads `video.vsync` first and falls
  back to the legacy top-level key, so both the live
  window path and the legacy `RenderManager` path honour
  the setting. `DesktopGlBackend.createContext` takes the
  VSync value, and `Context.setVsync` changes it live.
  The window-mode switch goes through
  `Context.setWindowMode` (int constants on the
  interface), because no code outside a backend may call
  GLFW directly (ADR 0006) and `core.render` must not
  depend on the `video` package.
- **The computed preset does not compare the resolution.**
  With the §7.2 defaults (1280×720, MEDIUM), comparing
  the resolution would make a fresh install read CUSTOM.
  The resolution is also a property of the monitor and
  the window, not of quality. Presets still *set* the
  resolution when applied.
- **Resolution out of range falls back to the default**
  (§7.10: width −400 → default with WARN), not to the
  minimum. A typo must not produce a 320-pixel window.
  Other numeric fields clamp (§7.6: fpsCap 999 → 144,
  brightness 5.0 → 1.5).
- **The benchmark measures each preset.** The 3-second
  budget is split across LOW/MEDIUM/HIGH/ULTRA (750 ms
  each) and the choice is the highest preset under
  16.6 ms, stepped down one preset as the safety margin.
  The §7.9 "at 1080p/MEDIUM" phrase is read as the
  starting point; the selection rule is what the code
  implements. A preset that cannot render on the hardware
  is skipped, not fatal.
- **MSAA is clamped to the device limit, with a WARN,
  instead of throwing.** ULTRA asks for 8×; llvmpipe
  caps at 4×, and the old code threw
  `IllegalArgumentException` — the game would have
  crashed the moment a player picked ULTRA on such
  hardware. The clamp is in `DesktopGlBackend`
  (the only backend that enforces a sample limit); the
  post-processor keeps tracking the *requested* samples,
  so the clamped target is not recreated every frame.
- **Texture quality FULL and ANISOTROPY_8X currently
  render identically.** The engine already applied 8×
  anisotropy to every upload, so FULL (anisotropy 8) and
  ULTRA's 8× coincide; the distinction is kept in the
  setting for the preset table and for future
  hardware-specific caps. HALF is real: LOD bias +1.0
  (one mip coarser) and anisotropy 1×.
- **The shadow map size is a cap, not a per-light
  setting.** Lights keep their authored size; the video
  setting only ever shrinks it. All shipped scenes use
  1024, so the MEDIUM cap changes nothing today.
- **The 15-second revert is persistence + countdown,
  not pixels.** `DisplayModeChangeSession` owns the
  backup, the unconfirmed flag and the countdown; the
  dialog rendering is Phase 7 UI. The unconfirmed flag
  is a top-level key in the user file, not a video
  value, so it never pollutes the settings model.
- **The Video tab UI is Phase 7.** §7.7's interim note
  is explicit: in Phase 6 the values exist in JSON and
  apply; the tab itself is Issue 17's acceptance.

## Consequences

- The weak-laptop story (§7.8) and the 15-second revert
  dialog remain manual tests on real hardware; the
  automated tests cover the preset table, persistence,
  corruption, the countdown (fake clock) and the
  benchmark selection rule, plus rendering the reference
  scene at LOW and MEDIUM on llvmpipe.
- The first-run benchmark renders the reference scene at
  each preset, which resizes the window four times in
  three seconds on a first run. That is visible, and it
  is what "measures each preset" costs; the Phase 7
  first-run dialog will explain it.
- `VideoSettings.apply` calls `setWindowMode` even for
  the startup apply. `GlContext` tracks its current mode
  and no-ops a same-mode apply (resizing a windowed
  window in place), so a startup apply never moves the
  window to a remembered position it never had.
