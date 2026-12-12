package com.example.ecom.backend.dto.auth.response;

import com.example.ecom.backend.dto.user.response.UserResponse;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long accessTokenExpiresIn,
        long refreshTokenExpiresIn,
        UserResponse user
) {
}
