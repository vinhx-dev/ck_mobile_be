package com.example.ecom.backend.entity.order;

public enum PaymentStatus {
    UNPAID, // Chưa thanh toán (COD hoặc VNPAY chưa trả tiền)
    PAID,   // Đã thanh toán
    FAILED  // VNPAY báo thất bại / khách hủy giao dịch
}
