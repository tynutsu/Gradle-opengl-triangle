# ADR 0012 — Input: GLFW callbacks, no rumble, polled gamepad buttons

## Status

Accepted (Issue 15, Phase 5).

## Context

Chapter 06 needs keyboard/mouse and standard-gamepad input
as actions, with remapping, dead zones, per-device
calibration and profiles. The windowing backend is GLFW
through LWJGL 3.4.1 (Issue 05). Two GLFW facts shaped the
implementation:

1. **LWJGL 3.4.1's GLFW binding has no rumble API.**
   `glfwSetJoystickRumble` does not exist in the binding
   (checked with `javap`); `glfwGetGamepadState` and the
   standard gamepad mapping do exist.
2. **Gamepad buttons are polled, not callback-driven.**
   GLFW has no button callback; the state is read once per
   frame with `glfwGetGamepadState`.

## Decision

- `InputManager` drains GLFW key/mouse-button/scroll/
  joystick/focus callbacks through a queue, once per
  frame. Press+release within one frame is latched
  (§6.7a), so no edge is lost.
- The one-call rumble API exists — `rumble(strength,
  seconds)` — but the real source WARNS once and no-ops.
  The fake source records the call, so the API is tested
  even though the hardware path is not. A real rumble
  needs a newer LWJGL (one that binds
  `glfwSetJoystickRumble`) or a native call; that is a
  follow-up, not this issue.
- A sub-frame gamepad tap (press+release between two
  polls) can be missed, because buttons are polled. This
  is a GLFW limitation, recorded here rather than worked
  around: no polling rate the engine can choose removes
  it, and the actions that matter (jump, interact, pause)
  are also on the keyboard, where the callback queue
  catches them.
- The editor and the game share one setup
  (`InputSetup`): default bindings, active profile,
  calibrations. The editor's `GlfwInputPoller` and the
  input source both set a scroll callback on the same
  window, so the source is created first and the poller
  second — the poller's callback wins, the editor's panels
  keep scrolling, and no gameplay action uses the wheel.
- Focus loss clears held keys at the source and
  auto-pauses; focus gain resumes only a focus-loss
  pause. The cursor is captured while playing, free
  while editing.

## Consequences

- No physical gamepad has been plugged into the sandbox:
  real hot-plug, real stick feel and real rumble are
  untested. The fake-source tests prove the logic
  (unplug falls back to the keyboard, the injected 0.12
  offset is cancelled by calibration, the rumble call is
  recorded).
- The next free ADR number is 0013. The missing ADRs for
  Issues 09/10/50 (noted in
  `docs/pre-merge-review-findings/2026-12-06-independent-review.md`)
  still need numbers after this one.
