package com.example.ecom.backend.dto.order.request;

import com.example.ecom.backend.entity.order.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateOrderStatusRequest(
        @NotNull(message = "Trạng thái không được để trống")
        OrderStatus status
) {
}
