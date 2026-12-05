#!/usr/bin/env python3
"""
Generator suara Izumi (voice lines -> .ogg).

Dua mode:
  1) Default  : synthesizer formant bawaan (tanpa internet, hanya numpy + scipy + ffmpeg).
                Suaranya "babble" imut bergaya anime (bukan suara manusia asli).
  2) --voicevox : memakai VOICEVOX Engine lokal (http://127.0.0.1:50021) untuk suara
                  anime Jepang yang benar-benar mengucapkan kalimat. Jalankan VOICEVOX
                  dulu, lalu:  python tools/izumi_voice.py --voicevox --speaker 8

Hasil ditulis ke src/main/resources/assets/izumi/sounds/<nama>.ogg
Nama file harus sama dengan yang terdaftar di sounds.json / IzumiSounds.java.
"""
import argparse
import json
import os
import re
import subprocess
import sys
import tempfile
import urllib.parse
import urllib.request
import wave

OUT_DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..",
                       "src", "main", "resources", "assets", "izumi", "sounds")

# nama -> (teks untuk synth bawaan, teks Jepang untuk VOICEVOX)
LINES = {
    "greet":    ("ha lo~ unya~",                              "やっほー、ウニャ〜！"),
    "unya":     ("unya~?",                                    "ウニャ？"),
    "sleepy":   ("unya, aku ngantuk...",                      "ウニャ、眠いよぉ…"),
    "protect":  ("unya bakal jagain kamu terus kok!",         "ウニャが、ずっと守ってあげるからね！"),
    "goodnight": ("gudo naito, besok lagi ya~",               "おやすみなさい、また明日ね〜"),
    "giggle":   ("hu hu hu~",                                 "ふふふっ"),
    "hurt":     ("kyaa!",                                     "きゃあっ！"),
    "love":     ("a, aku juga suka kamu... hu hu~",           "えっと…わたしも、大好きだよ…ふふっ"),
    "thanks":   ("yatta! arigato~",                           "やったー！ありがとう〜！"),
    "death":    ("unya...",                                   "ウニャ…"),
    # --- arah & pencarian
    "kanan":    ("belok kanan~",                              "みぎだよ〜"),
    "kiri":     ("belok kiri~",                               "ひだりだよ〜"),
    "lurus":    ("lurus terus ya~",                           "まっすぐ〜"),
    "putar":    ("putar balik! putar balik!",                 "ひきかえして！"),
    "sampai":   ("kita sampai~ unya!",                        "ついたよ〜！"),
    "found":    ("ketemu! ketemu!",                           "みつけた！"),
    "notfound": ("unya... nggak ada...",                      "ないよ…"),
    "ada":      ("ada~",                                      "あるよ〜"),
    "buah":     ("buah~",                                     "こ〜"),
    "think":    ("hmm... unya~",                              "うーん…"),
    "give":     ("nih, buat kamu~",                           "はい、あげる〜"),
    # --- tsundere
    "baka":     ("baka! baka!",                               "ばか！"),
    "tsun":     ("b, bukan berarti aku suka kamu ya!",        "べ、べつに好きじゃないんだからね！"),
    "shy":      ("kyaa~ jangan goda aku!",                    "きゃあ、からかわないで〜！"),
    "sulk":     ("hmph! aku ngambek!",                        "ふんっ！ おこってるんだから！"),
    "forgive":  ("yaudah deh, aku maafin~",                   "もう、しかたないなぁ〜"),
    "unknown":  ("e, eto... aku nggak tau...",                "えっと…わからないよ…"),
    # --- angka (Indonesia)
    "n_nol": ("nol", "ゼロ"), "n_satu": ("satu", "いち"), "n_dua": ("dua", "に"), "n_tiga": ("tiga", "さん"),
    "n_empat": ("empat", "よん"), "n_lima": ("lima", "ご"), "n_enam": ("enam", "ろく"),
    "n_tujuh": ("tujuh", "なな"), "n_delapan": ("delapan", "はち"), "n_sembilan": ("sembilan", "きゅう"),
    "n_sepuluh": ("sepuluh", "じゅう"), "n_sebelas": ("sebelas", "じゅういち"), "n_belas": ("belas", "じゅう"),
    "n_puluh": ("puluh", "じゅう"), "n_ratus": ("ratus", "ひゃく"), "n_ribu": ("ribu", "せん"),
    "n_seratus": ("seratus", "ひゃく"), "n_seribu": ("seribu", "せん"),
}

