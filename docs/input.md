# Input (Chapter 06, Phase 5, Issue 15)

The game reads input as **actions, not keys**. `InputManager`
(`src/main/java/input/InputManager.java`) owns the frame:
GLFW callbacks append raw events to a queue, `update(dt)`
drains it once per frame, and every consumer reads the
resulting snapshot. `wasPressed` / `wasReleased` are true
for exactly one frame — including a press+release of the
same key within one frame, which is latched, never lost
(Chapter 06 §6.7a, covered by `InputManagerTest`).

## Actions and bindings

`ActionMap` maps an `InputAction` (Move Forward/Back/Left/
Right, Look, Jump, Interact, Sprint, Pause, Toggle
Flashlight) to its bindings. `InputBinding` is a sealed
interface: key, mouse button, mouse axis, gamepad button,
gamepad axis, gamepad hat. The default map is
`config/default-bindings.json` (WASD + mouse, Space to
jump, E to interact, Shift to sprint, Esc/P to pause, F
for the flashlight, standard gamepad mapping on top).

Bindings use **physical keys, not characters** (the GLFW
key code, not the typed character), so an AZERTY layout
binds the key in the WASD position, not the letter W
(Chapter 06 §6.7). The key names shown in the UI come from
`KeyNameProviders`: the GLFW table, or the QWERTY table
the tests use.

## Dead zones, curves, calibration

- Sticks: radial dead zone, default **0.15**, range 0–0.50;
  triggers: axial dead zone, default 0.10. Inside the dead
  zone the value is 0; above it the value is rescaled to
  0–1 across the remaining range.
- Response curves: linear, power 1.5, power 0.8
  (`ResponseCurve`), applied after the dead zone.
- Per-device calibration (`config/input-calibration.json`,
  keyed by joystick GUID): a 3-second run sampling both
  sticks in a full circle records the rest offset and the
  max deflection per axis. The rest offset is subtracted
  before the dead zone, so a stick that rests at 0.12 no
  longer drifts (the injected-offset test proves it);
  the max deflection rescales a worn stick's shortened
  throw back to full range. A heavily worn stick (rest
  offset above 0.20) is reported in the calibration status.
- Mouse: sensitivity 0.1–5.0 (default 1.0), invert-Y.

Settings live in `config/user-settings.json` under
`"input"` (`InputSettingsStore`, mirroring the audio
settings store): mouse sensitivity, invert-Y, dead zones,
response curve, sprint toggle, active profile. A corrupt
file loads the defaults with a WARN, never a crash.

## Remapping and profiles

The editor's **Controls panel** (toolbar → Controls,
`editor/ControlsPanel.java`, on the ui-minimal toolkit)
lists every action with its bindings. Click **Rebind** and
press a key, mouse button, gamepad button, or move the
mouse / right stick (for Look) — the capture reads the
manager's raw pressed sets, so any input counts. Escape
cancels and is never bindable.

A binding already used by another action opens the
conflict dialog: **Swap** exchanges the two bindings,
**Replace** takes the binding and leaves the other action
unbound (shown in red), **Cancel** keeps everything.

Profiles are files in `config/input-profiles/*.json`
(`ProfileStore`). **Default** and **Accessible** ship
(Accessible: dead zone 0.25, sensitivity 0.6, sprint as a
toggle, Interact on gamepad B). Custom profiles are the
same files. **Left-handed is a saved remap, not a
profile** (EP §6.6): `left-handed.json` is bindings-only
and loads over the Default settings. Switching profiles
applies immediately and persists the active profile name.

## Focus, capture, hot-plug, rumble

- Losing focus releases every held key at the source (a
  key held during Alt-Tab is never stuck down on return)
  and auto-pauses the game; gaining focus resumes only a
  focus-loss pause, never a deliberate one. The Pause
  action (Esc / gamepad Start) pauses and resumes.
- While playing, the cursor is captured for mouse look
  (released on Pause / Stop); while editing it is free.
- A gamepad connect/disconnect raises a toast ("Controller
  connected: …", "Controller disconnected — keyboard
  active"). Unplugging mid-game falls back to the
  keyboard without a crash (`InputManagerTest` proves it
  with a fake source; no physical gamepad exists in the
  sandbox, so the real plug/unplug is untested).
- Rumble is the one-call API `rumble(strength, seconds)`
  (`InputManager.rumble`). LWJGL 3.4.1's GLFW binding has
  no rumble entry point, so the real source WARNS once and
  no-ops; the fake source records the call for tests.
  A real rumble needs a newer LWJGL or a native call —
  see ADR 0012.

## The player controller

`PlayerController` is the Chapter 06 flat-floor walker:
walk 4 m/s, sprint 7 m/s, jump 5 m/s, gravity 12 m/s²,
coyote time 0.1 s, pitch clamped to ±89°, step events
every 1.6 m. It attaches to the scene's main camera (or
first camera, or the `PlayerStart` marker), spawns at its
pose, and writes the pose back into the drive entity's
transform each frame — the transform system then moves
the game camera. `Main` and the editor's Play mode both
drive it; a scene it cannot attach to renders from the
fixed game camera. `FootstepPlayer` turns the step events
into footstep clips (see `docs/audio.md`).

## What is still open

- No physical gamepad has ever been plugged in here:
  the real hot-plug, the real stick feel and the real
  rumble are untested (ADR 0012).
- Gamepad buttons are polled, not callback-driven, so a
  sub-frame gamepad tap can be missed (a GLFW limitation,
  ADR 0012).
- The full settings-menu Controls tab is Phase 7
  (Chapter 08); this panel is the Phase 5 remapping UI.
- The PlayStation-style button mapping table is
  documented in the implementation, not shipped as a
  separate table (out of scope for this issue).
