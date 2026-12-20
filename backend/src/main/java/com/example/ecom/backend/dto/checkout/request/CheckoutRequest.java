package com.example.ecom.backend.dto.checkout.request;

import com.example.ecom.backend.entity.order.PaymentMethod;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Dùng cho cả xem trước (/orders/checkout/preview) và đặt hàng (/orders/checkout).
 * Chọn 1 trong 2 nguồn hàng:
 *  - cartItemIds: các dòng trong giỏ;
 *  - productId + quantity + size: mua ngay 1 sản phẩm.
 * Thông tin giao hàng bỏ trống -> lấy từ hồ sơ người dùng (preview trả về giá trị đó để app điền sẵn).
 */
public record CheckoutRequest(
        List<Long> cartItemIds,

        /** Địa chỉ trong sổ địa chỉ. Có thì dùng địa chỉ này (bỏ qua receiverName/Phone/shippingAddress). */
        Long addressId,

        Long productId,

        @Min(value = 1, message = "Số lượng tối thiểu là 1")
        @Max(value = 1000, message = "Số lượng tối đa là 1000")
        Integer quantity,

        @Size(max = 50, message = "Size tối đa 50 ký tự")
        String size,

        @Size(max = 100, message = "Tên người nhận tối đa 100 ký tự")
        String receiverName,

        @Pattern(regexp = "^(0[0-9]{9})?$", message = "Số điện thoại không hợp lệ (10 số, bắt đầu bằng 0)")
        String receiverPhone,

        @Size(max = 500, message = "Địa chỉ tối đa 500 ký tự")
        String shippingAddress,

        @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
        String note,

        /** Không gửi -> COD. */
        PaymentMethod paymentMethod
) {
}
