# Audio assets — Lantern Hall soundscape (Phase 4, Issue 14)

Every clip in this directory is a **generated placeholder**, synthesised
by `generate-placeholders.py` in this directory (sines, noise bursts,
arpeggios; the OGGs are encoded from the WAVs with
`ffmpeg -c:a libvorbis -q:a 4`) so the soundscape can be exercised end
to end. They are not final game audio: a human listening check on a real
machine still has to confirm the balance, and real recordings/samples
replace these before the game ships (see `docs/audio.md`, "What is still
a placeholder").

## Soundscape table (Chapter 05 §5.9)

| Sound | Clip | Bus |
|---|---|---|
| Footsteps | `sfx/footstep-01..04.wav` (random pick, pitch ±10%) | SFX |
| Lantern hum | `ambient/lantern-hum.ogg` (loop) | AMBIENT |
| Door creak | `sfx/door-creak.wav` | SFX |
| Shadow patrol | `ambient/shadow-drone.ogg` (loop, low) | AMBIENT |
| Menu music | `music/menu-theme.ogg` (loop, streamed) | MUSIC |
| Game music | `music/game-theme.ogg` (loop, streamed) | MUSIC |
| Win sting | `sfx/win-sting.wav` | SFX |
| Collect chime | `sfx/collect-chime.wav` | SFX |

The reference clip for the settings "Test sound" buttons (§5.8) is
`sfx/test-tone.wav` (440 Hz sine, 0.5 s).

## Playlists

`playlists/menu.json` shuffles the two themes; `playlists/game.json`
plays the game theme in order. Format:
`{"name": "...", "clips": ["audio/music/....ogg"], "shuffle": false,
"gapSeconds": 0}` — see `Playlist.load`.
