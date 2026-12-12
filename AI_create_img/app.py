"""API relay: nhận hai ảnh, kiểm tra rồi chuyển đến service model DM-VTON (MODEL_URL) và trả PNG."""
from __future__ import annotations

import asyncio
from contextlib import asynccontextmanager
from dataclasses import dataclass
from io import BytesIO
from pathlib import Path
import secrets
from time import perf_counter
from typing import Annotated
from urllib.parse import urlsplit

import anyio
import httpx
from fastapi import Depends, FastAPI, File, HTTPException, UploadFile
from fastapi.responses import Response
from fastapi.security import APIKeyHeader
from PIL import Image, UnidentifiedImageError
from pydantic import Field, SecretStr, field_validator
from pydantic_settings import BaseSettings, SettingsConfigDict
from starlette.concurrency import run_in_threadpool

ROOT = Path(__file__).resolve().parent
MAX_FILE_BYTES = 10 * 1024 * 1024
MAX_RESULT_BYTES = 16 * 1024 * 1024
MAX_BODY_BYTES = 22 * 1024 * 1024
MAX_PIXELS = 20_000_000


class Settings(BaseSettings):
    # Đọc từ biến môi trường (docker-compose truyền từ be/.env)
    model_config = SettingsConfigDict(extra='ignore')
    model_url: str = ''
    model_token: SecretStr = SecretStr('')
    model_timeout_seconds: float = Field(default=180, ge=1, le=600)
    internal_service_token: SecretStr = SecretStr('')

    @field_validator('model_url')
    @classmethod
    def valid_url(cls, value: str):
        value = value.strip()
        if not value:
            return value
        parts = urlsplit(value)
        if (parts.scheme not in ('http', 'https') or not parts.hostname or
                parts.username or parts.password or parts.query or parts.fragment):
            raise ValueError('Use an HTTP(S) URL without credentials, query or fragment.')
        return value.rstrip('/')


class BodyLimitMiddleware:
    """Bound multipart bodies, including chunked bodies, before form parsing."""
    def __init__(self, app):
        self.app = app

    async def __call__(self, scope, receive, send):
        if scope['type'] != 'http' or scope['method'] != 'POST':
            return await self.app(scope, receive, send)
        headers = dict(scope.get('headers', []))
        try:
            length = int(headers.get(b'content-length', b'0'))
        except ValueError:
            return await Response(status_code=400)(scope, receive, send)
        if length < 0 or length > MAX_BODY_BYTES:
            return await Response(status_code=413)(scope, receive, send)
        received = 0

        async def limited_receive():
            nonlocal received
            message = await receive()
            if message['type'] == 'http.request':
                received += len(message.get('body', b''))
                if received > MAX_BODY_BYTES:
                    raise HTTPException(413, 'Tổng dữ liệu tải lên tối đa 22 MiB.')
            return message

        await self.app(scope, limited_receive, send)


@dataclass(frozen=True)
class Photo:
    data: bytes
    mime: str
    extension: str


def validate_photo(data: bytes, name: str, *, result: bool = False) -> Photo:
    limit = MAX_RESULT_BYTES if result else MAX_FILE_BYTES
    if not data:
        raise HTTPException(400, f'{name}: ảnh rỗng.')
    if len(data) > limit:
        raise HTTPException(413, f'{name}: vượt dung lượng cho phép.')
    try:
        with Image.open(BytesIO(data)) as image:
            formats = {'PNG'} if result else {'JPEG', 'PNG'}
            if image.format not in formats:
                raise HTTPException(400, f'{name}: cần ảnh JPG hoặc PNG hợp lệ.')
            if image.width * image.height > MAX_PIXELS or max(image.size) > 8192:
                raise HTTPException(413, f'{name}: ảnh quá lớn; tối đa 20 triệu pixel và cạnh 8192 pixel.')
            image.verify()
            mime = 'image/png' if image.format == 'PNG' else 'image/jpeg'
        return Photo(data=data, mime=mime, extension='.png' if mime == 'image/png' else '.jpg')
    except (UnidentifiedImageError, OSError, ValueError, SyntaxError):
        raise HTTPException(400, f'{name}: không đọc được ảnh.') from None
    except Image.DecompressionBombError:
        raise HTTPException(413, f'{name}: ảnh quá lớn.') from None


service_key = APIKeyHeader(name='X-Service-Key', auto_error=False)


