#!/usr/bin/env python3
"""Generate original melancholic background loops for Arcane Angler.

All music is procedurally composed and synthesized from scratch. The palette is
soft piano, distant pads, restrained strings, low bass, and subtle water-like
ambience. No existing melody or copyrighted recording is sampled.
"""
from __future__ import annotations

import math
import wave
from dataclasses import dataclass
from pathlib import Path

import numpy as np

SAMPLE_RATE = 22_050
MASTER = 0.76

NOTE_INDEX = {
    "C": 0, "C#": 1, "Db": 1, "D": 2, "D#": 3, "Eb": 3,
    "E": 4, "F": 5, "F#": 6, "Gb": 6, "G": 7, "G#": 8,
    "Ab": 8, "A": 9, "A#": 10, "Bb": 10, "B": 11,
}


def hz(note: str) -> float:
    name = note[:-1]
    octave = int(note[-1])
    midi = 12 * (octave + 1) + NOTE_INDEX[name]
    return 440.0 * 2.0 ** ((midi - 69) / 12.0)


def envelope(length: int, attack: float, decay: float, sustain: float, release: float) -> np.ndarray:
    env = np.full(length, sustain, dtype=np.float64)
    a = min(length, max(1, int(length * attack)))
    d = min(max(0, length - a), max(1, int(length * decay)))
    r = min(length, max(1, int(length * release)))
    env[:a] = np.linspace(0.0, 1.0, a, endpoint=False)
    if d > 0:
        env[a:a + d] = np.linspace(1.0, sustain, d, endpoint=False)
    env[-r:] *= np.linspace(1.0, 0.0, r)
    return env


def add_note(buf: np.ndarray, start: float, duration: float, frequency: float,
             amplitude: float, timbre: str) -> None:
    i0 = int(start * SAMPLE_RATE)
    n = min(len(buf) - i0, int(duration * SAMPLE_RATE))
    if n <= 1:
        return
    t = np.arange(n, dtype=np.float64) / SAMPLE_RATE
    phase = 2.0 * math.pi * frequency * t

    if timbre == "piano":
        sig = (np.sin(phase)
               + 0.42 * np.sin(phase * 2.0 + 0.12)
               + 0.17 * np.sin(phase * 3.0 + 0.25)
               + 0.08 * np.sin(phase * 5.0))
        decay = np.exp(-3.2 * t / max(duration, 0.02))
        env = envelope(n, 0.004, 0.08, 0.55, 0.26) * decay
    elif timbre == "felt":
        sig = (np.sin(phase) + 0.24 * np.sin(phase * 2.0)
               + 0.08 * np.sin(phase * 3.0))
        decay = np.exp(-2.5 * t / max(duration, 0.02))
        env = envelope(n, 0.012, 0.10, 0.62, 0.30) * decay
    elif timbre == "cello":
        vibrato = 0.006 * np.sin(2.0 * math.pi * 4.1 * t)
        sig = (np.sin(phase + vibrato)
               + 0.31 * np.sin(phase * 2.0)
               + 0.12 * np.sin(phase * 3.0))
        env = envelope(n, 0.12, 0.18, 0.78, 0.28)
    elif timbre == "strings":
        vibrato = 0.004 * np.sin(2.0 * math.pi * 4.8 * t)
        sig = (np.sin(phase + vibrato)
               + 0.20 * np.sin(phase * 2.0)
               + 0.06 * np.sin(phase * 3.0))
        env = envelope(n, 0.18, 0.16, 0.72, 0.32)
    elif timbre == "pad":
        drift = 0.003 * np.sin(2.0 * math.pi * 0.18 * t)
        sig = (np.sin(phase + drift)
               + 0.40 * np.sin(phase * 0.5 + 0.4)
               + 0.13 * np.sin(phase * 2.0))
        env = envelope(n, 0.24, 0.18, 0.70, 0.35)
    elif timbre == "bell":
        sig = (np.sin(phase)
               + 0.34 * np.sin(phase * 2.01)
               + 0.18 * np.sin(phase * 3.98))
        env = np.exp(-5.0 * t / max(duration, 0.02))
        env *= envelope(n, 0.003, 0.04, 0.52, 0.28)
    else:  # bass
        sig = np.sin(phase) + 0.18 * np.sin(phase * 2.0)
        env = envelope(n, 0.04, 0.10, 0.76, 0.30)

    buf[i0:i0 + n] += amplitude * sig * env


