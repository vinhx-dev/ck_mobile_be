package com.example.ecom.backend.dto.checkout.response;

import com.example.ecom.backend.dto.order.response.OrderResponse;
import com.example.ecom.backend.entity.order.PaymentMethod;

import java.math.BigDecimal;
import java.util.List;

/** Kết quả đặt hàng. paymentUrl chỉ có khi chọn VNPAY: app mở link này để khách thanh toán. */
public record CheckoutResponse(
        String checkoutCode,
        PaymentMethod paymentMethod,
        BigDecimal totalAmount,
        List<OrderResponse> orders,
        String paymentUrl
) {
}
