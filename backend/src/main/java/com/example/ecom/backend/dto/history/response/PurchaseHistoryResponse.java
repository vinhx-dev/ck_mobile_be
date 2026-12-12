package com.example.ecom.backend.dto.history.response;

import com.example.ecom.backend.entity.history.PurchaseHistory;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PurchaseHistoryResponse(
        Long id,
        Long orderId,
        Long productId,
        String name,
        String image,
        String size,
        BigDecimal unitPrice,
        Integer quantity,
        BigDecimal totalPrice,
        LocalDateTime purchasedAt
) {
    public static PurchaseHistoryResponse fromEntity(PurchaseHistory h) {
        return new PurchaseHistoryResponse(h.getId(), h.getOrderId(), h.getProductId(), h.getProductName(),
                h.getProductImage(), h.getSize(), h.getUnitPrice(), h.getQuantity(), h.getTotalPrice(),
                h.getPurchasedAt());
    }
}
