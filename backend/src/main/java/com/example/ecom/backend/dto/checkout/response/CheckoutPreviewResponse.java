package com.example.ecom.backend.dto.checkout.response;

import java.math.BigDecimal;
import java.util.List;

/** Trang xác nhận đơn: các món sẽ mua, tổng tiền và thông tin giao hàng mặc định. */
public record CheckoutPreviewResponse(
        List<Line> lines,
        BigDecimal totalAmount,
        /** Địa chỉ mặc định trong sổ địa chỉ; null nếu chưa có (khi đó 3 trường dưới lấy từ hồ sơ). */
        Long addressId,
        String receiverName,
        String receiverPhone,
        String shippingAddress,
        Double latitude,
        Double longitude
) {
    public record Line(Long productId, String name, String image, String size,
                       BigDecimal unitPrice, Integer quantity, BigDecimal subtotal) {
    }
}
