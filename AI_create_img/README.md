# Dịch vụ thử áo DM-VTON (GPU local)

Backend FastAPI nhận ảnh người + ảnh áo, chạy model DM-VTON trên GPU NVIDIA của máy và trả ảnh PNG.

Luồng xử lý: client → `app.py` (cổng 8081) → `model_api.py` trên GPU (cổng 8000) → ảnh PNG → client.

## Yêu cầu

Linux, GPU NVIDIA có driver (CUDA 12+), Python 3, git. Đã kiểm chứng trên Quadro M620 2GB.

## Khởi động

```bash
# Khóa nội bộ relay <-> model lấy từ TRYON_MODEL_TOKEN trong be/.env (để trống = local-dev-token)
./run-local.sh              # model + relay ở 127.0.0.1:8081
./run-local.sh --lan        # cho thiết bị cùng mạng LAN gọi tới
./run-local.sh --model-only # chỉ chạy API model ở cổng 8000
```

Lần đầu script tự tạo `.dmvton-env/` (Python 3.10, PyTorch 2.7.1 cu126, CuPy), clone DM-VTON
và tải trọng số vào `.dmvton/` (~3–4GB). Log model: `.dmvton/dmvton-api.log`.

Mở `http://127.0.0.1:8081/docs` để thử API. Android Emulator dùng `http://10.0.2.2:8081/`.
Sau khi sửa `be/.env`, dừng bằng Ctrl+C rồi chạy lại.

## API

| Endpoint | Chức năng |
| --- | --- |
| `GET /health` | Kiểm tra dịch vụ và trạng thái cấu hình. |
| `GET /ready` | Gọi `/health` của model, xác nhận `model_ready=true`. |
| `POST /api/try-on` | Gửi hai file `person` và `garment` bằng multipart/form-data; nhận `image/png`. |

Trong Swagger, gọi `/ready`, sau đó mở `/api/try-on` → **Try it out** → chọn
hai ảnh → **Execute**. API nhận file JPG/PNG, không nhận JSON Base64 hay productId.

Mỗi ảnh đầu vào tối đa 10 MiB, 20 triệu pixel, cạnh tối đa 8192 pixel;
tổng dữ liệu tải lên tối đa 22 MiB. PNG trong suốt được giữ nguyên khi chuyển tiếp.
Ảnh kết quả tối đa 16 MiB. Dịch vụ không chủ động lưu ảnh và không dùng cơ sở dữ liệu.

Mặc định không yêu cầu đăng nhập. Nếu đặt `TRYON_SERVICE_KEY` trong `be/.env`,
client phải gửi header `X-Service-Key` tương ứng khi gọi `/ready` và `/api/try-on`.
Trong Swagger, nhập khóa qua nút **Authorize**. Khóa này độc lập với `TRYON_MODEL_TOKEN`.

model cần nhận `person` và `garment`, kiểm tra header `X-API-Key`, trả ảnh PNG;
endpoint `/health` của model cần trả JSON có `model_ready: true` khi sẵn sàng.

| HTTP | Ý nghĩa |
| --- | --- |
| 400/422 | Thiếu ảnh hoặc ảnh không hợp lệ. |
| 401 | Thiếu hoặc sai khóa dịch vụ nội bộ khi đã cấu hình. |
| 413 | Ảnh hoặc tổng dữ liệu quá lớn. |
| 502 | Sai URL/khóa model hoặc model trả kết quả không hợp lệ. |
| 503 | Thiếu cấu hình, model chưa sẵn sàng, mất kết nối hoặc đang có lượt xử lý khác. |
| 504 | model xử lý quá thời gian chờ. |

Dịch vụ không tự gửi lại yêu cầu tạo ảnh khi hết thời gian chờ.

## Kiểm tra

```bash
.venv-unix/bin/python -m pip install -r requirements-dev.txt
.venv-unix/bin/python -m pytest -q
```

Các bài kiểm tra dùng API model mô phỏng và không cần GPU.
