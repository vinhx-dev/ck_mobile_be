package com.example.ecom.backend.entity.otp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.time.LocalDateTime;

/** Bảng "otp_tokens": mỗi email chỉ có tối đa 1 mã OTP còn hiệu lực (email là khóa chính). */
@Entity
@Table(name = "otp_tokens")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OtpToken {

    @Id
    private String email;

    @Column(name = "otp_code", nullable = false, length = 6)
    private String otpCode;

    @Column(name = "expiry_time", nullable = false)
    private LocalDateTime expiryTime;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    /** Số lần nhập sai mã hiện tại; quá giới hạn thì mã bị hủy để chống dò mã. */
    @Builder.Default
    @ColumnDefault("0")
    @Column(name = "failed_attempts", nullable = false)
    private int failedAttempts = 0;

    public boolean isExpired() {
        return LocalDateTime.now().isAfter(expiryTime);
    }
}
