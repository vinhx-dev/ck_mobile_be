package com.example.ecom.backend.dto.order.response;

import com.example.ecom.backend.entity.order.Order;
import com.example.ecom.backend.entity.order.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrderResponse(
        Long id,
        Long productId,
        String name,
        String image,
        String size,
        BigDecimal unitPrice,
        Integer quantity,
        BigDecimal totalPrice,
        OrderStatus status,
        LocalDateTime createdAt
) {
    public static OrderResponse fromEntity(Order o) {
        return new OrderResponse(o.getId(), o.getProductId(), o.getProductName(), o.getProductImage(), o.getSize(),
                o.getUnitPrice(), o.getQuantity(), o.getTotalPrice(), o.getStatus(), o.getCreatedAt());
    }
}
