package com.example.ecom.backend.dto.product.response;

import com.example.ecom.backend.entity.product.Product;
import com.fasterxml.jackson.annotation.JsonRawValue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Dữ liệu đầy đủ (kể cả forAI), chỉ dùng cho admin. */
public record ProductResponse(
        Long id,
        String name,
        BigDecimal price,
        String description,
        Integer quantity,
        Integer soldCount,
        List<String> image,
        /** Ảnh dùng cho AI (thử đồ, tìm kiếm bằng ảnh); null nếu sản phẩm chưa có ảnh. */
        String aiImage,
        List<String> size,
        Long categoryId,
        String categoryName,
        /* Đã là chuỗi JSON hợp lệ nên ghi thẳng ra response dưới dạng JSON. */
        @JsonRawValue String forAI,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static ProductResponse fromEntity(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getPrice(),
                product.getDescription(),
                product.getQuantity(),
                product.getSoldCount(),
                product.getImage() == null ? List.of() : product.getImage(),
                product.getEffectiveAiImage(),
                product.getSize() == null ? List.of() : product.getSize(),
                product.getCategory() == null ? null : product.getCategory().getId(),
                product.getCategory() == null ? null : product.getCategory().getName(),
                product.getForAI(),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}
