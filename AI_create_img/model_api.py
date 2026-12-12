"""DM-VTON API: chay tren GPU NVIDIA neu co, khong co thi chay bang CPU.

DEVICE=auto (mac dinh) | cuda | cpu
"""
from contextlib import asynccontextmanager
from io import BytesIO
from pathlib import Path
from threading import Lock
from time import perf_counter
from typing import Annotated, Literal
import gc
import importlib
import logging
import os
import secrets
import sys

import numpy as np
from PIL import Image, ImageOps, UnidentifiedImageError
from fastapi import Depends, FastAPI, File, HTTPException, UploadFile
from fastapi.responses import Response
from fastapi.security import APIKeyHeader
from starlette.concurrency import run_in_threadpool

ROOT = Path(os.environ.get("DM_VTON_ROOT", ".dmvton/DM-VTON"))
SIZE = (192, 256)
MAX_BYTES = 10 * 1024 * 1024
MAX_PIXELS = 20_000_000
TOKEN = os.environ.get("TRY_ON_API_TOKEN", "")
DEVICE_PREF = os.environ.get("DEVICE", "auto").strip().lower()
LOCK = Lock()
LOGGER = logging.getLogger("uvicorn.error")
key_header = APIKeyHeader(name="X-API-Key", auto_error=False)


def authorize(key: str | None = Depends(key_header)):
    if not TOKEN:
        raise HTTPException(503, {"message": "Chưa cấu hình TRY_ON_API_TOKEN."})
    if not key or not secrets.compare_digest(key, TOKEN):
        raise HTTPException(401, {"message": "X-API-Key không đúng."})


def decode_image(data: bytes, field: str) -> Image.Image:
    if not data:
        raise HTTPException(400, {"message": f"{field}: tệp ảnh rỗng."})
    if len(data) > MAX_BYTES:
        raise HTTPException(413, {"message": f"{field}: tối đa 10 MiB."})
    try:
        with Image.open(BytesIO(data)) as raw:
            formats = {"JPEG", "PNG"}
            if raw.format not in formats:
                raise HTTPException(400, {"message": f"{field}: cần ảnh JPG hoặc PNG."})
            if raw.width * raw.height > MAX_PIXELS or max(raw.size) > 8192:
                raise HTTPException(413, {"message": f"{field}: ảnh có kích thước quá lớn."})
            raw.load()
            image = ImageOps.exif_transpose(raw).convert("RGB" if field == "person" else "RGBA")
            return image
    except (UnidentifiedImageError, OSError, ValueError, SyntaxError):
        raise HTTPException(400, {"message": f"{field}: không đọc được ảnh."}) from None
    except Image.DecompressionBombError:
        raise HTTPException(413, {"message": f"{field}: ảnh có kích thước quá lớn."}) from None


def jpeg_copy(image, **options):
    # Preserve preprocessing from the notebook's working VITON dataset path.
    buffer = BytesIO()
    image.save(buffer, format="JPEG", **options)
    buffer.seek(0)
    with Image.open(buffer) as decoded:
        return decoded.copy()


def prepare_garment(garment_bytes):
    garment = decode_image(garment_bytes, "garment")
    if garment.getchannel("A").getextrema()[0] == 255:
        # Segment the foreground with a learned model. White fabric is retained
        # according to the predicted object mask, without a color threshold.
        from rembg import remove
        mask = remove(garment.convert("RGB"), session=app.state.mask_session, only_mask=True).convert("L")
        garment.putalpha(mask)
    if not (np.asarray(garment.getchannel("A")) > 127).any():
        raise HTTPException(400, {"message": "Chưa tìm thấy vùng áo. Hãy thử ảnh áo chụp riêng, thấy rõ đường viền."})
    return garment


def prepare_images(person_bytes, garment_bytes):
    person = ImageOps.fit(decode_image(person_bytes, "person"), SIZE, Image.Resampling.LANCZOS)
    garment = ImageOps.pad(prepare_garment(garment_bytes), SIZE,
                           Image.Resampling.LANCZOS, color=(255, 255, 255, 0))
    mask = np.asarray(garment.getchannel("A")) > 127
    if mask.mean() < 0.01:
        raise HTTPException(400, {"message": "Ảnh áo có vùng nhìn thấy quá nhỏ hoặc alpha rỗng."})
    clothes = Image.alpha_composite(Image.new("RGBA", SIZE, "white"), garment).convert("RGB")
    edge = Image.fromarray(mask.astype(np.uint8) * 255)
    return jpeg_copy(person), jpeg_copy(clothes), jpeg_copy(edge, quality=100)


