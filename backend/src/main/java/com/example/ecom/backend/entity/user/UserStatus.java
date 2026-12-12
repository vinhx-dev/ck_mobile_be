package com.example.ecom.backend.entity.user;

public enum UserStatus {
    PENDING, // Chờ xác thực OTP qua email
    ACTIVE,  // Đã kích hoạt
    BLOCKED  // Bị khóa
}
