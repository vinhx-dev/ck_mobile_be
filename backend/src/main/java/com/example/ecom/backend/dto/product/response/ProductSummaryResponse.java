package com.example.ecom.backend.dto.product.response;

import com.example.ecom.backend.entity.product.Product;
import com.fasterxml.jackson.annotation.JsonRawValue;

import java.math.BigDecimal;
import java.util.List;

/** Dạng rút gọn cho trang chủ, tìm kiếm và danh sách admin: id, tên, giá, ảnh, tồn kho, lượt bán, danh mục, size, forAI. */
public record ProductSummaryResponse(
        Long id,
        String name,
        BigDecimal price,
        List<String> image,
        Integer quantity,
        Integer soldCount,
        Long categoryId,
        String categoryName,
        List<String> size,
        @JsonRawValue String forAI
) {
    public static ProductSummaryResponse fromEntity(Product p) {
        return new ProductSummaryResponse(
                p.getId(),
                p.getName(),
                p.getPrice(),
                p.getImage() == null ? List.of() : p.getImage(),
                p.getQuantity(),
                p.getSoldCount(),
                p.getCategory() == null ? null : p.getCategory().getId(),
                p.getCategory() == null ? null : p.getCategory().getName(),
                p.getSize() == null ? List.of() : p.getSize(),
                p.getForAI()
        );
    }
}
