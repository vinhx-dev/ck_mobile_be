package com.example.ecom.backend.dto.order.response;

import com.example.ecom.backend.entity.order.Order;
import com.example.ecom.backend.entity.order.OrderStatus;
import com.example.ecom.backend.entity.order.PaymentMethod;
import com.example.ecom.backend.entity.order.PaymentStatus;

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
        String receiverName,
        String receiverPhone,
        String shippingAddress,
        String note,
        String checkoutCode,
        PaymentMethod paymentMethod,
        PaymentStatus paymentStatus,
        LocalDateTime paidAt,
        LocalDateTime createdAt
) {
    public static OrderResponse fromEntity(Order o) {
        return new OrderResponse(o.getId(), o.getProductId(), o.getProductName(), o.getProductImage(), o.getSize(),
                o.getUnitPrice(), o.getQuantity(), o.getTotalPrice(), o.getStatus(),
                o.getReceiverName(), o.getReceiverPhone(), o.getShippingAddress(), o.getNote(), o.getCheckoutCode(),
                o.getPaymentMethod() == null ? PaymentMethod.COD : o.getPaymentMethod(),
                o.getPaymentStatus() == null ? PaymentStatus.UNPAID : o.getPaymentStatus(),
                o.getPaidAt(), o.getCreatedAt());
    }
}
