"""Chay DM-VTON truc tiep tren GPU local .

Lan dau: tao moi truong Python 3.10 rieng (.dmvton-env), cai torch (CUDA neu co GPU NVIDIA, khong thi CPU),
clone DM-VTON, tai trong so. Sau do mo API model o 127.0.0.1:8000 va relay app.py.
Dung: ./run-local.sh [--port 8081] [--lan]
"""
from __future__ import annotations

import argparse
import os

import shutil
import signal
import subprocess
import sys
import time
import urllib.request
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent
ENV = ROOT / ".dmvton-env"
PYTHON = ENV / "bin/python"
REPO = ROOT / ".dmvton" / "DM-VTON"
CACHE = ROOT / ".dmvton"
MODEL_PORT = 8000

# Phien ban da kiem chung tren Quadro M620 (sm_50).
PACKAGES = [
    "numpy==1.26.4", "Pillow==11.2.1",
    "opencv-python-headless==4.11.0.86", "PyYAML==6.0.2", "scipy==1.15.3",
    "tensorboardX==2.6.2.2", "tqdm==4.67.1", "thop==0.1.1.post2209072238",
    "fastapi==0.115.12", "uvicorn==0.34.2", "python-multipart==0.0.20", "gdown==5.2.0",
    "rembg[cpu]==2.0.66", "onnxruntime==1.22.0", "numba==0.61.2",
]
WEIGHTS = {
    "dmvton_pf_warp.pt": "16H16AhGJrqndDrAaHWZvTFzGSsaDecpS",
    "dmvton_pf_gen.pt": "1i-Ple5L9__LV_Fbx1cZyxiOC-CRFxi0C",
}


def run(*cmd, **kw):
    print("+", " ".join(map(str, cmd)), flush=True)
    subprocess.run([str(c) for c in cmd], check=True, **kw)


def read_env() -> dict[str, str]:
    values = {}
    path = ROOT.parent / ".env"   # dùng chung be/.env
    if path.is_file():
        for line in path.read_text(encoding="utf-8").splitlines():
            if "=" in line and not line.lstrip().startswith("#"):
                k, v = line.split("=", 1)
                values[k.strip()] = v.strip().strip('"').strip("'")
    return values


def setup():
    # Co GPU NVIDIA -> torch CUDA; khong co -> torch CPU (model_api tu chon thiet bi)
    gpu = bool(shutil.which("nvidia-smi"))
    flavor = "cu126" if gpu else "cpu"
    uv = [sys.executable, "-m", "uv"]
    if subprocess.run([*uv, "--version"], capture_output=True).returncode:
        run(sys.executable, "-m", "pip", "install", "-q", "uv")
    if not PYTHON.is_file():
        run(*uv, "venv", "--python", "3.10", "--seed", ENV)

    signature = f"local-torch2.7.1-{flavor}-v2\n" + "\n".join(PACKAGES)
    marker = ENV / ".dmvton-setup"
    if not marker.is_file() or marker.read_text() != signature:
        run(*uv, "pip", "install", "--python", PYTHON, "torch==2.7.1", "torchvision==0.22.1",
            "--index-url", f"https://download.pytorch.org/whl/{flavor}")
        run(*uv, "pip", "install", "--python", PYTHON, *PACKAGES)
        marker.write_text(signature)

    CACHE.mkdir(exist_ok=True)
    if not (REPO / ".git").is_dir():
        run("git", "clone", "--depth", "1", "https://github.com/KiseKloset/DM-VTON.git", REPO)
    weights = REPO / "checkpoints"
    weights.mkdir(exist_ok=True)
    for name, file_id in WEIGHTS.items():
        path = weights / name
        if not zipfile.is_zipfile(path):
            part = weights / (name + ".part")
            run(PYTHON, "-m", "gdown", file_id, "-O", part)
            if not zipfile.is_zipfile(part):
                sys.exit(f"Tai {name} loi. Xem thong bao gdown.")
            os.replace(part, path)

    shutil.copyfile(ROOT / "model_api.py", REPO / "tryon_api.py")

    run(PYTHON, "-c", "import torch; print('PyTorch', torch.__version__, '-', "
        "torch.cuda.get_device_name(0) if torch.cuda.is_available() else 'CPU')")


def child_env(token: str) -> dict[str, str]:
    env = os.environ.copy()
    env.update(DM_VTON_ROOT=str(REPO), TRY_ON_API_TOKEN=token, PYTHONUNBUFFERED="1",
               U2NET_HOME=str(CACHE / "mask-models"))
    return env


def relay_python() -> Path:
    for venv in (".venv", ".venv-unix"):
        py = ROOT / venv / "bin/python"
        if py.is_file():
            return py
    return Path(sys.executable)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--port", type=int, default=8081)
    ap.add_argument("--lan", action="store_true")
    ap.add_argument("--model-only", action="store_true", help="Chi chay API model o cong 8000")
    args = ap.parse_args()

    setup()
    token = read_env().get("TRYON_MODEL_TOKEN") or "local-dev-token"
    log = (CACHE / "dmvton-api.log").open("w")
    model = subprocess.Popen([PYTHON, "-m", "uvicorn", "tryon_api:app", "--host", "127.0.0.1",
                              "--port", str(MODEL_PORT), "--workers", "1"],
                             cwd=REPO, env=child_env(token), stdout=log, stderr=subprocess.STDOUT)
    procs = [model]

    def stop(*_):
        for p in procs:
            if p.poll() is None:
                p.terminate()
        sys.exit(0)
    signal.signal(signal.SIGINT, stop)
    signal.signal(signal.SIGTERM, stop)

    print("Dang nap model len GPU ...", flush=True)
    deadline = time.monotonic() + 600
    while model.poll() is None and time.monotonic() < deadline:
        try:
            with urllib.request.urlopen(f"http://127.0.0.1:{MODEL_PORT}/health", timeout=3) as r:
                print("Model san sang:", r.read().decode(), flush=True)
                break
        except OSError:
            time.sleep(2)
    else:
        print((CACHE / "dmvton-api.log").read_text(errors="replace")[-8000:])
        stop()

    if not args.model_only:
        env = os.environ.copy()
        env.update(MODEL_URL=f"http://127.0.0.1:{MODEL_PORT}/api/try-on", MODEL_TOKEN=token)
        host = "0.0.0.0" if args.lan else "127.0.0.1"
        procs.append(subprocess.Popen([relay_python(), "-m", "uvicorn", "app:app", "--host", host,
                                       "--port", str(args.port), "--workers", "1"], cwd=ROOT, env=env))
        print(f"Relay: http://{host}:{args.port}  (log model: {CACHE / 'dmvton-api.log'})", flush=True)

    while all(p.poll() is None for p in procs):
        time.sleep(1)
    stop()


if __name__ == "__main__":
    main()