def create_app(settings: Settings | None = None, *, transport: httpx.AsyncBaseTransport | None = None):
    settings = settings or Settings()

    @asynccontextmanager
    async def lifespan(app):
        # No model or GPU dependencies are loaded in this service.
        async with httpx.AsyncClient(
            transport=transport, follow_redirects=False,
            limits=httpx.Limits(max_connections=8, max_keepalive_connections=4),
            timeout=httpx.Timeout(settings.model_timeout_seconds, connect=5, pool=5),
            trust_env=False,
        ) as client:
            app.state.client = client
            app.state.capacity = anyio.CapacityLimiter(1)
            yield

    app = FastAPI(title='Try-On Relay', version='1.0.0', lifespan=lifespan,
        description='Nhận hai ảnh, gửi đến service model và trả ảnh PNG.')
    app.add_middleware(BodyLimitMiddleware)

    async def authenticated(
        key: Annotated[str | None, Depends(service_key)],
    ):
        internal = settings.internal_service_token.get_secret_value()
        if internal and (key is None or not secrets.compare_digest(key, internal)):
            raise HTTPException(401, 'X-Service-Key không đúng.')

    def configured():
        if not settings.model_url or not settings.model_token.get_secret_value():
            raise HTTPException(503, 'Thiếu MODEL_URL hoặc MODEL_TOKEN. Kiểm tra TRYON_MODEL_TOKEN trong be/.env.')

    async def read_bounded(response: httpx.Response, limit: int):
        data = bytearray()
        async for chunk in response.aiter_bytes(chunk_size=65536):
            if len(data) + len(chunk) > limit:
                raise HTTPException(502, 'Phản hồi từ model vượt kích thước cho phép.')
            data.extend(chunk)
        return bytes(data)

    @app.get('/health')
    async def health():
        return {'status': 'ok', 'service': 'tryon-service',
                'model_configured': bool(settings.model_url and settings.model_token.get_secret_value())}

    @app.get('/ready', dependencies=[Depends(authenticated)])
    async def ready():
        configured()
        parsed = urlsplit(settings.model_url)
        # Model expose /health ở gốc, không nằm dưới /api/try-on.
        url = f'{parsed.scheme}://{parsed.netloc}/health'
        try:
            response = await app.state.client.get(url, timeout=5,
                headers={'ngrok-skip-browser-warning': 'true',
                         'X-API-Key': settings.model_token.get_secret_value()})
            data = response.json()
            if response.status_code != 200 or data.get('model_ready') is not True:
                raise ValueError()
            return {'status': 'ready', 'model': 'ready', 'gpu': data.get('gpu')}
        except (httpx.RequestError, ValueError, AttributeError):
            raise HTTPException(503, 'Model chưa sẵn sàng (đang nạp hoặc lỗi). Xem: docker compose logs tryon-model.') from None

    @app.post('/api/try-on', dependencies=[Depends(authenticated)], response_class=Response,
              responses={200: {'content': {'image/png': {}}}})
    async def try_on(person: Annotated[UploadFile, File()], garment: Annotated[UploadFile, File()]):
        configured()
        try:
            app.state.capacity.acquire_nowait()
        except anyio.WouldBlock:
            raise HTTPException(503, 'Đang xử lý một ảnh khác. Thử lại khi lượt trước hoàn tất.',
                                headers={'Retry-After': '3'}) from None
        started = perf_counter()
        try:
            person_photo = await run_in_threadpool(validate_photo, await person.read(MAX_FILE_BYTES + 1), 'person')
            garment_photo = await run_in_threadpool(validate_photo, await garment.read(MAX_FILE_BYTES + 1), 'garment')
            # Forward original bytes to retain garment PNG alpha. Do not retry
            # inference automatically: a timeout may occur after GPU work began.
            parts = {
                'person': ('person' + person_photo.extension, person_photo.data, person_photo.mime),
                'garment': ('garment' + garment_photo.extension, garment_photo.data, garment_photo.mime),
            }
            async with asyncio.timeout(settings.model_timeout_seconds):
                async with app.state.client.stream('POST', settings.model_url,
                    headers={'X-API-Key': settings.model_token.get_secret_value(),
                             'Accept': 'image/png', 'ngrok-skip-browser-warning': 'true'}, files=parts) as upstream:
                    if upstream.status_code != 200:
                        if upstream.status_code in (401, 403):
                            raise HTTPException(502, 'Khóa model không khớp. Kiểm tra TRYON_MODEL_TOKEN trong be/.env.')
                        if upstream.status_code in (400, 413, 422):
                            raise HTTPException(upstream.status_code, 'Model từ chối ảnh. Kiểm tra ảnh người và ảnh áo.')
                        if upstream.status_code in (429, 503):
                            raise HTTPException(503, 'Model đang bận hoặc chưa sẵn sàng.', headers={'Retry-After':'3'})
                        raise HTTPException(502, 'Không gọi được service model.')
                    if not upstream.headers.get('content-type', '').split(';')[0].strip() == 'image/png':
                        raise HTTPException(502, 'Model không trả ảnh PNG. Kiểm tra MODEL_URL.')
                    data = await read_bounded(upstream, MAX_RESULT_BYTES)
                    inference_ms = upstream.headers.get('X-Inference-Ms')
            try:
                await run_in_threadpool(validate_photo, data, 'result', result=True)
            except HTTPException:
                raise HTTPException(502, 'Model trả dữ liệu ảnh PNG không hợp lệ.') from None
            headers = {'Cache-Control': 'no-store',
                       'X-Total-Ms': f'{(perf_counter() - started) * 1000:.1f}'}
            if inference_ms:
                try:
                    value = float(inference_ms)
                    if 0 <= value <= 600_000:
                        headers['X-Inference-Ms'] = f'{value:.1f}'
                except ValueError:
                    pass
            return Response(data, media_type='image/png', headers=headers)
        except (httpx.TimeoutException, TimeoutError):
            raise HTTPException(504, 'Model xử lý quá thời gian chờ. Thử lại sau.') from None
        except httpx.RequestError:
            raise HTTPException(503, 'Mất kết nối tới service model.') from None
        finally:
            app.state.capacity.release()
            await person.close()
            await garment.close()

    return app


app = create_app()
