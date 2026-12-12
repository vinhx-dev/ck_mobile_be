package com.example.ecom.backend.dto.admin.response;

import java.math.BigDecimal;
import java.util.Map;

/** Tổng quan cho trang dashboard admin. */
public record DashboardResponse(
        BigDecimal totalRevenue,       // Tổng doanh thu (đơn đã giao)
        BigDecimal revenueToday,
        BigDecimal revenueThisMonth,
        long totalOrders,
        Map<String, Long> ordersByStatus,
        long totalUsers,
        long activeUsers,
        long blockedUsers,
        long newUsersThisMonth,
        long totalProducts,
        long outOfStockProducts,
        long totalCategories
) {
}