def checkpoint_globals():
    multiarray = importlib.import_module("numpy.core.multiarray")
    allowed = [(multiarray.scalar, "numpy.core.multiarray.scalar"),
               (multiarray.scalar, "numpy._core.multiarray.scalar"), np.dtype]
    allowed.extend({type(np.dtype(name)) for name in (
        "bool", "int8", "int16", "int32", "int64", "uint8", "uint16", "uint32", "uint64",
        "float16", "float32", "float64")})
    return allowed


def correlation_torch(tenFirst, tenSecond, intStride):
    """Cost volume 7x7 bang PyTorch thuan, thay kernel CuPy goc (chi chay tren GPU NVIDIA).
    Da so khop voi kernel CUDA goc: sai lech toi da ~2e-7. Chay duoc ca CPU lan GPU."""
    import torch
    import torch.nn.functional as F
    first, second, stride = tenFirst, tenSecond, intStride
    height, width = first.shape[2:]
    pad = 3 * stride
    padded = F.pad(second, (pad, pad, pad, pad))
    anchor = first[:, :, ::stride, ::stride]
    out = []
    for dy in range(-3, 4):  # kenh = (dy+3)*7 + (dx+3), dung thu tu kernel goc
        for dx in range(-3, 4):
            y0, x0 = pad + dy * stride, pad + dx * stride
            shifted = padded[:, :, y0:y0 + height:stride, x0:x0 + width:stride]
            out.append((anchor * shifted).mean(dim=1))
    return torch.stack(out, dim=1)


def install_correlation():
    """Dang ky module correlation thay the truoc khi import DM-VTON (khong can cupy)."""
    import types
    import torch
    module = types.ModuleType("models.common.correlation")
    module.FunctionCorrelation = correlation_torch

    class ModuleCorrelation(torch.nn.Module):
        def forward(self, tenFirst, tenSecond, intStride):
            return correlation_torch(tenFirst, tenSecond, intStride)
    module.ModuleCorrelation = ModuleCorrelation
    sys.modules["models.common.correlation"] = module


def pick_device(torch):
    if DEVICE_PREF == "cuda" and not torch.cuda.is_available():
        raise RuntimeError("DEVICE=cuda nhưng không thấy GPU NVIDIA.")
    if DEVICE_PREF in ("auto", "cuda") and torch.cuda.is_available():
        return torch.device("cuda:0"), torch.cuda.get_device_name(0)
    torch.set_num_threads(max(1, os.cpu_count() or 1))
    return torch.device("cpu"), "CPU"


def sync(torch, device):
    if device.type == "cuda":
        torch.cuda.synchronize()


def load_model(app):
    import torch
    from rembg import new_session
    if not TOKEN:
        raise RuntimeError("Thiếu TRY_ON_API_TOKEN.")
    device, device_name = pick_device(torch)
    app.state.mask_session = new_session("isnet-general-use", providers=["CPUExecutionProvider"])
    sys.path.insert(0, str(ROOT))
    install_correlation()
    from pipelines import DMVTONPipeline
    from dataloader.viton_dataset import get_transform
    from utils.torch_utils import load_ckpt

    started = perf_counter()
    model = DMVTONPipeline(align_corners=True)
    with torch.serialization.safe_globals(checkpoint_globals()):
        for module, name in ((model.warp_model, "warp"), (model.gen_model, "gen")):
            checkpoint = torch.load(ROOT / f"checkpoints/dmvton_pf_{name}.pt",
                                    map_location="cpu", weights_only=True)
            load_ckpt(module, checkpoint)
            del checkpoint
    app.state.torch = torch
    app.state.device = device
    app.state.model = model.float().to(device).eval()
    app.state.transforms = (
        get_transform(train=False), get_transform(train=False),
        get_transform(train=False, method=Image.Resampling.NEAREST, normalize=False))
    with torch.no_grad():
        app.state.model(torch.zeros(1, 3, 256, 192, device=device),
                        torch.zeros(1, 3, 256, 192, device=device),
                        torch.ones(1, 1, 256, 192, device=device), phase="test")
        sync(torch, device)
    app.state.gpu = device_name
    app.state.ready = True
    LOGGER.info("DM-VTON sẵn sàng trên %s, nạp và làm nóng %.2f giây", app.state.gpu, perf_counter() - started)


