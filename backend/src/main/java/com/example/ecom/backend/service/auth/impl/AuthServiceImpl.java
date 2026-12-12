package com.example.ecom.backend.service.auth.impl;

import com.example.ecom.backend.dto.auth.request.LoginRequest;
import com.example.ecom.backend.dto.auth.request.RegisterRequest;
import com.example.ecom.backend.dto.auth.request.ResendOtpRequest;
import com.example.ecom.backend.dto.auth.request.VerifyOtpRequest;
import com.example.ecom.backend.dto.auth.response.AuthResponse;
import com.example.ecom.backend.dto.user.response.UserResponse;
import com.example.ecom.backend.entity.otp.OtpToken;
import com.example.ecom.backend.entity.user.Role;
import com.example.ecom.backend.entity.user.User;
import com.example.ecom.backend.entity.user.UserStatus;
import com.example.ecom.backend.exception.ApiException;
import com.example.ecom.backend.repository.otp.OtpRepository;
import com.example.ecom.backend.repository.user.UserRepository;
import com.example.ecom.backend.service.auth.AuthService;
import com.example.ecom.backend.service.email.EmailService;
import com.example.ecom.backend.service.token.TokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;

@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final Duration OTP_EXPIRY = Duration.ofMinutes(5);
    private static final int MAX_OTP_ATTEMPTS = 5;
    private final SecureRandom secureRandom = new SecureRandom();

    private final UserRepository userRepository;
    private final OtpRepository otpRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    @Override
    public UserResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());

        var existingUserOpt = userRepository.findByEmail(email);
        User user;

        if (existingUserOpt.isPresent()) {
            user = existingUserOpt.get();
            if (user.getStatus() == UserStatus.ACTIVE) {
                throw new ApiException(HttpStatus.CONFLICT, "Email đã được sử dụng bởi một tài khoản khác");
            }
            user.setFullName(request.fullName().trim());
            user.setPassword(passwordEncoder.encode(request.password()));
            user.setPhone(request.phone() != null ? request.phone().trim() : null);
            user = userRepository.save(user);
            log.info("Cập nhật lại thông tin tài khoản chờ xác thực cho email: {}", email);
        } else {
            user = User.builder()
                    .email(email)
                    .password(passwordEncoder.encode(request.password()))
                    .fullName(request.fullName().trim())
                    .phone(request.phone() != null ? request.phone().trim() : null)
                    .role(Role.ROLE_USER)
                    .status(UserStatus.PENDING)
                    .build();
            user = userRepository.save(user);
            log.info("Đã tạo mới tài khoản (chờ xác thực) với ID {} cho email {}", user.getId(), email);
        }

        String otpCode = generateOtpCode();
        otpRepository.saveOtp(email, otpCode, OTP_EXPIRY);
        log.info("Mã OTP tạo cho [{}]: {} (hết hạn sau {} phút)", email, otpCode, OTP_EXPIRY.toMinutes());

        emailService.sendVerificationOtp(email, user.getFullName(), otpCode);

        return UserResponse.fromEntity(user);
    }

    /** noRollbackFor: số lần nhập sai OTP phải được lưu lại dù request trả về lỗi. */
    @Override
    @Transactional(noRollbackFor = ApiException.class)
    public UserResponse verifyOtp(VerifyOtpRequest request) {
        String email = normalizeEmail(request.email());
        String inputOtp = request.otp().trim();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy thông tin tài khoản"));

        if (user.getStatus() == UserStatus.ACTIVE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Tài khoản này đã được kích hoạt trước đó");
        }

        OtpToken otpToken = otpRepository.findValidOtp(email)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Mã OTP không hợp lệ hoặc đã hết hạn"));

        if (!otpToken.getOtpCode().equals(inputOtp)) {
            int attempts = otpToken.getFailedAttempts() + 1;
            if (attempts >= MAX_OTP_ATTEMPTS) {
                otpRepository.delete(otpToken);
                log.warn("Email [{}] nhập sai OTP {} lần, mã đã bị hủy", email, attempts);
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Bạn đã nhập sai quá " + MAX_OTP_ATTEMPTS + " lần. Mã OTP đã bị hủy, vui lòng yêu cầu gửi lại mã mới");
            }
            otpToken.setFailedAttempts(attempts);
            otpRepository.save(otpToken);
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Mã OTP không chính xác (còn " + (MAX_OTP_ATTEMPTS - attempts) + " lần thử)");
        }

        user.setStatus(UserStatus.ACTIVE);
        user = userRepository.save(user);
        otpRepository.deleteById(email);

        log.info("Tài khoản [{}] đã được kích hoạt thành công", email);

        emailService.sendWelcomeEmail(email, user.getFullName());

        return UserResponse.fromEntity(user);
    }

    @Override
    public void resendOtp(ResendOtpRequest request) {
        String email = normalizeEmail(request.email());

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy tài khoản với email này"));

        if (user.getStatus() == UserStatus.ACTIVE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Tài khoản đã được kích hoạt thành công, không cần gửi lại mã");
        }

        String otpCode = generateOtpCode();
        otpRepository.saveOtp(email, otpCode, OTP_EXPIRY);
        log.info("Gửi lại mã OTP cho [{}]: {}", email, otpCode);

        emailService.sendVerificationOtp(email, user.getFullName(), otpCode);
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        String email = normalizeEmail(request.email());

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Email hoặc mật khẩu không chính xác"));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Email hoặc mật khẩu không chính xác");
        }

        if (user.getStatus() == UserStatus.PENDING) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Tài khoản chưa được kích hoạt. Vui lòng xác thực mã OTP gửi về email");
        }

        if (user.getStatus() == UserStatus.BLOCKED) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Tài khoản của bạn đã bị khóa");
        }

        // Đăng nhập thành công -> sinh family_id mới và cấp cặp token
        return tokenService.generateAuthResponse(user, null);
    }

    private String generateOtpCode() {
        int code = secureRandom.nextInt(1_000_000);
        return String.format("%06d", code);
    }

    private String normalizeEmail(String email) {
        if (email == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Email không được để trống");
        }
        return email.trim().toLowerCase();
    }
}
