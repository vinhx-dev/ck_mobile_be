package com.example.ecom.backend.repository.otp;

import com.example.ecom.backend.entity.otp.OtpToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

/** Khóa chính là email, nên save() một email đã có sẽ ghi đè mã OTP cũ. */
public interface OtpRepository extends JpaRepository<OtpToken, String> {

    default OtpToken saveOtp(String email, String otpCode, Duration ttl) {
        LocalDateTime now = LocalDateTime.now();
        return save(OtpToken.builder()
                .email(email)
                .otpCode(otpCode)
                .createdAt(now)
                .expiryTime(now.plus(ttl))
                .build());
    }

    /** Chỉ trả về mã OTP còn hạn. */
    default Optional<OtpToken> findValidOtp(String email) {
        return findById(email).filter(token -> !token.isExpired());
    }
}
