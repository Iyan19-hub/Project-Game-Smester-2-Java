#!/usr/bin/env python3
"""Generate original loopable WAV music for Arcane Angler.

The tracks are procedurally composed and synthesized from scratch. They aim for
an upbeat tropical fishing-game mood without copying any existing soundtrack.
"""
from __future__ import annotations

import math
import wave
from dataclasses import dataclass
from pathlib import Path

import numpy as np

SAMPLE_RATE = 22_050
MASTER = 0.78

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


def adsr(length: int, attack: float = 0.03, decay: float = 0.12,
         sustain: float = 0.72, release: float = 0.18) -> np.ndarray:
    env = np.ones(length, dtype=np.float64) * sustain
    a = min(length, max(1, int(length * attack)))
    d = min(length - a, max(1, int(length * decay)))
    r = min(length, max(1, int(length * release)))
    env[:a] = np.linspace(0.0, 1.0, a, endpoint=False)
    if d > 0:
        env[a:a + d] = np.linspace(1.0, sustain, d, endpoint=False)
    env[-r:] *= np.linspace(1.0, 0.0, r)
    return env


def add_tone(buf: np.ndarray, start: float, duration: float, frequency: float,
             amplitude: float, timbre: str = "keys", pan_phase: float = 0.0) -> None:
    i0 = int(start * SAMPLE_RATE)
    n = min(len(buf) - i0, int(duration * SAMPLE_RATE))
    if n <= 1:
        return
    t = np.arange(n, dtype=np.float64) / SAMPLE_RATE
    phase = 2 * math.pi * frequency * t + pan_phase
    if timbre == "bass":
        sig = np.sin(phase) + 0.24 * np.sin(phase * 2) + 0.09 * np.sin(phase * 3)
        env = adsr(n, 0.012, 0.08, 0.72, 0.20)
    elif timbre == "pluck":
        sig = (np.sin(phase) + 0.55 * np.sin(phase * 2)
               + 0.25 * np.sin(phase * 3) + 0.12 * np.sin(phase * 5))
        env = np.exp(-5.5 * t / max(duration, 0.01))
        env *= adsr(n, 0.004, 0.04, 0.75, 0.14)
    elif timbre == "vibe":
        trem = 0.82 + 0.18 * np.sin(2 * math.pi * 5.2 * t)
        sig = (np.sin(phase) + 0.38 * np.sin(phase * 2)
               + 0.12 * np.sin(phase * 4)) * trem
        env = adsr(n, 0.02, 0.16, 0.60, 0.25)
    elif timbre == "lead":
        vibrato = 0.004 * np.sin(2 * math.pi * 5.0 * t)
        sig = np.sin(phase + vibrato) + 0.18 * np.sin(phase * 2)
        env = adsr(n, 0.06, 0.15, 0.72, 0.25)
    elif timbre == "pad":
        sig = (np.sin(phase) + 0.42 * np.sin(phase * 0.5)
               + 0.16 * np.sin(phase * 2))
        env = adsr(n, 0.18, 0.18, 0.68, 0.28)
    else:  # electric keys
        sig = (np.sin(phase) + 0.28 * np.sin(phase * 2)
               + 0.09 * np.sin(phase * 3))
        env = adsr(n, 0.03, 0.13, 0.66, 0.22)
    buf[i0:i0 + n] += amplitude * sig * env


def add_kick(buf: np.ndarray, start: float, amp: float = 0.34) -> None:
    duration = 0.22
    i0 = int(start * SAMPLE_RATE)
    n = min(len(buf) - i0, int(duration * SAMPLE_RATE))
    if n <= 1:
        return
    t = np.arange(n) / SAMPLE_RATE
    freq = 105 * np.exp(-10 * t) + 42
    phase = 2 * math.pi * np.cumsum(freq) / SAMPLE_RATE
    buf[i0:i0+n] += amp * np.sin(phase) * np.exp(-18 * t)


def add_hat(buf: np.ndarray, start: float, rng: np.random.Generator,
            amp: float = 0.055, open_hat: bool = False) -> None:
    duration = 0.16 if open_hat else 0.055
    i0 = int(start * SAMPLE_RATE)
    n = min(len(buf) - i0, int(duration * SAMPLE_RATE))
    if n <= 1:
        return
    t = np.arange(n) / SAMPLE_RATE
    noise = rng.standard_normal(n)
    noise = np.concatenate(([noise[0]], np.diff(noise)))
    buf[i0:i0+n] += amp * noise * np.exp((-24 if open_hat else -55) * t)


