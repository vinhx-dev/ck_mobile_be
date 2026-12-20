package com.example.ecom.backend.dto.admin.response;

import com.example.ecom.backend.entity.product.Product;

import java.math.BigDecimal;

public record TopProductResponse(Long id, String name, String image, BigDecimal price, Integer soldCount, Integer quantity) {
    public static TopProductResponse fromEntity(Product p) {
        return new TopProductResponse(p.getId(), p.getName(), p.getMainImage(), p.getPrice(), p.getSoldCount(), p.getQuantity());
    }
}
