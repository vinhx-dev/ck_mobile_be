package com.example.ecom.backend.service.token;

import com.example.ecom.backend.dto.auth.request.LogoutRequest;
import com.example.ecom.backend.dto.auth.request.RefreshTokenRequest;
import com.example.ecom.backend.dto.auth.response.AuthResponse;
import com.example.ecom.backend.entity.user.User;

public interface TokenService {

    /**
     * Cấp phát cặp Access Token (JWT) và Refresh Token (Random chuỗi 256-bit).
     *
     * @param user     người dùng
     * @param familyId UUID của chuỗi phiên (nếu null sẽ tự sinh mới)
     * @return AuthResponse chứa cả 2 token và thông tin người dùng
     */
    AuthResponse generateAuthResponse(User user, String familyId);

    /**
     * Xoay vòng Refresh Token (Token Rotation) và cấp Access Token mới.
     * Khóa dòng trong DB để chống request đồng thời.
     * Nếu phát hiện token cũ đã bị thu hồi dùng lại -> thu hồi toàn bộ family.
     */
    AuthResponse refresh(RefreshTokenRequest request);

    /**
     * Thu hồi refresh token khi đăng xuất.
     */
    void logout(LogoutRequest request);

    /**
     * Băm SHA-256 chuỗi refresh token.
     */
    String hashToken(String rawToken);

    /**
     * Dọn dẹp các refresh token đã hết hạn hoặc bị thu hồi quá 7 ngày.
     */
    int cleanupExpiredAndRevokedTokens();
}
