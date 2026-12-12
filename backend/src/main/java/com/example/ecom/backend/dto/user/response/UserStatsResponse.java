package com.example.ecom.backend.dto.user.response;

import java.math.BigDecimal;

/**
 * Thống kê mua sắm.
 * totalSpent: tổng tiền các đơn đã giao; purchasedOrders: số đơn đã giao;
 * cartItems: số dòng trong giỏ; shippingOrders: số đơn đang giao; pendingOrders: số đơn chờ xác nhận.
 */
public record UserStatsResponse(
        BigDecimal totalSpent,
        long purchasedOrders,
        long cartItems,
        long shippingOrders,
        long pendingOrders
) {
}
