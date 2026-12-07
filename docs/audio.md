# Audio (Phase 4, Issue 14)

3D positional sound, streamed music, and a five-bus mixer,
through OpenAL via LWJGL (Chapter 05). The plan is Chapter 05
§§5.2–5.10; the decisions are ADR 0011.

## Architecture

```
Main / EditorApp
  └─ AudioManager (one dedicated audio thread, command queue)
       ├─ AudioMixer (buses, fades, ducking, 32-source budget)
       ├─ AudioClipLoader → WavDecoder / OggDecoder / PcmResampler
       ├─ MusicStreamer (OGG, double-buffered, 4096-frame chunks)
       ├─ AudioBackend ── OpenAlAudioBackend (real device)
       │               └─ NullAudioBackend (no device / tests)
       └─ AudioSettingsStore (debounced 500 ms write-through)
scene
  └─ AudioSystem (scene system, order 1, after transforms)
       └─ AudioSource components + the listener (main camera)
```

The game thread never calls OpenAL: it enqueues commands, and
the audio thread runs them. Decoding happens on the audio
thread (load) or in the streamer (music), never on the main
thread. Tests use `AudioManager.createForTest` with the null
backend and `flush()` — no sound card, deterministic.

## Buses

MASTER / MUSIC / SFX / AMBIENT / VOICE, in a hierarchy:
effective volume = MASTER × bus × source × attenuation.
A slider is squared on the way to a linear gain (50% → 0.25).
Bus volume changes fade linearly over 50 ms. While a VOICE
clip plays, MUSIC ducks to 60%, releasing over 0.5 s after
the voice ends. Mute is separate from volume 0 — unmuting
restores the volumes. At most 32 simultaneous sources; the
33rd steals the quietest, then the farthest, non-looping
voice. MUSIC, VOICE and the only instance of a clip are never
stolen.

## 3D sound

Inverse-distance clamped (`AL_INVERSE_DISTANCE_CLAMPED`):
full gain inside `minDistance`, falling as
`min / (min + rolloff × (distance − min))` beyond it, silent
at and beyond `maxDistance` — and a source beyond its max
distance is not even started, saving voices. Doppler is
configurable (`audio.doppler`, default on; 0.0 disables it).
The listener follows the main camera each frame (position,
forward, up from its world matrix); velocity is zero until
input moves the camera in Chapter 06 (Issue 15). With no
camera the listener falls back to the `PlayerStart` marker,
then to a standing default at (0, 1.6, 0) facing −Z.

EFX reverb is one preset per scene, in the scene file:
`"audio": { "reverbPreset": "hall" }` — `hall`, `corridor`,
`outdoor` or `none` (the default). An unknown name falls
back to `none` with a WARN. If the driver has no EFX, reverb
is disabled with a WARN once. Music is mixed dry (it skips
the reverb send); everything else is sent to the slot.

## Music

OGG Vorbis, streamed in 4096-frame chunks, double-buffered —
a 3-minute track never sits fully in memory. Short clips
(≤ 5 s or ≤ 1 MB decoded) are fully loaded instead. Loop
points default to the whole file (0 / end); the streamer
seeks sample-accurately to the loop start when the playhead
passes the loop end, and the seek is tested sample-exact.
`playMusic(clip, fade)` cross-fades from the current track
(default 1.5 s; menu → game 2.0 s, game → win 1.0 s); a fade
of 0 starts immediately. Playlists are data in
`assets/audio/playlists/*.json`
(`{"name", "clips": [...], "shuffle", "gapSeconds"}`) — the
menu playlist shuffles, the game playlist is ordered.

## Formats

WAV (PCM 8/16-bit, mono/stereo, any sample rate — resampled
to the device rate on load) and OGG Vorbis (STB Vorbis, already
in LWJGL). MP3 is not supported in Phase 4. A stereo clip
used as a 3D positional source is downmixed to mono with a
WARN — OpenAL positional audio requires mono. A corrupt clip,
an unknown format, a zero duration or a zero sample rate is
a named failure (`AudioLoadException`): silence + WARN, never
a crash.

## Scene format

An `AudioSource` component, per entity:

```json
"AudioSource": {
  "clip": "audio/ambient/lantern-hum.ogg",
  "volume": 0.8, "pitch": 1.0, "loop": true, "spatial": true,
  "playOnAwake": true,
  "minDistance": 1.0, "maxDistance": 12.0, "rolloff": 1.0,
  "bus": "AMBIENT", "occlusion": 0.0
}
```

