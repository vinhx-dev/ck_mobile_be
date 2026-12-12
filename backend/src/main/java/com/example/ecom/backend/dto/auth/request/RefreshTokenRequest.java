package com.example.ecom.backend.dto.auth.request;

import jakarta.validation.constraints.NotBlank;

public record RefreshTokenRequest(
        @NotBlank(message = "Refresh token không được để trống")
        String refreshToken,

        @NotBlank(message = "Access token không được để trống")
        String accessToken
) {
}
