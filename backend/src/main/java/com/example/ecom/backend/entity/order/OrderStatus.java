package com.example.ecom.backend.entity.order;

public enum OrderStatus {
    PENDING,   // Chờ xác nhận (người dùng còn hủy được)
    SHIPPING,  // Đang giao
    DELIVERED, // Đã giao -> ghi vào lịch sử mua hàng
    CANCELLED  // Đã hủy
}