def add_snare(buf: np.ndarray, start: float, rng: np.random.Generator,
              amp: float = 0.14) -> None:
    duration = 0.18
    i0 = int(start * SAMPLE_RATE)
    n = min(len(buf) - i0, int(duration * SAMPLE_RATE))
    if n <= 1:
        return
    t = np.arange(n) / SAMPLE_RATE
    noise = rng.standard_normal(n) * np.exp(-20 * t)
    tone = np.sin(2 * math.pi * 185 * t) * np.exp(-24 * t)
    buf[i0:i0+n] += amp * (0.78 * noise + 0.35 * tone)


def soft_delay(signal: np.ndarray, seconds: float = 0.18, gain: float = 0.16) -> np.ndarray:
    out = signal.copy()
    delay = int(seconds * SAMPLE_RATE)
    if delay < len(signal):
        out[delay:] += signal[:-delay] * gain
    delay2 = delay * 2
    if delay2 < len(signal):
        out[delay2:] += signal[:-delay2] * gain * 0.45
    return out


@dataclass(frozen=True)
class TrackSpec:
    filename: str
    bpm: int
    bars: int
    chords: tuple[tuple[str, ...], ...]
    bass_roots: tuple[str, ...]
    melody: tuple[str | None, ...]
    mood: str
    seed: int


