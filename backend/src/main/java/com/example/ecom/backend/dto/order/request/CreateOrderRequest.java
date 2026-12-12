package com.example.ecom.backend.dto.order.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateOrderRequest(
        @NotNull(message = "Thiếu id sản phẩm")
        Long productId,

        @NotNull(message = "Số lượng không được để trống")
        @Min(value = 1, message = "Số lượng tối thiểu là 1")
        @Max(value = 1000, message = "Số lượng tối đa là 1000")
        Integer quantity,

        /** Bắt buộc nếu sản phẩm có danh sách size. */
        @Size(max = 50, message = "Size tối đa 50 ký tự")
        String size
) {
}
