package com.example.ecom.backend.service.email;

public interface EmailService {

    /**
     * Gửi email chứa mã OTP xác thực đăng ký tài khoản.
     *
     * @param toEmail  địa chỉ người nhận
     * @param fullName tên người nhận
     * @param otpCode  mã OTP 6 chữ số
     */
    void sendVerificationOtp(String toEmail, String fullName, String otpCode);

    /**
     * Gửi email chào mừng khi tài khoản được kích hoạt thành công.
     *
     * @param toEmail  địa chỉ người nhận
     * @param fullName tên người nhận
     */
    void sendWelcomeEmail(String toEmail, String fullName);

    /**
     * Gửi email tùy biến định dạng HTML qua SMTP.
     *
     * @param toEmail     địa chỉ người nhận
     * @param subject     tiêu đề email
     * @param htmlContent nội dung HTML
     */
    void sendHtmlEmail(String toEmail, String subject, String htmlContent);
}