@asynccontextmanager
async def lifespan(app):
    app.state.ready = False
    await run_in_threadpool(load_model, app)
    try:
        yield
    finally:
        app.state.ready = False
        app.state.model = None
        app.state.mask_session = None
        gc.collect()
        if getattr(app.state, "device", None) is not None and app.state.device.type == "cuda":
            app.state.torch.cuda.empty_cache()


app = FastAPI(title="DM-VTON (GPU/CPU)", lifespan=lifespan)


@app.get("/health")
def health():
    if not getattr(app.state, "ready", False):
        raise HTTPException(503, {"message": "Model chưa sẵn sàng."})
    return {"status": "ready", "model_ready": True, "gpu": app.state.gpu,
            "mask_model": "isnet-general-use", "mask_device": "CPU",
            "image_size": {"width": 192, "height": 256}}


@app.post("/api/garment-mask", dependencies=[Depends(authorize)], response_class=Response,
          responses={200: {"content": {"image/png": {}}}})
def garment_mask(garment: Annotated[UploadFile, File()], output: Literal["mask", "cutout"] = "mask"):
    if not getattr(app.state, "ready", False):
        raise HTTPException(503, {"message": "Model chưa sẵn sàng."})
    if not LOCK.acquire(blocking=False):
        raise HTTPException(503, {"message": "Dịch vụ đang bận. Vui lòng thử lại."})
    try:
        started = perf_counter()
        cutout = prepare_garment(garment.file.read(MAX_BYTES + 1))
        buffer = BytesIO()
        (cutout.getchannel("A") if output == "mask" else cutout).save(buffer, format="PNG")
        return Response(buffer.getvalue(), media_type="image/png",
                        headers={"X-Mask-Ms": f"{(perf_counter() - started) * 1000:.1f}",
                                 "Cache-Control": "no-store"})
    except HTTPException:
        raise
    except Exception:
        LOGGER.exception("Không tạo được mask áo")
        raise HTTPException(503, {"message": "Model tách nền gặp lỗi. Xem log của service model."}) from None
    finally:
        LOCK.release()


@app.post("/api/try-on", dependencies=[Depends(authorize)], response_class=Response,
          responses={200: {"content": {"image/png": {}}}})
def try_on(person: Annotated[UploadFile, File()], garment: Annotated[UploadFile, File()]):
    if not getattr(app.state, "ready", False):
        raise HTTPException(503, {"message": "Model chưa sẵn sàng."})
    if not LOCK.acquire(blocking=False):
        raise HTTPException(503, {"message": "Đang tạo ảnh cho một lượt khác. Vui lòng thử lại."})
    try:
        images = prepare_images(person.file.read(MAX_BYTES + 1), garment.file.read(MAX_BYTES + 1))
        torch, device = app.state.torch, app.state.device
        started = perf_counter()
        with torch.no_grad():
            inputs = [transform(image).unsqueeze(0).float().to(device)
                      for transform, image in zip(app.state.transforms, images)]
            result, _ = app.state.model(*inputs, phase="test")
            sync(torch, device)
            inference_ms = (perf_counter() - started) * 1000
            from torchvision.utils import save_image
            output = BytesIO()
            save_image(result[0].cpu(), output, format="PNG", normalize=True, value_range=(-1, 1))
        return Response(output.getvalue(), media_type="image/png",
                        headers={"X-Inference-Ms": f"{inference_ms:.1f}", "Cache-Control": "no-store"})
    except HTTPException:
        raise
    except Exception:
        LOGGER.exception("Không tạo được ảnh")
        raise HTTPException(503, {"message": "DM-VTON gặp lỗi. Xem log của service model."}) from None
    finally:
        LOCK.release()
