import base64
import time
from pathlib import Path

from fastapi.testclient import TestClient
from PIL import Image

from app import Settings, create_app

FILES = {'person': ('p.png', b'person-bytes', 'image/png'),
         'garment': ('g.jpg', b'garment-bytes', 'image/jpeg')}
PNG = b'\x89PNG\r\n\x1a\n' + b'fake-png-body'


def client(runner, **kw):
    return TestClient(create_app(Settings(**kw), runner=runner))


def test_try_on_returns_base64(tmp_path):
    out = tmp_path / 'result.png'
    out.write_bytes(PNG)

    def runner(person, garment):
        assert Path(person).read_bytes() == b'person-bytes'
        assert Path(garment).read_bytes() == b'garment-bytes'
        return str(out)

    r = client(runner).post('/api/try-on', files=FILES)
    assert r.status_code == 200
    assert r.json() == {'mimeType': 'image/png', 'image': base64.b64encode(PNG).decode()}


def test_android_gets_raw_png(tmp_path):
    out = tmp_path / 'result.png'
    out.write_bytes(PNG)
    r = client(lambda p, g: str(out)).post('/api/try-on', files=FILES, headers={'Accept': 'image/png, application/json'})
    assert r.status_code == 200 and r.headers['content-type'] == 'image/png' and r.content == PNG


def test_non_png_result_is_converted(tmp_path):
    out = tmp_path / 'result.webp'
    Image.new('RGB', (4, 4), 'red').save(out, format='WEBP')
    r = client(lambda p, g: str(out)).post('/api/try-on', files=FILES, headers={'Accept': 'image/png'})
    assert r.status_code == 200 and r.content.startswith(b'\x89PNG')


def test_space_error_is_503():
    def runner(person, garment):
        raise RuntimeError('You have exceeded your GPU quota')
    r = client(runner).post('/api/try-on', files=FILES)
    assert r.status_code == 503 and 'GPU quota' in r.json()['detail']


def test_timeout_is_504():
    r = client(lambda p, g: time.sleep(11), timeout_seconds=10).post('/api/try-on', files=FILES)
    assert r.status_code == 504


def test_rejects_bad_type():
    bad = {**FILES, 'person': ('a.txt', b'x', 'text/plain')}
    assert client(lambda p, g: '').post('/api/try-on', files=bad).status_code == 400


def test_service_key():
    c = client(lambda p, g: '', internal_service_token='s')
    assert c.post('/api/try-on', files=FILES).status_code == 401
