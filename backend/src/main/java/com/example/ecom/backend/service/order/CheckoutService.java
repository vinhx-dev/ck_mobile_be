package com.example.ecom.backend.service.order;

import com.example.ecom.backend.dto.checkout.request.CheckoutRequest;
import com.example.ecom.backend.dto.checkout.response.CheckoutPreviewResponse;
import com.example.ecom.backend.dto.checkout.response.CheckoutResponse;
import com.example.ecom.backend.dto.checkout.response.PaymentStatusResponse;

import java.util.Map;

public interface CheckoutService {

    CheckoutPreviewResponse preview(Long userId, CheckoutRequest request);

    CheckoutResponse checkout(Long userId, CheckoutRequest request, String clientIp);

    PaymentStatusResponse paymentStatus(Long userId, String checkoutCode);

    /** Tạo lại link VNPAY cho lần đặt hàng chưa thanh toán (link cũ hết hạn / khách hủy). */
    CheckoutResponse retryVnpay(Long userId, String checkoutCode, Long orderId, String clientIp);

    /** Xử lý dữ liệu VNPAY trả về (return URL, IPN, hoặc app chuyển tiếp). Trả về mã RspCode theo chuẩn IPN. */
    VnpayResult handleVnpay(Map<String, String> params);

    record VnpayResult(String rspCode, String message, String checkoutCode, boolean paid) {
    }
}
