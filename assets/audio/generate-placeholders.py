"""Generates the Phase 4 placeholder audio assets for Lantern Hall.

Every clip is synthesised here (sines, noise bursts, arpeggios) —
they are placeholders so the soundscape can be exercised end to
end, not final game audio. A human listening check on a real
machine still has to confirm the balance (see docs/audio.md).
Loop clips use an integer number of cycles (hum, drone) or a
breathing envelope that is silent at both ends (music themes),
so the loop point does not click.
"""
import math
import os
import random
import struct
import wave

RATE = 44100
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)))


def write_wav(path, samples):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with wave.open(path, "wb") as f:
        f.setnchannels(1)
        f.setsampwidth(2)
        f.setframerate(RATE)
        f.writeframes(b"".join(struct.pack("<h", max(-32767, min(32767, int(s * 32767)))) for s in samples))
    print(f"wrote {path} ({len(samples) / RATE:.2f}s)")


def sine(freq, seconds, amp=0.5, phase=0.0):
    return [amp * math.sin(2 * math.pi * freq * t / RATE + phase) for t in range(int(seconds * RATE))]


def mix(*tracks):
    n = max(len(t) for t in tracks)
    out = [0.0] * n
    for t in tracks:
        for i, s in enumerate(t):
            out[i] += s
    return [max(-0.95, min(0.95, s)) for s in out]


def envelope(samples, attack=0.01, release=0.05):
    n = len(samples)
    a = max(1, int(attack * RATE))
    r = max(1, int(release * RATE))
    out = []
    for i, s in enumerate(samples):
        g = 1.0
        if i < a:
            g = i / a
        elif i >= n - r:
            g = max(0.0, (n - i) / r)
        out.append(s * g)
    return out


def noise_burst(seconds, amp=0.5, seed=1, decay=30.0):
    rnd = random.Random(seed)
    out = []
    last = 0.0
    for i in range(int(seconds * RATE)):
        # Brown-ish noise: a leaky integrator over white noise, so it thumps rather than hisses.
        white = rnd.uniform(-1, 1)
        last = 0.92 * last + 0.08 * white
        t = i / RATE
        out.append(amp * last * math.exp(-decay * t))
    return out


# --- reference clip (§5.8): 440 Hz sine, 0.5 s ---------------------------------
write_wav(f"{OUT}/sfx/test-tone.wav", envelope(sine(440, 0.5, 0.5), 0.01, 0.1))

# --- footsteps (§5.9): four short thumps, 0.18 s each, different character -----
for i, (seed, decay, amp) in enumerate([(1, 45.0, 0.5), (2, 38.0, 0.45), (3, 52.0, 0.55), (4, 42.0, 0.48)], start=1):
    write_wav(f"{OUT}/sfx/footstep-0{i}.wav", noise_burst(0.18, amp, seed, decay))

# --- door creak (§5.9): 0.9 s rising sweep with vibrato -------------------------
creak = []
for i in range(int(0.9 * RATE)):
    t = i / RATE
    freq = 300 + 220 * t + 18 * math.sin(2 * math.pi * 7 * t)
    creak.append(0.35 * math.sin(2 * math.pi * freq * t) * math.sin(math.pi * t / 0.9))
write_wav(f"{OUT}/sfx/door-creak.wav", creak)

# --- win sting (§5.9): C-E-G-C arpeggio, 1.2 s ----------------------------------
sting = [0.0] * int(1.2 * RATE)
for j, freq in enumerate([523.25, 659.25, 783.99, 1046.5]):
    note = envelope(sine(freq, 0.3, 0.4), 0.005, 0.15)
    start = int(j * 0.22 * RATE)
    for i, s in enumerate(note):
        if start + i < len(sting):
            sting[start + i] += s
write_wav(f"{OUT}/sfx/win-sting.wav", [max(-0.95, min(0.95, s)) for s in sting])

# --- collect chime (§5.9): E5 then B5, 0.6 s ------------------------------------
chime = [0.0] * int(0.6 * RATE)
for j, freq in enumerate([659.25, 987.77]):
    note = envelope(sine(freq, 0.3, 0.45), 0.005, 0.2)
    start = int(j * 0.25 * RATE)
    for i, s in enumerate(note):
        if start + i < len(chime):
            chime[start + i] += s
write_wav(f"{OUT}/sfx/collect-chime.wav", [max(-0.95, min(0.95, s)) for s in chime])

# --- lantern hum (§5.9): 2 s loop, 120 + 240 Hz, integer cycles -----------------
hum = mix(sine(120, 2.0, 0.3), sine(240, 2.0, 0.12))
write_wav(f"{OUT}/ambient/lantern-hum.wav", hum)

# --- shadow drone (§5.9): 4 s loop, 55 + 82.5 Hz, integer cycles ----------------
drone = mix(sine(55, 4.0, 0.35), sine(82.5, 4.0, 0.18), sine(110, 4.0, 0.06))
write_wav(f"{OUT}/ambient/shadow-drone.wav", drone)

# --- music themes (§5.9): 8 s, breathing envelope (silent at both ends) ---------
def pad(freqs, seconds, amp=0.25):
    track = mix(*[sine(f, seconds, amp / len(freqs)) for f in freqs])
    n = len(track)
    out = []
    for i, s in enumerate(track):
        # Fade in over the first second, out over the last second: the loop point is silent.
        g = min(1.0, i / RATE, (n - i) / RATE)
        out.append(s * g)
    return out


write_wav(f"{OUT}/music/menu-theme.wav", pad([110.0, 165.0, 220.0, 277.5], 8.0))
write_wav(f"{OUT}/music/game-theme.wav", pad([110.0, 130.81, 164.81, 220.0], 8.0))
print("done")

# --- OGG: the loops and the music stream as OGG (WAV intermediates removed) -----
import shutil
import subprocess

for stem in ["ambient/lantern-hum", "ambient/shadow-drone",
             "music/menu-theme", "music/game-theme"]:
    wav = f"{OUT}/{stem}.wav"
    ogg = f"{OUT}/{stem}.ogg"
    if shutil.which("ffmpeg") is None:
        print(f"ffmpeg not found; leaving {wav} (encode it to {ogg} by hand)")
        continue
    subprocess.run(["ffmpeg", "-y", "-v", "error", "-i", wav,
                    "-c:a", "libvorbis", "-q:a", "4", ogg], check=True)
    os.remove(wav)
    print(f"encoded {ogg}")
