package com.example.ecom.backend.dto.product.response;

import com.example.ecom.backend.entity.product.Product;
import com.fasterxml.jackson.annotation.JsonRawValue;

import java.math.BigDecimal;

/** Dạng rút gọn cho trang chủ và tìm kiếm: id, tên, giá, ảnh, tồn kho, lượt bán, forAI. */
public record ProductSummaryResponse(
        Long id,
        String name,
        BigDecimal price,
        String image,
        Integer quantity,
        Integer soldCount,
        @JsonRawValue String forAI
) {
    public static ProductSummaryResponse fromEntity(Product p) {
        return new ProductSummaryResponse(
                p.getId(),
                p.getName(),
                p.getPrice(),
                p.getImage(),
                p.getQuantity(),
                p.getSoldCount(),
                p.getForAI()
        );
    }
}
