# Dịch vụ thử đồ (IDM-VTON)

FastAPI nhận ảnh người + ảnh áo, gọi model **IDM-VTON** trên Hugging Face Space
[`yisol/IDM-VTON`](https://huggingface.co/spaces/yisol/IDM-VTON) (miễn phí), trả ảnh kết quả base64.
Model tự tạo mặt nạ vùng áo nên ảnh người **không cần xoá phông**.

Dùng cho demo: Space miễn phí có hạn mức GPU theo ngày, có thể phải xếp hàng; mỗi ảnh mất khoảng 1 phút.

## Cấu hình (be/.env)

| Biến | Ý nghĩa |
| --- | --- |
| `HF_TOKEN` | Tùy chọn. Token Hugging Face (https://huggingface.co/settings/tokens) để tăng hạn mức GPU |
| `TRYON_SERVICE_KEY` | Tùy chọn: nếu đặt, client phải gửi header `X-Service-Key` |

Biến nâng cao (mặc định đã ổn): `TRYON_SPACE`, `GARMENT_DESCRIPTION`, `DENOISE_STEPS` (20–40), `SEED`, `TIMEOUT_SECONDS` (180).

## Chạy local

```bash
python3 -m venv .venv && .venv/bin/pip install -r requirements.txt
.venv/bin/uvicorn app:app --port 8081
```

## API

`POST /api/try-on` — multipart/form-data với hai file `person`, `garment` (JPG/PNG/WEBP, tối đa 10 MiB).
Gửi header `Accept: image/png` (app Android) để nhận thẳng file PNG; không có thì nhận JSON:

Phản hồi:
```json
{ "mimeType": "image/png", "image": "<base64>" }
```

`GET /health` — trạng thái dịch vụ.

| HTTP | Ý nghĩa |
| --- | --- |
| 400 | Ảnh rỗng hoặc sai định dạng |
| 401 | Sai `X-Service-Key` |
| 413 | Ảnh quá 10 MiB |
| 502 | Space không trả về ảnh |
| 503 | Space hết hạn mức GPU, đang khởi động hoặc mất kết nối (thông báo kèm lý do) |
| 504 | Quá thời gian chờ |

## Kiểm tra

```bash
.venv/bin/pip install -r requirements-dev.txt && .venv/bin/python -m pytest -q
```
