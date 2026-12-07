# ADR 0011 — Phase 4 audio: OpenAL mixer, 3D sound, music, buses, settings

Status: accepted (Issue 14, GitHub #19). Implemented on branch
`feature/issue-14-audio` from `main` 22a84d3.

## Context

Issue 14 implements Chapter 05: 3D positional sound, streamed
music with cross-fades, a five-bus mixer, and audio settings.
The plan is Chapter 05 §§5.2–5.10 and the Issue 14 section of
`docs/ACTION_PLAN.md`. No OpenAL spike was needed — OpenAL is
bundled with LWJGL — so the only audio decision in Issue 05's
module list was which LWJGL modules to declare.

## Decision

- **LWJGL modules: `lwjgl-openal` and `lwjgl-stb`** (plus natives
  for Windows, Linux and macOS), added to `build.gradle` in this
  issue — they were not in Issue 05's module list. OpenAL is the
  device/mixer path; STB Vorbis is the OGG decoder. No new
  dependency beyond LWJGL.
- **EFX through LWJGL's `EXTEfx`, not `EFX10`.** There is no
  `EFX10` class in LWJGL 3.4.1, and no `EFXUtil` — EFX support
  is read from `ALCCapabilities.ALC_EXT_EFX` after the context
  is created. Reverb presets use only the standard EFX reverb
  properties (density, diffusion, gain, gainHf, decay time,
  decay HfRatio, reflections, late reverb, air absorption, room
  rolloff, decay HfLimit). Echo, modulation and HF/LF reference
  belong to the EAX reverb, not the standard EFX reverb, and are
  not in the binding — they are not part of a preset.
- **One dedicated audio thread; decode off the main thread.**
  `AudioManager` owns the thread and a command queue; the game
  thread only enqueues. The AL context is created and made
  current on that thread. Tests use `createForTest` (no thread;
  `flush()` runs commands synchronously).
- **Bus fades are linear in time and land in 50 ms.** The first
  draft faded exponentially (`current += (target - current) *
  dt / 0.05`), which approaches the target but never arrives —
  a slider drag that never quite reaches its volume is a bug,
  not a fade. The mixer now records where a fade started and
  interpolates linearly, landing exactly on the new target 50 ms
  after it changed. Voice cross-fades were already linear.
- **The music streamer uses the voice's source, not its own.**
  The first draft created a second backend source inside
  `MusicStreamer`, so the manager's gains, fades and ducking
  landed on an unused source while the music played at full
  volume past the mixer. The streamer now takes the voice's
  source handle, and `close()` releases only the queued buffers
  and the stream — the manager deletes the source.
- **One-shot completion is measured by elapsed clip time, not
  by the backend's playing flag.** The null backend never
  advances playback, and a real backend can stall — the clip
  length is the honest measure of a finished one-shot.
- **Loop points default to the whole file (0 / end).** The plan
  says a music clip has loop points; it does not say where they
  are stored. No per-clip override exists in Phase 4 — a
  follow-up (Vorbis comment or sidecar file) can add one. The
  seek itself is tested sample-exact on a generated clip.
- **Test-sound buttons live in the details panel, not in a
  settings menu.** Chapter 05 §5.8 says the settings-menu
  controls (sliders, Test sound buttons) are built in Phase 7
  (Chapter 08), while the Issue 14 scope lists "Test-sound
  buttons (named reference clip)". The resolution: the manager
  has `playTestSound(bus)` and the named reference clip
  (`audio/sfx/test-tone.wav`, 440 Hz, 0.5 s), and the editor's
  AudioSource section has "Play clip" and "Test sound" buttons.
  The on-screen settings menu stays Phase 7.
- **The 32-source limit is a design decision** (no OpenAL Soft
  default asserted), as the plan states. Stealing takes the
  quietest, then the farthest, non-looping voice; MUSIC/VOICE
  and the only instance of a clip are never stolen.
- **Occlusion is reserved, not implemented.** `AudioSource`
  carries an `occlusion` field (0 = fully audible) for the
  physics system in Chapter 09; the mixer ignores it until
  then, as the plan states.

## Consequences

- `Main` and `EditorApp` both start an `AudioManager` and add
  an `AudioSystem` (order 1, after the transform system) to the
  scheduler. The listener follows the main camera (or
  `PlayerStart`, or a standing default). The editor is silent
  while editing; Play starts the scene's `playOnAwake` sources
  and applies the scene's reverb preset; Stop silences them;
  Pause pauses the audio too.
- A machine with no audio device plays silently: the OpenAL
  open fails, the manager falls back to the null backend with
  a WARN, and nothing crashes. The same fallback covers
  headless CI.
- All *Lantern Hall* soundscape clips in `assets/audio/` are
  synthesised placeholders (see `docs/audio.md`). A listening
  check on a real machine still has to confirm the balance —
  the plan's verification step 3 — and real recordings replace
  the placeholders before the game ships.
- The plan's "listen" verification step was not performed in
  the sandbox (no speakers, no listening). It is recorded as
  not done, not claimed.

## Notes

- ADR 0010 is taken twice (`0010-play-mode.md` and
  `0010-threading-allocation.md`); this ADR takes the next
  free number, 0011. The duplicate is not renamed here.
- `AudioClip.durationSeconds()` and `loopEndFrames()` are
  PCM-based for loaded clips and use the loop span for
  streamed clips, which hold no PCM — a streamed clip
  previously reported a duration of 0 s.
