"""Generate the bundled voice clips with Kokoro (Apache-2.0).

Reads app/src/main/assets/voice/script.json and writes one .ogg per line to
app/src/main/assets/voice/<voice-id>/. Run via .github/workflows/voice.yml.
"""
import json, os, subprocess, sys, tempfile
import numpy as np
import soundfile as sf
from kokoro import KPipeline

ROOT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "assets", "voice")
VOICES = {"f": ("a", "af_heart"), "m": ("a", "am_michael")}
SPEED = 0.86

script = json.load(open(os.path.join(ROOT, "script.json")))
lines = {"intro": script["intro_shuffle"]}
for i, w in enumerate(script["words"]):
    lines[f"w{i:03d}"] = w[0].upper() + w[1:] + "."
for i, st in enumerate(script["body_scan"]):
    lines[f"b{i:02d}"] = st["t"]
for k, v in script["cues"].items():
    lines[f"cue_{k}"] = v

for vid, (lang, voice) in VOICES.items():
    pipe = KPipeline(lang_code=lang)
    out_dir = os.path.join(ROOT, vid)
    os.makedirs(out_dir, exist_ok=True)
    for name, text in lines.items():
        chunks = [a.numpy() if hasattr(a, "numpy") else np.asarray(a) for _, _, a in pipe(text, voice=voice, speed=SPEED)]
        audio = np.concatenate(chunks)
        with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as tmp:
            sf.write(tmp.name, audio, 24000)
        dst = os.path.join(out_dir, name + ".ogg")
        # trim edge silence, soften edges, gentle level, Vorbis mono
        subprocess.run([
            "ffmpeg", "-y", "-loglevel", "error", "-i", tmp.name,
            "-af", "silenceremove=start_periods=1:start_threshold=-50dB,areverse,"
                   "silenceremove=start_periods=1:start_threshold=-50dB,areverse,"
                   "afade=t=in:d=0.03,loudnorm=I=-22:TP=-3",
            "-ar", "24000", "-ac", "1", "-c:a", "libvorbis", "-q:a", "3", dst,
        ], check=True)
        os.unlink(tmp.name)
        print(vid, name, text, flush=True)
