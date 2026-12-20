package com.example.ecom.backend.controller.payment;

import com.example.ecom.backend.service.order.CheckoutService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Các URL VNPAY gọi trực tiếp (không có JWT): IPN từ server VNPAY và trang trả về sau khi thanh toán. */
@RestController
@RequestMapping("/payments/vnpay")
@RequiredArgsConstructor
public class VnpayController {

    private final CheckoutService checkoutService;

    /** IPN: VNPAY gọi server-to-server để báo kết quả. Cần URL public (ngrok), khai báo trong trang quản trị sandbox. */
    @GetMapping("/ipn")
    public Map<String, String> ipn(@RequestParam Map<String, String> params) {
        CheckoutService.VnpayResult r = checkoutService.handleVnpay(params);
        return Map.of("RspCode", r.rspCode(), "Message", r.message());
    }

    /** Trang khách được chuyển về sau khi thanh toán (app thường chặn URL này trong WebView trước khi tải). */
    @GetMapping(value = "/return", produces = MediaType.TEXT_HTML_VALUE + ";charset=UTF-8")
    public String returnPage(@RequestParam Map<String, String> params) {
        CheckoutService.VnpayResult r = checkoutService.handleVnpay(params);
        String text = r.paid() ? "Thanh toán thành công" : "Thanh toán không thành công";
        return "<!DOCTYPE html><html><head><meta name=viewport content='width=device-width'><title>" + text
                + "</title></head><body style='font-family:sans-serif;text-align:center;padding-top:30vh'><h2>"
                + text + "</h2><p>Bạn có thể quay lại ứng dụng.</p></body></html>";
    }
}
