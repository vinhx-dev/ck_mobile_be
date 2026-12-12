package com.example.ecom.backend.dto.admin.response;

import com.example.ecom.backend.entity.order.Order;
import com.example.ecom.backend.entity.order.OrderStatus;
import com.example.ecom.backend.entity.user.User;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Đơn hàng cho admin: kèm thông tin người nhận để giao hàng. */
public record AdminOrderResponse(
        Long id,
        Long productId,
        String name,
        String image,
        String size,
        BigDecimal unitPrice,
        Integer quantity,
        BigDecimal totalPrice,
        OrderStatus status,
        Long userId,
        String userEmail,
        String userFullName,
        String userPhone,
        String userAddress,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime deliveredAt
) {
    public static AdminOrderResponse fromEntity(Order o) {
        User u = o.getUser();
        return new AdminOrderResponse(o.getId(), o.getProductId(), o.getProductName(), o.getProductImage(),
                o.getSize(), o.getUnitPrice(), o.getQuantity(), o.getTotalPrice(), o.getStatus(),
                u.getId(), u.getEmail(), u.getFullName(), u.getPhone(), u.getAddress(),
                o.getCreatedAt(), o.getUpdatedAt(), o.getDeliveredAt());
    }
}