def add_soft_pulse(buf: np.ndarray, start: float, amp: float = 0.035) -> None:
    duration = 0.26
    i0 = int(start * SAMPLE_RATE)
    n = min(len(buf) - i0, int(duration * SAMPLE_RATE))
    if n <= 1:
        return
    t = np.arange(n, dtype=np.float64) / SAMPLE_RATE
    freq = 58.0 - 18.0 * np.minimum(1.0, t / duration)
    phase = 2.0 * math.pi * np.cumsum(freq) / SAMPLE_RATE
    buf[i0:i0 + n] += amp * np.sin(phase) * np.exp(-13.0 * t)


def add_air(buf: np.ndarray, rng: np.random.Generator, strength: float) -> None:
    noise = rng.standard_normal(len(buf))
    # Heavily smooth the noise so it feels like wind/water ambience, not hiss.
    kernel = np.ones(900, dtype=np.float64) / 900.0
    smooth = np.convolve(noise, kernel, mode="same")
    slow = 0.55 + 0.45 * np.sin(2.0 * math.pi * np.arange(len(buf)) / SAMPLE_RATE / 9.0)
    buf += strength * smooth * slow


def reverb(signal: np.ndarray, room: float) -> np.ndarray:
    out = signal.copy()
    taps = ((0.19, 0.17), (0.31, 0.11), (0.47, 0.075), (0.73, 0.045))
    for seconds, gain in taps:
        delay = int(seconds * SAMPLE_RATE)
        if delay < len(signal):
            out[delay:] += signal[:-delay] * gain * room
    return out


@dataclass(frozen=True)
class TrackSpec:
    filename: str
    bpm: int
    bars: int
    chords: tuple[tuple[str, ...], ...]
    bass_roots: tuple[str, ...]
    melody: tuple[str | None, ...]
    style: str
    seed: int


