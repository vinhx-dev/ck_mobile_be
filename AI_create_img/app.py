"""Thử đồ bằng IDM-VTON (Hugging Face Space, miễn phí): nhận ảnh người + ảnh áo, trả ảnh kết quả.

Phản hồi: client gửi "Accept: image/png" (app Android) -> file PNG thô; ngược lại -> JSON {mimeType, image base64}.

IDM-VTON tự tạo mặt nạ vùng áo trên người (is_checked=True) nên ảnh người KHÔNG cần xoá phông.
Space miễn phí có hạn mức GPU theo ngày và có thể phải xếp hàng: đủ cho demo, không dùng cho tải thật.
"""
from __future__ import annotations

import asyncio
import base64
import io
import secrets
import tempfile
from functools import lru_cache
from pathlib import Path
from typing import Annotated, Callable

from fastapi import Depends, FastAPI, File, HTTPException, Request, UploadFile
from fastapi.concurrency import run_in_threadpool
from fastapi.responses import Response
from fastapi.security import APIKeyHeader
from pydantic import Field, SecretStr
from pydantic_settings import BaseSettings, SettingsConfigDict

MAX_FILE_BYTES = 10 * 1024 * 1024
ALLOWED_MIME = {'image/jpeg': '.jpg', 'image/png': '.png', 'image/webp': '.webp'}
PNG_SIGNATURE = b'\x89PNG\r\n\x1a\n'


class Settings(BaseSettings):
    model_config = SettingsConfigDict(extra='ignore')
    tryon_space: str = 'yisol/IDM-VTON'
    hf_token: SecretStr = SecretStr('')            # tùy chọn: token Hugging Face giúp tăng hạn mức GPU
    garment_description: str = 'a garment'       # IDM-VTON cần một mô tả ngắn về áo
    denoise_steps: int = Field(default=30, ge=20, le=40)
    seed: int = 42
    timeout_seconds: float = Field(default=180, ge=10, le=600)
    internal_service_token: SecretStr = SecretStr('')


# Hàm chạy thử đồ: (đường dẫn ảnh người, đường dẫn ảnh áo) -> đường dẫn ảnh kết quả. Test thay bằng hàm giả.
Runner = Callable[[str, str], str]
service_key = APIKeyHeader(name='X-Service-Key', auto_error=False)


def space_runner(settings: Settings) -> Runner:
    @lru_cache(maxsize=1)
    def client():
        from gradio_client import Client  # nạp chậm: chỉ khi có request thật
        return Client(settings.tryon_space, token=settings.hf_token.get_secret_value() or None, verbose=False)

    def run(person: str, garment: str) -> str:
        from gradio_client import handle_file
        output, _mask = client().predict(
            dict={'background': handle_file(person), 'layers': [], 'composite': None},
            garm_img=handle_file(garment),
            garment_des=settings.garment_description,
            is_checked=True,          # tự tạo mặt nạ: không cần xoá phông
            is_checked_crop=False,
            denoise_steps=settings.denoise_steps,
            seed=settings.seed,
            api_name='/tryon',
        )
        return output

    return run


async def save_upload(upload: UploadFile, name: str, folder: Path) -> str:
    data = await upload.read(MAX_FILE_BYTES + 1)
    if not data:
        raise HTTPException(400, f'{name}: ảnh rỗng.')
    if len(data) > MAX_FILE_BYTES:
        raise HTTPException(413, f'{name}: tối đa 10 MiB.')
    mime = (upload.content_type or '').split(';')[0].strip()
    if mime not in ALLOWED_MIME:
        raise HTTPException(400, f'{name}: cần ảnh JPG, PNG hoặc WEBP.')
    path = folder / f'{name}{ALLOWED_MIME[mime]}'
    path.write_bytes(data)
    return str(path)


def to_png(data: bytes) -> bytes:
    """Kết quả luôn là PNG (app Android chỉ nhận PNG); ảnh định dạng khác được chuyển sang PNG."""
    if data.startswith(PNG_SIGNATURE):
        return data
    from PIL import Image
    try:
        with Image.open(io.BytesIO(data)) as img:
            out = io.BytesIO()
            img.convert('RGB').save(out, format='PNG')
            return out.getvalue()
    except Exception:
        raise HTTPException(502, 'Dịch vụ thử đồ trả về ảnh không đọc được.') from None


def create_app(settings: Settings | None = None, *, runner: Runner | None = None):
    settings = settings or Settings()
    run = runner or space_runner(settings)
    app = FastAPI(title='Try-On (IDM-VTON)', version='3.0.0')

    async def authenticated(key: Annotated[str | None, Depends(service_key)]):
        internal = settings.internal_service_token.get_secret_value()
        if internal and (key is None or not secrets.compare_digest(key, internal)):
            raise HTTPException(401, 'X-Service-Key không đúng.')

    @app.get('/health')
    async def health():
        return {'status': 'ok', 'service': 'tryon-service', 'engine': settings.tryon_space}

    @app.post('/api/try-on', dependencies=[Depends(authenticated)])
    async def try_on(request: Request, person: Annotated[UploadFile, File()], garment: Annotated[UploadFile, File()]):
        with tempfile.TemporaryDirectory() as tmp:
            folder = Path(tmp)
            person_path = await save_upload(person, 'person', folder)
            garment_path = await save_upload(garment, 'garment', folder)
            try:
                output = await asyncio.wait_for(run_in_threadpool(run, person_path, garment_path),
                                                settings.timeout_seconds)
            except asyncio.TimeoutError:
                raise HTTPException(504, 'Tạo ảnh quá thời gian chờ (Space đang bận), thử lại sau.') from None
            except Exception as e:  # lỗi từ Space: hết hạn mức GPU, Space đang ngủ/khởi động, mất mạng...
                raise HTTPException(503, f'Dịch vụ thử đồ đang bận hoặc hết hạn mức: {str(e)[:200]}',
                                    headers={'Retry-After': '30'}) from None
        if not output or not Path(output).is_file():
            raise HTTPException(502, 'Dịch vụ thử đồ không trả về ảnh.')
        png = to_png(Path(output).read_bytes())
        if 'image/png' in request.headers.get('accept', ''):
            return Response(png, media_type='image/png', headers={'Cache-Control': 'no-store'})
        return {'mimeType': 'image/png', 'image': base64.b64encode(png).decode()}

    return app


app = create_app()