def compose(spec: TrackSpec) -> np.ndarray:
    rng = np.random.default_rng(spec.seed)
    beat = 60.0 / spec.bpm
    bar = beat * 4
    total = spec.bars * bar
    out = np.zeros(int(total * SAMPLE_RATE), dtype=np.float64)

    for bar_index in range(spec.bars):
        base = bar_index * bar
        chord = spec.chords[bar_index % len(spec.chords)]
        root = spec.bass_roots[bar_index % len(spec.bass_roots)]

        pad_amp = 0.038 if spec.mood == "night" else 0.052
        for note in chord:
            add_tone(out, base, bar * 0.98, hz(note), pad_amp, "pad")

        # Off-beat electric-piano/chord stabs.
        for beat_index in (0, 2):
            start = base + beat_index * beat + beat * (0.05 if bar_index % 2 else 0.0)
            for note in chord:
                add_tone(out, start, beat * 1.35, hz(note), 0.045,
                         "vibe" if spec.mood in {"menu", "sunrise"} else "keys")

        # Syncopated bass pattern.
        root_hz = hz(root)
        bass_pattern = (0.0, 1.5, 2.0, 3.25)
        for step, beat_offset in enumerate(bass_pattern):
            f = root_hz * (2 ** (1/12) if step == 3 and bar_index % 2 else 1.0)
            add_tone(out, base + beat_offset * beat, beat * 0.62, f, 0.115, "bass")

        # Drums: softer at night, busier in day/shop.
        drum_scale = 0.62 if spec.mood == "night" else 1.0
        for b in range(4):
            add_kick(out, base + b * beat, 0.20 * drum_scale if b in (0, 2) else 0.10 * drum_scale)
            add_hat(out, base + b * beat, rng, 0.033 * drum_scale)
            add_hat(out, base + (b + 0.5) * beat, rng,
                    0.045 * drum_scale, open_hat=(spec.mood in {"day", "shop"} and b == 3))
        add_snare(out, base + beat, rng, 0.095 * drum_scale)
        add_snare(out, base + beat * 3, rng, 0.105 * drum_scale)

    # Melody runs in eighth notes and repeats over the loop.
    eighth = beat / 2
    for index, note in enumerate(spec.melody * max(1, math.ceil((spec.bars * 8) / len(spec.melody)))):
        if index >= spec.bars * 8:
            break
        if note is None:
            continue
        start = index * eighth
        timbre = {
            "river": "pluck", "menu": "vibe", "sunrise": "vibe",
            "day": "pluck", "sunset": "lead", "night": "lead", "shop": "pluck",
        }[spec.mood]
        amp = 0.075 if spec.mood == "night" else 0.09
        add_tone(out, start, eighth * 0.82, hz(note), amp, timbre)

    out = soft_delay(out, 0.16 if spec.mood != "night" else 0.26,
                     0.11 if spec.mood != "night" else 0.16)

    # Make the endpoints seamless using a short circular crossfade.
    fade = min(int(0.18 * SAMPLE_RATE), len(out) // 8)
    curve = np.linspace(0.0, 1.0, fade)
    start_copy = out[:fade].copy()
    end_copy = out[-fade:].copy()
    blended = end_copy * (1.0 - curve) + start_copy * curve
    out[:fade] = blended
    out[-fade:] = blended

    peak = max(1e-9, float(np.max(np.abs(out))))
    out = np.tanh(out * (1.35 / peak)) * MASTER
    return out


def write_wav(path: Path, signal: np.ndarray) -> None:
    pcm = np.int16(np.clip(signal, -1.0, 1.0) * 32767)
    with wave.open(str(path), "wb") as wav:
        wav.setnchannels(1)
        wav.setsampwidth(2)
        wav.setframerate(SAMPLE_RATE)
        wav.writeframes(pcm.tobytes())


TRACKS = (
    TrackSpec("harbor_afterglow.wav", 92, 8,
              (("C4", "E4", "G4", "B4"), ("A3", "C4", "E4", "G4"),
               ("D4", "F4", "A4", "C5"), ("G3", "B3", "D4", "F4")),
              ("C2", "A2", "D2", "G2"),
              ("E5", None, "G5", "A5", "G5", "E5", "D5", None,
               "C5", "D5", "E5", None, "G5", "E5", "D5", None), "menu", 11),
    TrackSpec("river_canopy.wav", 86, 8,
              (("F4", "A4", "C5", "E5"), ("C4", "E4", "G4", "B4"),
               ("D4", "F4", "A4", "C5"), ("Bb3", "D4", "F4", "A4")),
              ("F2", "C3", "D2", "Bb2"),
              ("A5", "G5", "F5", None, "C5", "D5", "F5", None,
               "E5", "F5", "A5", "G5", "F5", "D5", "C5", None), "river", 22),
    TrackSpec("sea_first_light.wav", 82, 8,
              (("D4", "F#4", "A4", "C#5"), ("A3", "C#4", "E4", "G#4"),
               ("B3", "D4", "F#4", "A4"), ("G3", "B3", "D4", "F#4")),
              ("D2", "A2", "B2", "G2"),
              ("F#5", None, "A5", "B5", "A5", "F#5", "E5", None,
               "D5", "E5", "F#5", None, "A5", "F#5", "E5", None), "sunrise", 33),
    TrackSpec("bluewater_cruise.wav", 104, 8,
              (("E4", "G#4", "B4", "D5"), ("A3", "C#4", "E4", "G4"),
               ("C#4", "E4", "G#4", "B4"), ("B3", "D#4", "F#4", "A4")),
              ("E2", "A2", "C#3", "B2"),
              ("B5", "G#5", "E5", None, "F#5", "G#5", "B5", None,
               "C#6", "B5", "G#5", "F#5", "E5", None, "F#5", None), "day", 44),
    TrackSpec("coral_sunset.wav", 88, 8,
              (("A3", "C#4", "E4", "G#4"), ("C#4", "E4", "G#4", "B4"),
               ("D4", "F#4", "A4", "C#5"), ("E4", "G#4", "B4", "D5")),
              ("A2", "C#3", "D2", "E2"),
              ("E5", "F#5", "G#5", "B5", "A5", "G#5", "E5", None,
               "C#5", "E5", "F#5", "A5", "G#5", "E5", "D5", None), "sunset", 55),
    TrackSpec("moonlit_depths.wav", 74, 8,
              (("E3", "G3", "B3", "D4", "F#4"), ("C3", "E3", "G3", "B3"),
               ("A2", "C3", "E3", "G3", "B3"), ("B2", "D#3", "F#3", "A3")),
              ("E2", "C2", "A1", "B1"),
              ("B4", None, "D5", None, "F#5", "E5", "D5", None,
               "G4", None, "B4", "D5", "C5", "B4", None, None), "night", 66),
    TrackSpec("dockside_market.wav", 108, 8,
              (("G3", "B3", "D4", "F4"), ("C4", "E4", "G4", "Bb4"),
               ("D4", "F#4", "A4", "C5"), ("G3", "B3", "D4", "F4")),
              ("G2", "C3", "D3", "G2"),
              ("D5", "G5", "B5", "A5", "G5", "D5", "E5", None,
               "F5", "A5", "C6", "A5", "G5", "F5", "D5", None), "shop", 77),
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
