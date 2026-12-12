# Chạy toàn bộ hệ thống bằng Docker

Cần: Docker Desktop (Windows/Mac) hoặc Docker Engine + Compose (Linux). Không bắt buộc GPU.

```bash
cp .env.example .env      # điền giá trị (xem chú thích trong file)
docker compose up -d --build
```

Lần đầu build mất 10–20 phút (tải torch, model CLIP, DM-VTON). Các lần sau chạy ngay.

Mọi thứ đi qua **1 cửa là gateway nginx** (`docker/nginx.conf`), cổng 8000:

| Dịch vụ | Trên máy này | Qua ngrok |
|---|---|---|
| Backend Spring | http://localhost:8000/api/ | https://DOMAIN/api/ |
| Tìm kiếm bằng ảnh | http://localhost:8000/search/docs | https://DOMAIN/search/ |
| Thử đồ (tạo ảnh) | http://localhost:8000/tryon/docs | https://DOMAIN/tryon/api/ |
| Kiểm tra gateway | http://localhost:8000/health | https://DOMAIN/health |
| PostgreSQL | localhost:5433 (chỉ máy này) | không public |

## Public ra internet bằng ngrok
1. Lấy authtoken và tạo 1 domain tĩnh miễn phí trên dashboard.ngrok.com.
2. Trong `.env` điền `NGROK_AUTHTOKEN`, `NGROK_DOMAIN`, và đặt `COMPOSE_PROFILES=ngrok`.
3. `docker compose up -d`. Xem request tại http://localhost:4040.

## Trỏ app Android (`ecom_app/local.properties`, rồi build lại app)
```properties
# Qua ngrok:
api.baseUrl=https://DOMAIN/api/
imageSearch.baseUrl=https://DOMAIN/search/
tryOn.baseUrl=https://DOMAIN/tryon/api/
# Hoặc emulator trên cùng máy: thay https://DOMAIN bằng http://10.0.2.2:8000
```

## GPU NVIDIA (tùy chọn, nhanh hơn ~4 lần)
Cài NVIDIA Container Toolkit, rồi:
```bash
docker compose -f docker-compose.yml -f docker-compose.gpu.yml up -d --build
```
Không có GPU thì model thử đồ tự chạy bằng CPU (~1 giây/ảnh).

## Lệnh hay dùng
```bash
docker compose ps                 # trạng thái
docker compose logs -f backend    # xem log
docker compose down               # dừng (giữ dữ liệu)
docker compose down -v            # dừng + XÓA dữ liệu DB
```
Dữ liệu mẫu: đặt file `.sql` vào `docker/initdb/` (chỉ chạy khi DB còn trống).
