package com.example.ecom.backend.dto.common;

import com.example.ecom.backend.exception.ApiException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;

/**
 * Tham số phân trang dùng chung cho mọi API trả danh sách (bind từ query string):
 * ?paginationType=offset|cursor&page=0&size=20&cursor=...
 * - offset: dùng page (bắt đầu từ 0), có totalItems/totalPages.
 * - cursor: dùng cursor (lấy từ nextCursor của lần gọi trước; lần đầu bỏ trống), hợp cho infinite scroll.
 */
public record PageParams(String paginationType, Integer page, Integer size, String cursor) {

    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    public enum Type { OFFSET, CURSOR }

    public Type type() {
        if (paginationType == null || paginationType.isBlank()) {
            return Type.OFFSET;
        }
        return switch (paginationType.trim().toLowerCase(Locale.ROOT)) {
            case "offset" -> Type.OFFSET;
            case "cursor" -> Type.CURSOR;
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "paginationType chỉ nhận offset hoặc cursor");
        };
    }

    public boolean isCursor() {
        return type() == Type.CURSOR;
    }

    public int pageNumber() {
        if (page == null) return 0;
        if (page < 0) throw new ApiException(HttpStatus.BAD_REQUEST, "page không được âm");
        return page;
    }

    public int pageSize() {
        if (size == null) return DEFAULT_SIZE;
        if (size < 1 || size > MAX_SIZE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "size phải từ 1 đến " + MAX_SIZE);
        }
        return size;
    }

    /** Id cuối cùng của trang trước (null = trang đầu). */
    public Long cursorId() {
        if (cursor == null || cursor.isBlank()) return null;
        try {
            return Long.valueOf(new String(Base64.getUrlDecoder().decode(cursor.trim()), StandardCharsets.UTF_8));
        } catch (IllegalArgumentException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "cursor không hợp lệ");
        }
    }

    public static String encodeCursor(Long id) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(String.valueOf(id).getBytes(StandardCharsets.UTF_8));
    }

    /** Offset: trang page, kích thước size (thứ tự do câu query quyết định). */
    public Pageable offsetPageable() {
        return PageRequest.of(pageNumber(), pageSize());
    }

    /** Cursor: lấy dư 1 dòng để biết còn trang sau hay không. */
    public Pageable cursorPageable() {
        return PageRequest.of(0, pageSize() + 1);
    }

    /** Dùng cho API không hỗ trợ cursor. */
    public PageParams requireOffset() {
        if (isCursor()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "API này chỉ hỗ trợ paginationType=offset");
        }
        return this;
    }
}