`occlusion` is reserved for physics (Chapter 09) and ignored
for now. `playOnAwake` sources start when Play starts; a
one-shot plays once, a loop restarts if the budget steals it.
The scene's reverb preset lives in the top-level `"audio"`
block. The editor's details panel edits every field (clip
picker, volume/pitch/distances, bus dropdown, loop/spatial/
playOnAwake checkboxes) and has "Play clip" and "Test sound"
preview buttons — previews only, no undo entry, no Play mode
needed. The on-screen settings menu (sliders, Test sound
buttons) is Phase 7, per §5.8.

## Settings

In `config/engine.json` (defaults) and
`config/user-settings.json` (the player's values), under
`"audio"`: `master` 0.8, `music` 0.7, `sfx` 0.9, `ambient`
0.7, `voice` 1.0, `muted` false, `doppler` true. Changes are
written through, debounced 500 ms, preserving every other
key in the user file. The reference clip for "Test sound" is
`audio/sfx/test-tone.wav` (440 Hz sine, 0.5 s).

## The Lantern Hall soundscape

`assets/scenes/lantern-hall-audio.scene.json` is the
worked example from §5.9: three lanterns humming
(`lantern-hum.ogg`, AMBIENT, spatial, 1 m / 12 m), a door
with its creak (`door-creak.wav`, one-shot, not
playOnAwake), a patrolling shadow droning
(`shadow-drone.ogg`, AMBIENT, spatial, 20 m), a main camera
and a `PlayerStart`, under the `hall` reverb preset. The
full table is in `assets/audio/README.md`; the clips are
listed below.

| Sound | Clip | Bus |
|---|---|---|
| Footsteps | `sfx/footstep-01..04.wav` | SFX |
| Lantern hum | `ambient/lantern-hum.ogg` (loop) | AMBIENT |
| Door creak | `sfx/door-creak.wav` | SFX |
| Shadow patrol | `ambient/shadow-drone.ogg` (loop) | AMBIENT |
| Menu music | `music/menu-theme.ogg` (loop, streamed) | MUSIC |
| Game music | `music/game-theme.ogg` (loop, streamed) | MUSIC |
| Win sting | `sfx/win-sting.wav` | SFX |
| Collect chime | `sfx/collect-chime.wav` | SFX |

Footsteps are triggered by the player controller (Chapter
06, Issue 15): `PlayerController` fires a step event every
1.6 m walked, and `FootstepPlayer` (`audio/FootstepPlayer.java`)
plays a random pick from `sfx/footstep-01..04.wav` at pitch
0.9–1.1 on the SFX bus, spatialised at 1 m / 12 m. Both the
shipped game (`Main`) and the editor's Play mode wire the
step listener to the player. Likewise the collect chime's
rising pitch (1.0, 1.1, 1.25 per lantern) and the door creak
on open are triggered by gameplay that does not exist yet
(scripting, Chapter 10) — the scene wires the sources; the
triggers arrive with the systems that own them.

## What is still a placeholder

- **Every clip in `assets/audio/` is synthesised** (sines,
  noise bursts, arpeggios — see
  `assets/audio/generate-placeholders.py`, which regenerates
  them; the OGGs are encoded from the WAVs with
  `ffmpeg -c:a libvorbis -q:a 4`). They exist so the soundscape
  can be exercised end to end; replace them with real
  recordings before the game ships.
- **No listening check has happened.** The plan's
  verification step 3 ("Listen: cross-fade and ducking behave
  as specified") needs a real machine with speakers or
  headphones, which the sandbox does not have. It is not
  claimed as done.
- **Per-clip loop points do not exist yet.** Loop points
  default to the whole file; an intro-then-loop body needs a
  storage decision (Vorbis comment or sidecar) as a
  follow-up.
- **The settings menu is Phase 7.** Sliders and Test sound
  buttons on screen arrive with the UI system (Chapter 08).

## Tests

`./gradlew test --tests '*Audio*'` — unit (volume law, bus
hierarchy, distance curve, loop-point seek, playlist
ordering/shuffle, loader edge cases) and integration (the
manager with the null backend: cross-fades, playlists,
pause/resume, the 32-source budget, ducking, test sound,
reverb, no-device fallback; the audio system over a scene
with three spatial sources and a moving listener). The
headless run is also the no-audio-device check: the game
starts, plays silently, and logs a WARN.
