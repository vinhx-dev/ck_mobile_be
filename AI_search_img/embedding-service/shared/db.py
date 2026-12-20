"""Hàm dùng chung đọc/ghi PostgreSQL mobile_ck cho cột products.for_ai (jsonb)."""
import json
import os

import psycopg

DATABASE_URL = os.environ.get("DATABASE_URL")
if not DATABASE_URL:
    raise RuntimeError("Thiếu biến môi trường DATABASE_URL (docker-compose tự truyền từ be/.env).")
EMPTY_AUTO_JSON = '{"embedding": [], "category": "", "sub_category": "", "primary_color": ""}'

_ENSURE_ITEM_SQL = """
CASE
    WHEN {col} IS NULL OR NOT ({col} ? 'item') OR jsonb_typeof({col}->'item') <> 'object'
    THEN COALESCE({col}, '{{}}'::jsonb) || '{{"item": {{}}}}'::jsonb
    ELSE {col}
END
"""


def connect():
    return psycopg.connect(DATABASE_URL, autocommit=True)


# Ảnh dùng cho AI: ảnh admin gắn cờ (ai_image) nếu còn trong danh sách, không thì ảnh đại diện image[0].
def ai_image_sql(row: str) -> str:
    return f"(CASE WHEN {row}.ai_image IS NOT NULL AND {row}.image ? {row}.ai_image THEN {row}.ai_image ELSE {row}.image->>0 END)"


def setup_triggers(conn):
    """Tạo trigger trên bảng products: khi đổi ảnh dùng cho AI chỉ reset item.auto (giữ nguyên item.manual) và báo worker."""
    ensure_new = _ENSURE_ITEM_SQL.format(col="NEW.for_ai")
    old_ai, new_ai = ai_image_sql("OLD"), ai_image_sql("NEW")
    conn.execute(f"""
        -- Dọn trigger cũ nếu có
        DROP TRIGGER IF EXISTS order_image_changed ON order_images;
        DROP TRIGGER IF EXISTS order_inserted_notify ON orders;

        CREATE OR REPLACE FUNCTION product_image_before_update() RETURNS trigger AS $$
        BEGIN
            IF {old_ai} IS DISTINCT FROM {new_ai} THEN
                NEW.for_ai := jsonb_set(
                    {ensure_new},
                    '{{item,auto}}',
                    '{EMPTY_AUTO_JSON}'::jsonb,
                    true
                );
            END IF;
            RETURN NEW;
        END;
        $$ LANGUAGE plpgsql;

        DROP TRIGGER IF EXISTS product_image_before_update ON products;
        CREATE TRIGGER product_image_before_update
            BEFORE UPDATE OF image, ai_image ON products
            FOR EACH ROW EXECUTE FUNCTION product_image_before_update();

        CREATE OR REPLACE FUNCTION product_changed_notify() RETURNS trigger AS $$
        BEGIN
            IF TG_OP = 'INSERT' OR (TG_OP = 'UPDATE' AND {old_ai} IS DISTINCT FROM {new_ai}) THEN
                PERFORM pg_notify('product_changed', NEW.id::text);
            END IF;
            RETURN NULL;
        END;
        $$ LANGUAGE plpgsql;

        DROP TRIGGER IF EXISTS product_changed_notify ON products;
        CREATE TRIGGER product_changed_notify
            AFTER INSERT OR UPDATE OF image, ai_image ON products
            FOR EACH ROW EXECUTE FUNCTION product_changed_notify();
    """)


def get_unprocessed(conn):
    """Danh sách (product_id, ảnh dùng cho AI) có for_ai.item.auto rỗng hoặc thiếu thông tin."""
    auto = "p.for_ai->'item'->'auto'"
    return conn.execute(
        f"""
        SELECT p.id, {ai_image_sql('p')}
        FROM products p
        WHERE COALESCE({auto}->>'error', '') = ''
          AND (
            p.for_ai IS NULL
            OR p.for_ai->'item' IS NULL
            OR {auto} IS NULL
            OR jsonb_typeof({auto}->'embedding') <> 'array'
            OR jsonb_array_length({auto}->'embedding') = 0
            OR COALESCE({auto}->>'category', '') = ''
            OR COALESCE({auto}->>'sub_category', '') = ''
            OR COALESCE({auto}->>'primary_color', '') = ''
          )
        ORDER BY p.id
        """
    ).fetchall()


def save_auto(conn, product_id: int, auto_data: dict):
    """Cập nhật products.for_ai.item.auto, giữ nguyên hoàn toàn item.manual."""
    ensure_col = _ENSURE_ITEM_SQL.format(col="for_ai")
    conn.execute(
        f"""
        UPDATE products
        SET for_ai = jsonb_set(
            {ensure_col},
            '{{item,auto}}',
            %s::jsonb,
            true
        )
        WHERE id = %s
        """,
        (json.dumps(auto_data, ensure_ascii=False), product_id),
    )


def save_error(conn, product_id: int, error_msg: str):
    """Đánh dấu lỗi trong item.auto (giữ nguyên manual) để tránh lặp vô hạn."""
    save_auto(
        conn,
        product_id,
        {
            "embedding": [],
            "category": "",
            "sub_category": "",
            "primary_color": "",
            "error": error_msg[:300],
        },
    )


def get_all_vectors(conn):
    """Danh sách (id, embedding) của các product đã có vector."""
    auto = "p.for_ai->'item'->'auto'"
    return conn.execute(
        f"""
        SELECT p.id, {auto}->'embedding'
        FROM products p
        WHERE jsonb_typeof({auto}->'embedding') = 'array'
          AND jsonb_array_length({auto}->'embedding') > 0
        """
    ).fetchall()