def compose(spec: TrackSpec) -> np.ndarray:
    rng = np.random.default_rng(spec.seed)
    beat = 60.0 / spec.bpm
    bar = beat * 4.0
    total = spec.bars * bar
    out = np.zeros(int(total * SAMPLE_RATE), dtype=np.float64)

    for bar_index in range(spec.bars):
        base = bar_index * bar
        chord = spec.chords[bar_index % len(spec.chords)]
        root = spec.bass_roots[bar_index % len(spec.bass_roots)]

        # Long pad and restrained low register provide the emotional bed.
        for note in chord:
            add_note(out, base, bar * 1.02, hz(note), 0.032, "pad")
        add_note(out, base, bar * 0.92, hz(root), 0.085, "bass")
        add_note(out, base + beat * 2.0, beat * 1.55, hz(root), 0.045, "cello")

        # Broken piano pattern. Deliberately leaves empty space between phrases.
        order = (0, 2, 1, 3, 2, 1, 0, 2)
        for step, chord_index in enumerate(order):
            if chord_index >= len(chord):
                continue
            if spec.style == "night" and step in (3, 7):
                continue
            start = base + step * beat * 0.5
            duration = beat * (0.82 if step % 2 == 0 else 0.68)
            timbre = "felt" if spec.style in {"river", "night", "sunset"} else "piano"
            add_note(out, start, duration, hz(chord[chord_index]), 0.052, timbre)

        # Extremely subtle heartbeat-like pulse; no cheerful drum groove.
        if spec.style not in {"night", "river"}:
            add_soft_pulse(out, base, 0.024)
            add_soft_pulse(out, base + beat * 2.0, 0.018)

    # Sparse melodic phrases in quarter notes.
    quarter = beat
    total_steps = spec.bars * 4
    sequence = spec.melody * max(1, math.ceil(total_steps / len(spec.melody)))
    for index, note in enumerate(sequence[:total_steps]):
        if note is None:
            continue
        start = index * quarter
        phrase_position = index % 8
        timbre = "strings" if phrase_position in (4, 5, 6) else "bell"
        amplitude = 0.050 if timbre == "strings" else 0.042
        duration = quarter * (1.65 if timbre == "strings" else 0.88)
        add_note(out, start, duration, hz(note), amplitude, timbre)

    ambience = {
        "menu": 0.026, "river": 0.032, "sunrise": 0.023,
        "day": 0.020, "sunset": 0.027, "night": 0.035, "shop": 0.018,
    }[spec.style]
    add_air(out, rng, ambience)
    out = reverb(out, 1.0 if spec.style != "night" else 1.18)

    # Circular crossfade for clean looping.
    fade = min(int(0.65 * SAMPLE_RATE), len(out) // 7)
    curve = np.linspace(0.0, 1.0, fade)
    start_copy = out[:fade].copy()
    end_copy = out[-fade:].copy()
    blend = end_copy * (1.0 - curve) + start_copy * curve
    out[:fade] = blend
    out[-fade:] = blend

    # Gentle limiter; retain dynamics and avoid harsh loudness.
    peak = max(1e-9, float(np.max(np.abs(out))))
    out = np.tanh(out * (1.12 / peak)) * MASTER
    return out


def write_wav(path: Path, signal: np.ndarray) -> None:
    pcm = np.int16(np.clip(signal, -1.0, 1.0) * 32767)
    with wave.open(str(path), "wb") as wav:
        wav.setnchannels(1)
        wav.setsampwidth(2)
        wav.setframerate(SAMPLE_RATE)
        wav.writeframes(pcm.tobytes())


TRACKS = (
    TrackSpec("harbor_afterglow.wav", 72, 12,
              (("A3", "C4", "E4", "G4"), ("F3", "A3", "C4", "E4"),
               ("C4", "E4", "G4", "B4"), ("G3", "B3", "D4", "F4")),
              ("A2", "F2", "C3", "G2"),
              ("E5", None, "C5", None, "B4", "C5", "E5", None,
               "A4", None, "G4", "E4", None, None, "E5", None), "menu", 101),
    TrackSpec("river_canopy.wav", 68, 12,
              (("D4", "F4", "A4", "C5"), ("Bb3", "D4", "F4", "A4"),
               ("F3", "A3", "C4", "E4"), ("C4", "E4", "G4", "Bb4")),
              ("D2", "Bb2", "F2", "C3"),
              ("A4", None, "F4", None, "D4", "F4", "A4", None,
               "C5", None, "A4", "G4", "F4", None, None, None), "river", 202),
    TrackSpec("sea_first_light.wav", 70, 12,
              (("E3", "G3", "B3", "D4"), ("C3", "E3", "G3", "B3"),
               ("G3", "B3", "D4", "F#4"), ("D3", "F#3", "A3", "C4")),
              ("E2", "C2", "G2", "D2"),
              ("B4", None, "G4", None, "E4", "F#4", "G4", None,
               "D5", None, "B4", "A4", "G4", None, None, None), "sunrise", 303),
    TrackSpec("bluewater_cruise.wav", 72, 12,
              (("B3", "D4", "F#4", "A4"), ("G3", "B3", "D4", "F#4"),
               ("D4", "F#4", "A4", "C#5"), ("A3", "C#4", "E4", "G4")),
              ("B2", "G2", "D2", "A2"),
              ("F#5", None, "D5", None, "B4", "D5", "F#5", None,
               "A4", "B4", "D5", None, "C#5", "B4", None, None), "day", 404),
    TrackSpec("coral_sunset.wav", 66, 12,
              (("C#4", "E4", "G#4", "B4"), ("A3", "C#4", "E4", "G#4"),
               ("E3", "G#3", "B3", "D#4"), ("B3", "D#4", "F#4", "A4")),
              ("C#2", "A2", "E2", "B2"),
              ("G#4", None, "E4", None, "C#4", "E4", "G#4", None,
               "B4", None, "G#4", "F#4", "E4", None, None, None), "sunset", 505),
    TrackSpec("moonlit_depths.wav", 60, 12,
              (("E3", "G3", "B3", "D4"), ("D3", "F#3", "A3", "C4"),
               ("C3", "E3", "G3", "B3"), ("B2", "D#3", "F#3", "A3")),
              ("E2", "D2", "C2", "B1"),
              ("B4", None, None, "G4", None, "E4", None, None,
               "D5", None, "B4", None, "A4", "G4", None, None), "night", 606),
    TrackSpec("dockside_market.wav", 74, 12,
              (("A3", "C4", "E4", "G4"), ("G3", "B3", "D4", "F4"),
               ("F3", "A3", "C4", "E4"), ("E3", "G#3", "B3", "D4")),
              ("A2", "G2", "F2", "E2"),
              ("E5", None, "C5", None, "A4", "C5", "E5", None,
               "D5", None, "B4", "G#4", "A4", None, None, None), "shop", 707),
)


def main() -> None:
    output = Path(__file__).resolve().parents[1] / "res" / "audio"
    output.mkdir(parents=True, exist_ok=True)
    for spec in TRACKS:
        signal = compose(spec)
        path = output / spec.filename
        write_wav(path, signal)
        print(f"generated {path.name}: {len(signal) / SAMPLE_RATE:.2f}s")


if __name__ == "__main__":
    main()
