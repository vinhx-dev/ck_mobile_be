package com.example.ecom.backend.dto.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/**
 * Cấu trúc data chung cho mọi API trả danh sách.
 * offset: page, totalItems, totalPages; cursor: nextCursor (null = hết dữ liệu).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PageResponse<T>(
        List<T> items,
        String paginationType,
        int size,
        boolean hasNext,
        Integer page,
        Long totalItems,
        Integer totalPages,
        String nextCursor
) {

    public static <E, T> PageResponse<T> ofPage(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(page.getContent().stream().map(mapper).toList(), "offset",
                page.getSize(), page.hasNext(), page.getNumber(), page.getTotalElements(), page.getTotalPages(), null);
    }

    /** rows được lấy dư 1 dòng (size + 1) để xác định hasNext. */
    public static <E, T> PageResponse<T> ofCursor(List<E> rows, int size, Function<E, Long> idOf, Function<E, T> mapper) {
        boolean hasNext = rows.size() > size;
        List<E> content = hasNext ? rows.subList(0, size) : rows;
        String next = hasNext ? PageParams.encodeCursor(idOf.apply(content.get(content.size() - 1))) : null;
        return new PageResponse<>(content.stream().map(mapper).toList(), "cursor",
                size, hasNext, null, null, null, next);
    }
}
