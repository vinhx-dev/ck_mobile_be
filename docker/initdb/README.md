Đặt file .sql (vd. dump dữ liệu mẫu) vào đây. Postgres chạy chúng theo thứ tự tên file,
CHỈ ở lần khởi động đầu tiên (khi volume pgdata còn trống).
Muốn nạp lại: docker compose down -v  (XÓA hết dữ liệu) rồi up lại.
