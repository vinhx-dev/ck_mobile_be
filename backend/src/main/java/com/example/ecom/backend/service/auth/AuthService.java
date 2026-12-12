package com.example.ecom.backend.service.auth;

import com.example.ecom.backend.dto.auth.request.LoginRequest;
import com.example.ecom.backend.dto.auth.request.RegisterRequest;
import com.example.ecom.backend.dto.auth.request.ResendOtpRequest;
import com.example.ecom.backend.dto.auth.request.VerifyOtpRequest;
import com.example.ecom.backend.dto.auth.response.AuthResponse;
import com.example.ecom.backend.dto.user.response.UserResponse;

public interface AuthService {

    /**
     * Đăng ký tài khoản mới và gửi mã xác thực OTP qua SMTP email.
     */
    UserResponse register(RegisterRequest request);

    /**
     * Xác thực tài khoản bằng mã OTP nhận qua email.
     */
    UserResponse verifyOtp(VerifyOtpRequest request);

    /**
     * Gửi lại mã OTP qua email nếu mã cũ hết hạn.
     */
    void resendOtp(ResendOtpRequest request);

    /**
     * Đăng nhập tài khoản (yêu cầu tài khoản đã kích hoạt ACTIVE).
     * Trả về cặp Access Token (JWT) + Refresh Token (Random 256-bit hash).
     */
    AuthResponse login(LoginRequest request);
}
