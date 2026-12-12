package com.example.ecom.backend.controller.auth;

import com.example.ecom.backend.dto.auth.request.LoginRequest;
import com.example.ecom.backend.dto.auth.request.LogoutRequest;
import com.example.ecom.backend.dto.auth.request.RefreshTokenRequest;
import com.example.ecom.backend.dto.auth.request.RegisterRequest;
import com.example.ecom.backend.dto.auth.request.ResendOtpRequest;
import com.example.ecom.backend.dto.auth.request.VerifyOtpRequest;
import com.example.ecom.backend.dto.auth.response.AuthResponse;
import com.example.ecom.backend.dto.common.ApiResponse;
import com.example.ecom.backend.dto.user.response.UserResponse;
import com.example.ecom.backend.entity.user.User;
import com.example.ecom.backend.exception.ApiException;
import com.example.ecom.backend.repository.user.UserRepository;
import com.example.ecom.backend.service.auth.AuthService;
import com.example.ecom.backend.service.token.TokenService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final TokenService tokenService;
    private final UserRepository userRepository;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserResponse>> register(@Valid @RequestBody RegisterRequest request) {
        UserResponse user = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Đăng ký thành công. Vui lòng kiểm tra email để nhận mã OTP kích hoạt tài khoản.", user));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<ApiResponse<UserResponse>> verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
        UserResponse user = authService.verifyOtp(request);
        return ResponseEntity.ok(ApiResponse.ok("Kích hoạt tài khoản thành công!", user));
    }

    @PostMapping("/resend-otp")
    public ResponseEntity<ApiResponse<Void>> resendOtp(@Valid @RequestBody ResendOtpRequest request) {
        authService.resendOtp(request);
        return ResponseEntity.ok(ApiResponse.ok("Mã OTP mới đã được gửi tới email của bạn.", null));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse authResponse = authService.login(request);
        return ResponseEntity.ok(ApiResponse.ok("Đăng nhập thành công!", authResponse));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        AuthResponse authResponse = tokenService.refresh(request);
        return ResponseEntity.ok(ApiResponse.ok("Làm mới token thành công!", authResponse));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(@RequestBody(required = false) LogoutRequest request) {
        tokenService.logout(request);
        return ResponseEntity.ok(ApiResponse.ok("Đăng xuất thành công", null));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> me(@AuthenticationPrincipal Jwt jwt) {
        if (jwt == null || jwt.getSubject() == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Yêu cầu đăng nhập để truy cập tài nguyên");
        }
        Long userId = Long.valueOf(jwt.getSubject());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy thông tin người dùng"));

        return ResponseEntity.ok(ApiResponse.ok(UserResponse.fromEntity(user)));
    }
}
