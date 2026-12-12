package com.example.ecom.backend.entity.token;

import com.example.ecom.backend.entity.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(
        name = "refresh_tokens",
        indexes = {
                @Index(name = "idx_refresh_tokens_user_id", columnList = "user_id"),
                @Index(name = "idx_refresh_tokens_family_id", columnList = "family_id")
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /**
     * SHA-256 hash của chuỗi refresh token ngẫu nhiên.
     * Tuyệt đối không lưu chuỗi gốc trong cơ sở dữ liệu.
     */
    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    /**
     * JTI (UUID) của access token được cấp cùng lúc với refresh token này.
     */
    @Column(name = "access_token_jti", nullable = false, length = 64)
    private String accessTokenJti;

    /**
     * UUID đại diện cho chuỗi xoay vòng token (giữ nguyên qua các lần rotate).
     */
    @Column(name = "family_id", nullable = false, length = 64)
    private String familyId;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /**
     * Thời điểm bị thu hồi (null nghĩa là token còn hiệu lực).
     */
    @Column(name = "revoked_at")
    private Instant revokedAt;

    /**
     * ID của refresh token mới thay thế cho token này khi rotate.
     */
    @Column(name = "replaced_by_id")
    private Long replacedById;

    public boolean isRevoked() {
        return revokedAt != null;
    }

    public boolean isExpired(Instant now) {
        return expiresAt.isBefore(now);
    }
}
