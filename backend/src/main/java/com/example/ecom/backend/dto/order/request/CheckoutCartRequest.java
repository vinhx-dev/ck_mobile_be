package com.example.ecom.backend.dto.order.request;

import java.util.List;

/** cartItemIds rỗng hoặc không gửi -> đặt toàn bộ giỏ hàng. */
public record CheckoutCartRequest(List<Long> cartItemIds) {
}
