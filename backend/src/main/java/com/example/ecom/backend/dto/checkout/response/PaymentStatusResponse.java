package com.example.ecom.backend.dto.checkout.response;

import com.example.ecom.backend.entity.order.PaymentMethod;
import com.example.ecom.backend.entity.order.PaymentStatus;

import java.math.BigDecimal;
import java.util.List;

public record PaymentStatusResponse(
        String checkoutCode,
        PaymentMethod paymentMethod,
        PaymentStatus paymentStatus,
        BigDecimal totalAmount,
        List<Long> orderIds
) {
}
