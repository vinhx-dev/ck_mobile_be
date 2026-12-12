package com.example.ecom.backend.service.token.impl;

import com.example.ecom.backend.dto.auth.request.LogoutRequest;
import com.example.ecom.backend.dto.auth.request.RefreshTokenRequest;
import com.example.ecom.backend.dto.auth.response.AuthResponse;
import com.example.ecom.backend.dto.user.response.UserResponse;
import com.example.ecom.backend.entity.token.RefreshToken;
import com.example.ecom.backend.entity.user.User;
import com.example.ecom.backend.entity.user.UserStatus;
import com.example.ecom.backend.exception.ApiException;
import com.example.ecom.backend.repository.token.RefreshTokenRepository;
import com.example.ecom.backend.security.JwtProperties;
import com.example.ecom.backend.service.token.TokenService;
import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TokenServiceImpl implements TokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtEncoder jwtEncoder;
    private final SecretKey jwtSecretKey;
    private final JwtProperties jwtProperties;
    private final Clock clock;

    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    @Transactional
    public AuthResponse generateAuthResponse(User user, String familyId) {
        String effectiveFamilyId = (familyId != null && !familyId.isBlank()) ? familyId : UUID.randomUUID().toString();

        Instant now = clock.instant();
        Instant accessExpiresAt = now.plus(jwtProperties.getAccessTokenTtl());
        String accessTokenJti = UUID.randomUUID().toString();

        String accessToken = createAccessToken(user, accessTokenJti, now, accessExpiresAt);

        String rawRefreshToken = generateRawRefreshToken();
        String tokenHash = hashToken(rawRefreshToken);
        Instant refreshExpiresAt = now.plus(jwtProperties.getRefreshTokenTtl());

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(tokenHash)
                .accessTokenJti(accessTokenJti)
                .familyId(effectiveFamilyId)
                .createdAt(now)
                .expiresAt(refreshExpiresAt)
                .revokedAt(null)
                .replacedById(null)
                .build();

        refreshTokenRepository.save(refreshToken);

        return new AuthResponse(
                accessToken,
                rawRefreshToken,
                "Bearer",
                jwtProperties.getAccessTokenTtl().toSeconds(),
                jwtProperties.getRefreshTokenTtl().toSeconds(),
                UserResponse.fromEntity(user)
        );
    }

    /*
     * noRollbackFor: một số nhánh lỗi vừa thu hồi cả family (revokeFamily) vừa ném ApiException.
     * Nếu để mặc định, ApiException (RuntimeException) sẽ rollback transaction và việc thu hồi bị mất,
     * khiến cơ chế phát hiện refresh token bị đánh cắp không có tác dụng.
     */
    @Override
    @Transactional(noRollbackFor = ApiException.class)
    public AuthResponse refresh(RefreshTokenRequest request) {
        String rawRefreshToken = request.refreshToken().trim();
        String rawAccessToken = request.accessToken().trim();
        String tokenHash = hashToken(rawRefreshToken);

        // Khóa dòng refresh token bằng PESSIMISTIC_WRITE để chống race condition
        RefreshToken refreshToken = refreshTokenRepository.findByTokenHashWithLock(tokenHash)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token không hợp lệ"));

        Instant now = clock.instant();

        // 1. Kiểm tra nếu token đã bị thu hồi -> phát hiện dùng lại, thu hồi toàn bộ family
        if (refreshToken.isRevoked()) {
            log.warn("Phát hiện refresh token bị dùng lại! FamilyId: {}. Thu hồi toàn bộ family.", refreshToken.getFamilyId());
            refreshTokenRepository.revokeFamily(refreshToken.getFamilyId(), now);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Phiên đăng nhập không hợp lệ, vui lòng đăng nhập lại");
        }

        // 2. Kiểm tra nếu token đã hết hạn
        if (refreshToken.isExpired(now)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại");
        }

        // 3. Xác minh accessToken: chữ ký đúng nhưng cho phép đã hết hạn; sub và jti phải khớp
        validateAccessTokenForRefresh(rawAccessToken, refreshToken);

        // 4. Kiểm tra user không còn ACTIVE -> thu hồi family
        User user = refreshToken.getUser();
        if (user.getStatus() != UserStatus.ACTIVE) {
            log.warn("User {} không còn ACTIVE. Thu hồi family token.", user.getEmail());
            refreshTokenRepository.revokeFamily(refreshToken.getFamilyId(), now);
            throw new ApiException(HttpStatus.FORBIDDEN, "Tài khoản của bạn đã bị khóa hoặc chưa kích hoạt");
        }

        // 5. Cấp cặp token mới (cùng family_id, hạn 30 ngày tính từ lúc refresh)
        String familyId = refreshToken.getFamilyId();
        String newRawRefreshToken = generateRawRefreshToken();
        String newTokenHash = hashToken(newRawRefreshToken);
        Instant newRefreshExpiresAt = now.plus(jwtProperties.getRefreshTokenTtl());

        Instant newAccessExpiresAt = now.plus(jwtProperties.getAccessTokenTtl());
        String newAccessTokenJti = UUID.randomUUID().toString();
        String newAccessToken = createAccessToken(user, newAccessTokenJti, now, newAccessExpiresAt);

        RefreshToken newRefreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(newTokenHash)
                .accessTokenJti(newAccessTokenJti)
                .familyId(familyId)
                .createdAt(now)
                .expiresAt(newRefreshExpiresAt)
                .revokedAt(null)
                .replacedById(null)
                .build();
        newRefreshToken = refreshTokenRepository.save(newRefreshToken);

        // Thu hồi token cũ và trỏ replaced_by_id
        refreshToken.setRevokedAt(now);
        refreshToken.setReplacedById(newRefreshToken.getId());
        refreshTokenRepository.save(refreshToken);

        return new AuthResponse(
                newAccessToken,
                newRawRefreshToken,
                "Bearer",
                jwtProperties.getAccessTokenTtl().toSeconds(),
                jwtProperties.getRefreshTokenTtl().toSeconds(),
                UserResponse.fromEntity(user)
        );
    }

    @Override
    @Transactional
    public void logout(LogoutRequest request) {
        if (request == null || request.refreshToken() == null || request.refreshToken().isBlank()) {
            return;
        }
        String tokenHash = hashToken(request.refreshToken().trim());
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
            if (token.getRevokedAt() == null) {
                token.setRevokedAt(clock.instant());
                refreshTokenRepository.save(token);
                log.info("Thu hồi refresh token ID: {}", token.getId());
            }
        });
    }

    @Override
    public String hashToken(String rawToken) {
        if (rawToken == null) {
            return "";
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(64);
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Lỗi thuật toán SHA-256", e);
        }
    }

    @Override
    @Transactional
    public int cleanupExpiredAndRevokedTokens() {
        Instant cutoff = clock.instant().minus(Duration.ofDays(7));
        int deleted = refreshTokenRepository.deleteExpiredOrRevokedBefore(cutoff);
        log.info("Đã xóa {} refresh token đã hết hạn hoặc bị thu hồi trước {}", deleted, cutoff);
        return deleted;
    }

    private String createAccessToken(User user, String jti, Instant issuedAt, Instant expiresAt) {
        JwsHeader jwsHeader = JwsHeader.with(MacAlgorithm.HS256).build();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(String.valueOf(user.getId()))
                .claim("email", user.getEmail())
                .claim("role", user.getRole().name())
                .id(jti)
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .claim("type", "access")
                .build();

        return jwtEncoder.encode(JwtEncoderParameters.from(jwsHeader, claims)).getTokenValue();
    }

    private void validateAccessTokenForRefresh(String rawAccessToken, RefreshToken refreshToken) {
        SignedJWT signedJWT;
        try {
            signedJWT = SignedJWT.parse(rawAccessToken);
            JWSVerifier verifier = new MACVerifier(jwtSecretKey);
            if (!signedJWT.verify(verifier)) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "Access token không hợp lệ (sai chữ ký)");
            }
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Access token không hợp lệ");
        }

        JWTClaimsSet claims;
        try {
            claims = signedJWT.getJWTClaimsSet();
        } catch (Exception e) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Access token không hợp lệ");
        }

        String sub = claims.getSubject();
        String jti = claims.getJWTID();
        String type = (String) claims.getClaim("type");

        if (sub == null || !sub.equals(String.valueOf(refreshToken.getUser().getId()))) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Access token không khớp với thông tin người dùng trong phiên");
        }

        if (jti == null || !jti.equals(refreshToken.getAccessTokenJti())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Access token không khớp với refresh token");
        }

        if (!"access".equals(type)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Loại token không hợp lệ");
        }
    }

    private String generateRawRefreshToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
