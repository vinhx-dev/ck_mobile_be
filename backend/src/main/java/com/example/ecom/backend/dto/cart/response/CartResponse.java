package com.example.ecom.backend.dto.cart.response;

import java.math.BigDecimal;
import java.util.List;

public record CartResponse(List<CartItemResponse> items, int totalQuantity, BigDecimal totalPrice) {
    public static CartResponse of(List<CartItemResponse> items) {
        return new CartResponse(items,
                items.stream().mapToInt(CartItemResponse::quantity).sum(),
                items.stream().map(CartItemResponse::totalPrice).reduce(BigDecimal.ZERO, BigDecimal::add));
    }
}
