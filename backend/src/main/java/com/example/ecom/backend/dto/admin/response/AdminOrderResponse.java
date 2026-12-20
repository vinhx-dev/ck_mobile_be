package com.example.ecom.backend.dto.admin.response;

import com.example.ecom.backend.entity.order.Order;
import com.example.ecom.backend.entity.order.OrderStatus;
import com.example.ecom.backend.entity.order.PaymentMethod;
import com.example.ecom.backend.entity.order.PaymentStatus;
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
        Double shippingLatitude,
        Double shippingLongitude,
        String note,
        PaymentMethod paymentMethod,
        PaymentStatus paymentStatus,
        LocalDateTime paidAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime deliveredAt
) {
    public static AdminOrderResponse fromEntity(Order o) {
        User u = o.getUser();
        return new AdminOrderResponse(o.getId(), o.getProductId(), o.getProductName(), o.getProductImage(),
                o.getSize(), o.getUnitPrice(), o.getQuantity(), o.getTotalPrice(), o.getStatus(),
                // Đơn mới lưu thông tin người nhận riêng; đơn cũ (chưa có) thì lấy từ hồ sơ.
                u.getId(), u.getEmail(), or(o.getReceiverName(), u.getFullName()),
                or(o.getReceiverPhone(), u.getPhone()), or(o.getShippingAddress(), u.getAddress()),
                o.getShippingLatitude(), o.getShippingLongitude(),
                o.getNote(),
                o.getPaymentMethod() == null ? PaymentMethod.COD : o.getPaymentMethod(),
                o.getPaymentStatus() == null ? PaymentStatus.UNPAID : o.getPaymentStatus(),
                o.getPaidAt(), o.getCreatedAt(), o.getUpdatedAt(), o.getDeliveredAt());
    }

    private static String or(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
