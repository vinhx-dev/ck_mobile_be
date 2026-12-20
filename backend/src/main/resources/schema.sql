-- Tìm kiếm không phân biệt dấu ("ao thun" khớp "Áo thun"): bỏ dấu bằng unaccent().
CREATE EXTENSION IF NOT EXISTS unaccent
^;

-- Ảnh gắn cờ dùng cho AI (tìm kiếm bằng ảnh + thử đồ). Tạo sẵn ở đây (không đợi Hibernate) để
-- trigger của embedding-worker luôn thấy cột này.
ALTER TABLE IF EXISTS products ADD COLUMN IF NOT EXISTS ai_image TEXT
^;

-- Chạy mỗi lần khởi động, trước Hibernate. Chuyển products.image từ TEXT (1 link) sang jsonb (mảng link).
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_name = 'products' AND column_name = 'image' AND data_type = 'text') THEN
        -- Trigger của embedding-worker phụ thuộc cột image; worker tự tạo lại khi khởi động.
        DROP TRIGGER IF EXISTS product_image_before_update ON products;
        DROP TRIGGER IF EXISTS product_changed_notify ON products;
        ALTER TABLE products ALTER COLUMN image TYPE jsonb USING
            CASE WHEN image IS NULL OR btrim(image) = '' THEN '[]'::jsonb
                 ELSE jsonb_build_array(btrim(image)) END;
    END IF;
END $$
^;
