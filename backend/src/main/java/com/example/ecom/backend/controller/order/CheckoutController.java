package com.example.ecom.backend.controller.order;

import com.example.ecom.backend.dto.checkout.request.CheckoutRequest;
import com.example.ecom.backend.dto.checkout.response.CheckoutPreviewResponse;
import com.example.ecom.backend.dto.checkout.response.CheckoutResponse;
import com.example.ecom.backend.dto.checkout.response.PaymentStatusResponse;
import com.example.ecom.backend.dto.common.ApiResponse;
import com.example.ecom.backend.security.CurrentUser;
import com.example.ecom.backend.service.order.CheckoutService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Trang thanh toán: xem lại đơn, nhập địa chỉ, chọn COD hoặc VNPAY. */
@RestController
@RequestMapping("/orders/checkout")
@RequiredArgsConstructor
public class CheckoutController {

    private final CheckoutService checkoutService;

    /** Xem trước: các món, tổng tiền, thông tin giao hàng mặc định từ hồ sơ. Không tạo đơn. */
    @PostMapping("/preview")
    public ResponseEntity<ApiResponse<CheckoutPreviewResponse>> preview(@AuthenticationPrincipal Jwt jwt,
                                                                      @Valid @RequestBody CheckoutRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(checkoutService.preview(CurrentUser.id(jwt), request)));
    }

    /** Đặt hàng. Chọn VNPAY thì response có paymentUrl để app mở. */
    @PostMapping
    public ResponseEntity<ApiResponse<CheckoutResponse>> checkout(@AuthenticationPrincipal Jwt jwt,
                                                                @Valid @RequestBody CheckoutRequest request,
                                                                HttpServletRequest http) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Đặt hàng thành công",
                checkoutService.checkout(CurrentUser.id(jwt), request, clientIp(http))));
    }

    @GetMapping("/{code:\\d{1,40}}/payment")
    public ResponseEntity<ApiResponse<PaymentStatusResponse>> payment(@AuthenticationPrincipal Jwt jwt,
                                                                    @PathVariable String code) {
        return ResponseEntity.ok(ApiResponse.ok(checkoutService.paymentStatus(CurrentUser.id(jwt), code)));
    }

    /** Lấy link VNPAY mới cho đơn chưa thanh toán; có orderId thì chỉ trả riêng đơn đó. */
    @PostMapping("/{code:\\d{1,40}}/vnpay")
    public ResponseEntity<ApiResponse<CheckoutResponse>> retry(@AuthenticationPrincipal Jwt jwt,
                                                             @PathVariable String code,
                                                             @RequestParam(required = false) Long orderId,
                                                             HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.ok(checkoutService.retryVnpay(CurrentUser.id(jwt), code, orderId, clientIp(http))));
    }

    /** App chặn return URL trong WebView rồi gửi nguyên query về đây: backend kiểm chữ ký và cập nhật. */
    @PostMapping("/vnpay-return")
    public ResponseEntity<ApiResponse<PaymentStatusResponse>> vnpayReturn(@AuthenticationPrincipal Jwt jwt,
                                                                        @RequestBody Map<String, String> params) {
        CheckoutService.VnpayResult r = checkoutService.handleVnpay(params);
        if (r.checkoutCode() == null || "97".equals(r.rspCode())) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Dữ liệu thanh toán không hợp lệ"));
        }
        return ResponseEntity.ok(ApiResponse.ok(checkoutService.paymentStatus(CurrentUser.id(jwt), r.checkoutCode())));
    }

    private static String clientIp(HttpServletRequest http) {
        String forwarded = http.getHeader("X-Forwarded-For");
        return forwarded != null && !forwarded.isBlank() ? forwarded.split(",")[0].trim() : http.getRemoteAddr();
    }
}