SR = 44100

# ---------------------------------------------------------------- synth bawaan
VOWELS = {  # formant (Hz) untuk suara perempuan, nanti diskalakan agar terdengar lebih "kecil"/imut
    "a": (850, 1220, 2810), "i": (310, 2790, 3310), "u": (370, 950, 2670),
    "e": (610, 2330, 2990), "o": (500, 1040, 2800),
}
BW = (90, 120, 180)
GAIN = (1.0, 0.55, 0.30)
CUTE_SCALE = 1.12        # geser formant naik = vokal tract lebih kecil
BASE_F0 = 335.0          # median F0 suara Izumi di video referensi ~320 Hz (diukur), +sedikit agar imut


def _np():
    import numpy as np
    from scipy.signal import lfilter
    return np, lfilter


def resonator(np, lfilter, x, f, bw):
    r = np.exp(-np.pi * bw / SR)
    th = 2 * np.pi * f / SR
    b1, b2 = -2 * r * np.cos(th), r * r
    a0 = 1 - r
    return lfilter([a0], [1, b1, b2], x)


def glottal(np, f0_curve, vib=0.012, breath=0.05, rng=None):
    n = len(f0_curve)
    t = np.arange(n) / SR
    f = f0_curve * (1 + vib * np.sin(2 * np.pi * 5.8 * t))
    phase = np.cumsum(f) / SR
    saw = 2 * (phase % 1.0) - 1
    src = np.diff(saw, prepend=saw[0])  # pendekatan turunan glottal -> lebih cerah
    src += breath * rng.standard_normal(n)
    return src


def voiced(np, lfilter, f0_curve, formants, rng):
    src = glottal(np, f0_curve, rng=rng)
    out = np.zeros_like(src)
    for f, bw, g in zip(formants, BW, GAIN):
        out += g * resonator(np, lfilter, src, min(f * CUTE_SCALE, 5200), bw)
    return out


