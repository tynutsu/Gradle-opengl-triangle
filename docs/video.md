# Video settings (Chapter 07, Phase 6, Issue 16)

`VideoSettings` (`src/main/java/video/VideoSettings.java`)
is the single source of truth for everything visual. It
lives in `config/user-settings.json` under `"video"` and is
applied through `VideoSettings.apply(context, renderer)` —
VSync and the display mode go to the window, everything
else to the renderer. No system reads a video value from
anywhere else. The FPS cap is the one exception: it belongs
to the frame loop (`FramePacer`), which the caller owns.

## Values

| Setting | Default | Range / values |
|---|---|---|
| Resolution | 1280×720 | 320–7680 × 240–4320; out of range falls back to the default with a WARN (§7.10) |
| Display mode | WINDOWED | WINDOWED, FULLSCREEN, BORDERLESS |
| VSync | on | `glfwSwapInterval(1)` on, `0` off — honoured live, fixing the review finding that it was hardcoded on |
| FPS cap | 60 | 30, 60, 120, 144, 0 = unlimited (240 was cut) |
| MSAA | 0 (FXAA instead) | 0, 2, 4, 8; clamped to the device limit with a WARN (llvmpipe caps at 4×) |
| FXAA | on | off when MSAA > 0 — the two cannot both be on (§7.7) |
| Brightness | 1.0 | 0.5–1.5, the tone-mapping exposure |
| Field of view | 60° | 50–110°, applied live to the game camera only, never the editor camera |
| Render scale | 1.0 | 0.5–1.0; the scene renders at the fraction, then upscales to the window |
| Bloom | on | tone-mapping pass toggle |
| Shadows | on | off renders no shadow maps at all |
| Shadow map size | 1024 | 512–4096; a cap — a light's map is never larger than this |
| Texture quality | Full | Half (mip bias +1.0, anisotropy 1×), Full, Full + anisotropy 8× |
| View distance | 120 m | 10–1000 m; beyond it an entity neither draws nor casts a shadow |
| Fog density | 1.0 | 0.0–1.0; scales the scene fog, never mutates the scene |

## Presets

LOW / MEDIUM / HIGH / ULTRA set every value in the §7.3
table, including the resolution — switching HIGH→LOW
leaves nothing behind (the §7.10 test proves MSAA does not
stay at 4×). Changing any individual value afterwards
makes the preset read CUSTOM: the preset is a summary of
the values, computed from them, never stored separately.
One exception, recorded in ADR 0013: the computed preset
does not compare the resolution, because the §7.2 defaults
are 1280×720 with a MEDIUM preset and the resolution is
also a property of the monitor and the window.

## Display mode and the 15-second revert

Switching to FULLSCREEN is the one video change that can
black-screen the player, so it uses Apply + confirm
(§7.4): `DisplayModeChangeSession` writes the previous
settings to `config/user-settings.json.bak`, saves the new
settings marked unconfirmed, and counts down 15 seconds.
Confirm keeps the mode and deletes the backup; doing
nothing — or the game crashing — reverts, and the next
start restores the backup
(`VideoSettingsStore.recoverUnconfirmedDisplayMode`,
called by `Main` and `EditorApp` before the settings
load). All other video changes apply live. The dialog
itself is Phase 7 UI; the session owns the persistence and
the countdown, and its clock is injectable so the
countdown is unit-tested without waiting.

The resolution list comes from the monitor at startup
(`glfwGetVideoModes` via `Context.supportedVideoModes`),
sorted by pixel count with the native mode marked
recommended. Custom resolutions are possible in the JSON
file for advanced users; an invalid value falls back to
the previous valid one with a WARN.

## FPS cap and frame pacing

`FramePacer` (`src/main/java/video/FramePacer.java`) caps
the frame with a sleep + spin-wait at the end of the
frame: it sleeps most of the remaining time and spins the
last 2 ms. On Windows the sleep granularity is ~15.6 ms by
default without a timer-resolution request
(`timeBeginPeriod`), which this engine does not make — it
affects the whole OS — so the cap is accurate to about
±1 ms (logged once, §7.5). VSync and the cap are
independent: VSync on + cap 60 on a 60 Hz monitor is the
default; cap 0 (unlimited) is allowed but the UI warns
"Unlimited — GPU will run hot, fans will be loud".

When the frame time exceeds the cap for 30 consecutive
frames, the pacer offers the preset suggestion once per
session ("Performance is below target — try MEDIUM?"). The
toast itself is Phase 7 UI; until then the suggestion is a
WARN in the log.

## Persistence, migration, corruption

`VideoSettingsStore` (`src/main/java/video/VideoSettingsStore.java`)
mirrors the audio and input stores: the save merges into
the existing user file, preserving every other key, and
writes atomically (temp file + rename, §7.6). Validation
(§7.6): unknown keys are WARNed and ignored; out-of-range
values clamp with a WARN naming the key, the value and the
clamp; a value of the wrong type falls the whole `"video"`
section back to defaults with a WARN. The file carries
`"settingsVersion": 1`: a newer version loads what it
recognises and warns, never deleting the file; a missing
version is treated as 1, and the loader fills in new keys'
defaults when the engine adds a setting. A corrupt file
(truncated, or not JSON at all) starts with defaults and a
WARN — never a crash.

## First-run benchmark

On a first run (no user-settings file), `Main` runs the
benchmark (`src/main/java/video/VideoBenchmark.java`): it
renders the reference scene
(`assets/scenes/reference-pbr.scene.json`) at each preset
for a share of the 3-second budget, measures the average
frame time per preset, and picks the highest preset under
16.6 ms, stepped down one preset as the safety margin —
the menu scene is cheaper than a real level, and optimism
here is punished later (§7.9). The chosen preset is
logged and persisted, so the next start keeps it.
Auto-detection never runs again unless the user presses
"Re-detect" or deletes the settings file. If the benchmark
itself fails, the fallback is LOW + windowed 1280×720,
logged as an ERROR, and the game still starts. A preset
that cannot render on the hardware (8× MSAA on a 4×
device) is skipped, not fatal.

Note on §7.9's wording: it says the benchmark "renders
the reference scene at 1080p/MEDIUM and measures the
average frame time", but its own selection rule — "if HIGH
measures 15 ms, pick MEDIUM" — needs a measurement per
preset, so the 3 seconds are split across the four
presets. See ADR 0013.

## What is still manual

- **The weak-laptop story (§7.8)** — Mara on an
  integrated-GPU laptop, MEDIUM at 28 fps, LOW at 58 fps,
  settings persisting across restarts — is a manual test
  on real hardware, timed. The sandbox has no such
  machine; the automated tests cover the preset table,
  persistence, corruption and the benchmark selection
  rule, and the integration test renders the reference
  scene at LOW and MEDIUM on llvmpipe.
- **The 15-second revert dialog** — changing to
  fullscreen and doing nothing is a manual check; the
  session, the countdown and the crash recovery are
  unit-tested with a fake clock.
- **The Video tab UI (§7.7)** — the tab itself is a
  Phase 7 acceptance (Issue 17). In Phase 6 the values
  exist in JSON and apply; there is no settings screen
  yet.