def env(np, n, att=0.010, rel=0.030):
    e = np.ones(n)
    a, r = int(att * SR), int(rel * SR)
    a, r = min(a, n // 2), min(r, n // 2)
    if a > 0:
        e[:a] = np.linspace(0, 1, a)
    if r > 0:
        e[-r:] *= np.linspace(1, 0, r)
    return e


def noise_band(np, lfilter, n, lo, hi, rng):
    from scipy.signal import butter
    x = rng.standard_normal(n)
    b, a = butter(2, [lo / (SR / 2), min(hi, SR / 2 - 100) / (SR / 2)], btype="band")
    return lfilter(b, a, x)


CONS_NOISE = {"s": (5000, 9500, 0.9, 0.07), "z": (5000, 9000, 0.6, 0.06), "c": (4500, 9000, 0.8, 0.05),
              "j": (3500, 8000, 0.5, 0.05), "h": (800, 7000, 0.35, 0.05), "f": (3000, 9000, 0.4, 0.06),
              "k": (1800, 4500, 1.0, 0.018), "g": (1200, 3500, 0.7, 0.014), "t": (3500, 8000, 0.9, 0.014),
              "d": (3000, 7000, 0.6, 0.012), "p": (400, 2000, 0.9, 0.014), "b": (300, 1500, 0.6, 0.012)}
SONORANT = {"m": (300, 1100, 2400), "n": (300, 1700, 2600), "l": (420, 1500, 2700), "r": (420, 1400, 2400),
            "w": (330, 800, 2500), "y": (310, 2500, 3200)}


def parse(text):
    """Pecah teks menjadi suku kata (konsonan, vokal) + penanda jeda / intonasi."""
    text = text.lower()
    text = text.replace("ny", "ñ").replace("ng", "ŋ").replace("sy", "š").replace("kh", "k")
    toks, i = [], 0
    while i < len(text):
        c = text[i]
        if c in "aiueo":
            toks.append(("", c)); i += 1
        elif c in "ñŋš" or c in CONS_NOISE or c in SONORANT or c in "vqx":
            nxt = text[i + 1] if i + 1 < len(text) else " "
            if nxt in "aiueo":
                toks.append((c, nxt)); i += 2
            else:
                toks.append((c, "")); i += 1       # konsonan akhir (k, n, ng, ...)
        elif c in "~?!":
            toks.append(("MARK", c)); i += 1
        elif c in " ,.…-":
            toks.append(("PAUSE", c)); i += 1
        else:
            i += 1
    return toks


def synth_babble(text, seed=7):
    """Satu kontur nada halus + formant yang bergerak mulus (bukan potongan per suku kata)."""
    np, lfilter = _np()
    from scipy.ndimage import uniform_filter1d
    rng = np.random.default_rng(seed)
    toks = parse(text)
    f0k, fk, ampk, noises = [], [[], [], []], [], []

    def key(tt, f0, fm, amp):
        f0k.append((tt, f0)); ampk.append((tt, amp))
        for i in range(3):
            fk[i].append((tt, fm[i]))

    t = 0.04
    last_fm, last_f0 = VOWELS["a"], BASE_F0
    key(0.0, last_f0, last_fm, 0.0)
    syl, word_start, pending = 0, True, None
    for k, (c, v) in enumerate(toks):
        if c == "PAUSE":
            gap = 0.08 if v == " " else 0.20
            key(t, last_f0, last_fm, 0.0); t += gap; key(t, last_f0, last_fm, 0.0)
            word_start = True
            continue
        if c == "MARK":
            pending = v
            continue
        rest = toks[k + 1:]
        is_last = all(r[0] in ("PAUSE", "MARK") for r in rest)
        mark = (pending or next((r[1] for r in rest if r[0] == "MARK"), None)) if is_last else None
        pending = None
        f0 = BASE_F0 * (1 + 0.06 * (1 if syl % 2 == 0 else -1)) * (1.08 if word_start else 1.0)
        f0 *= 1 + rng.normal(0, 0.015)
        # --- onset konsonan
        if c in CONS_NOISE:
            lo, hi, amp, d = CONS_NOISE[c]
            noises.append((t, d, lo, hi, amp))
            key(t, f0, last_fm, 0.0); t += d
        elif c == "š":
            noises.append((t, 0.06, 3500, 8500, 0.5)); key(t, f0, last_fm, 0.0); t += 0.06
        elif c in "ñŋ":
            key(t + 0.004, f0, (300, 2200, 2800), 0.45); t += 0.05; key(t, f0, (300, 2200, 2800), 0.45)
        elif c in SONORANT:
            fm_on = SONORANT[c]; a_on = 0.5 if c in "mn" else 0.8
            key(t + 0.004, f0, fm_on, a_on); t += 0.045; key(t, f0, fm_on, a_on)
        # --- vokal
        if v:
            fm = VOWELS[v]
            if c in ("ñ", "y"):
                fm = (fm[0] * 0.95, fm[1] * 0.9 + 250, fm[2])
            dur = 0.115 + (0.16 if is_last else 0.0)
            if mark in ("~", "?"):
                f0e = f0 * 1.35
            elif mark == "!":
                f0e = f0 * 1.10
            elif is_last:
                f0e = f0 * 0.86
            else:
                f0e = f0 * 0.99
            key(t + 0.012, f0, fm, 1.0)
            key(t + dur - 0.03, f0e, fm, 1.0)
            key(t + dur, f0e, fm, 0.7)
            t += dur
            last_fm, last_f0 = fm, f0e
        elif c in "kŋnm":
            fm = (320, 1500, 2500)
            key(t + 0.01, last_f0 * 0.95, fm, 0.35); t += 0.06; key(t, last_f0 * 0.9, fm, 0.0)
            last_fm = fm
        syl += 1
        word_start = False
    key(t + 0.04, last_f0, last_fm, 0.0)
    total = t + 0.1
    n = int(total * SR)
    tt = np.arange(n) / SR

    def track(keys):
        keys = sorted(keys, key=lambda p: p[0])
        return np.interp(tt, [p[0] for p in keys], [p[1] for p in keys])

    f0 = uniform_filter1d(track(f0k), int(0.035 * SR))
    amp = uniform_filter1d(track(ampk), int(0.008 * SR))
    F = [uniform_filter1d(track(fk[i]), int(0.02 * SR)) for i in range(3)]
    jitter = uniform_filter1d(rng.standard_normal(n), int(0.01 * SR)) * 0.02
    f0v = f0 * (1 + 0.012 * np.sin(2 * np.pi * 5.5 * tt) + 0.004 * np.sin(2 * np.pi * 11.7 * tt) + jitter)
    phase = np.cumsum(f0v) / SR
    saw = 2 * (phase % 1.0) - 1
    src = np.diff(saw, prepend=saw[0]) + 0.05 * rng.standard_normal(n)
    src *= amp
    out = np.zeros(n)
    zi = [np.zeros(2) for _ in range(3)]
    B = 64
    for s0 in range(0, n, B):
        e0 = min(s0 + B, n); m = (s0 + e0) // 2
        seg = src[s0:e0]
        for i in range(3):
            f = min(F[i][m] * CUTE_SCALE, 5200)
            r = np.exp(-np.pi * BW[i] / SR); th = 2 * np.pi * f / SR
            y, zi[i] = lfilter([1 - r], [1, -2 * r * np.cos(th), r * r], seg, zi=zi[i])
            out[s0:e0] += GAIN[i] * y
    for (t0, d, lo, hi, a) in noises:
        i0, ln = int(t0 * SR), int(d * SR)
        nz = noise_band(np, lfilter, ln, lo, hi, rng) * a * 0.18 * env(np, ln, 0.002, d * 0.4)
        out[i0:i0 + ln] += nz[:max(0, min(ln, n - i0))]
    from scipy.signal import butter
    b, a = butter(1, 2500 / (SR / 2), btype="high")
    out = out + 0.30 * lfilter(b, a, out)
    out = np.tanh(out * (1.4 / (np.max(np.abs(out)) + 1e-9)))
    out *= 0.89 / (np.max(np.abs(out)) + 1e-9)
    return out


def write_wav(path, samples):
    import numpy as np
    pcm = (np.clip(samples, -1, 1) * 32767).astype("<i2")
    with wave.open(path, "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes(pcm.tobytes())


def to_ogg(wav_path, ogg_path):
    subprocess.run(["ffmpeg", "-y", "-v", "error", "-i", wav_path, "-ac", "1", "-ar", str(SR),
                    "-c:a", "libvorbis", "-q:a", "5", ogg_path], check=True)


# ------------------------------------------------------------------- VOICEVOX
def voicevox_wav(text, speaker, host, out_wav):
    q = urllib.request.urlopen(urllib.request.Request(
        f"{host}/audio_query?text={urllib.parse.quote(text)}&speaker={speaker}", method="POST")).read()
    query = json.loads(q)
    query["speedScale"] = 1.08
    query["pitchScale"] = 0.08      # sedikit lebih tinggi = lebih imut
    query["intonationScale"] = 1.35
    req = urllib.request.Request(f"{host}/synthesis?speaker={speaker}", data=json.dumps(query).encode(),
                                 headers={"Content-Type": "application/json"}, method="POST")
    with open(out_wav, "wb") as f:
        f.write(urllib.request.urlopen(req).read())


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--voicevox", action="store_true", help="pakai VOICEVOX Engine lokal (suara Jepang)")
    ap.add_argument("--speaker", type=int, default=8, help="ID speaker VOICEVOX (lihat GET /speakers)")
    ap.add_argument("--host", default="http://127.0.0.1:50021")
    ap.add_argument("--out", default=OUT_DIR)
    ap.add_argument("--wav", action="store_true", help="simpan juga .wav di samping .ogg (untuk dicek)")
    args = ap.parse_args()
    os.makedirs(args.out, exist_ok=True)
    for name, (babble, jp) in LINES.items():
        ogg = os.path.join(args.out, f"{name}.ogg")
        with tempfile.TemporaryDirectory() as td:
            wav = os.path.join(td, f"{name}.wav")
            if args.voicevox:
                voicevox_wav(jp, args.speaker, args.host, wav)
            else:
                write_wav(wav, synth_babble(babble))
            to_ogg(wav, ogg)
            if args.wav:
                os.replace(wav, os.path.join(args.out, f"{name}.wav"))
        print("ok", ogg)


if __name__ == "__main__":
    sys.exit(main())
