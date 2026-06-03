package com.scoreverse.identity.application;

import com.scoreverse.common.exception.ApiException;
import com.scoreverse.common.exception.ErrorCode;
import com.scoreverse.identity.domain.RefreshTokenEntity;
import com.scoreverse.identity.domain.UserEntity;
import com.scoreverse.identity.domain.UserRole;
import com.scoreverse.identity.domain.UserStatus;
import com.scoreverse.identity.infrastructure.RefreshTokenRepository;
import com.scoreverse.identity.infrastructure.UserRepository;
import com.scoreverse.identity.security.JwtProperties;
import com.scoreverse.identity.security.JwtService;
import com.scoreverse.identity.security.TokenHasher;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;

    public AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            JwtProperties jwtProperties
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.jwtProperties = jwtProperties;
    }

    @Transactional
    public TokenPair register(String email, String password, String userAgent) {
        String normalizedEmail = normalizeEmail(email);
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ApiException(ErrorCode.EMAIL_ALREADY_EXISTS, HttpStatus.CONFLICT, "Email already registered");
        }
        Instant now = Instant.now();
        UserEntity user = new UserEntity();
        user.setId(UUID.randomUUID());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(UserRole.CUSTOMER);
        user.setStatus(UserStatus.ACTIVE);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        userRepository.save(user);
        return issueTokenPair(user, userAgent);
    }

    @Transactional
    public TokenPair login(String email, String password, String userAgent) {
        UserEntity user = userRepository.findByEmail(normalizeEmail(email))
                .orElseThrow(() -> invalidCredentials());
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ApiException(ErrorCode.USER_DISABLED, HttpStatus.FORBIDDEN, "Account is disabled");
        }
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw invalidCredentials();
        }
        return issueTokenPair(user, userAgent);
    }

    @Transactional
    public TokenPair refresh(String rawRefreshToken, String userAgent) {
        String tokenHash = TokenHasher.sha256Hex(rawRefreshToken);
        RefreshTokenEntity existing = refreshTokenRepository
                .findByTokenHashAndRevokedAtIsNull(tokenHash)
                .orElseThrow(() -> new ApiException(
                        ErrorCode.REFRESH_TOKEN_INVALID,
                        HttpStatus.UNAUTHORIZED,
                        "Invalid or expired refresh token"
                ));
        if (existing.getExpiresAt().isBefore(Instant.now())) {
            revokeToken(existing);
            throw new ApiException(
                    ErrorCode.REFRESH_TOKEN_INVALID,
                    HttpStatus.UNAUTHORIZED,
                    "Invalid or expired refresh token"
            );
        }
        UserEntity user = existing.getUser();
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ApiException(ErrorCode.USER_DISABLED, HttpStatus.FORBIDDEN, "Account is disabled");
        }
        revokeToken(existing);
        return issueTokenPair(user, userAgent);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        String tokenHash = TokenHasher.sha256Hex(rawRefreshToken);
        refreshTokenRepository.findByTokenHashAndRevokedAtIsNull(tokenHash)
                .ifPresent(this::revokeToken);
    }

    @Transactional(readOnly = true)
    public UserEntity getUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.AUTH_INVALID, HttpStatus.UNAUTHORIZED, "User not found"));
    }

    private TokenPair issueTokenPair(UserEntity user, String userAgent) {
        String accessToken = jwtService.createAccessToken(user.getId(), user.getEmail(), user.getRole());
        String rawRefresh = generateRawRefreshToken();
        Instant now = Instant.now();
        RefreshTokenEntity refresh = new RefreshTokenEntity();
        refresh.setId(UUID.randomUUID());
        refresh.setUser(user);
        refresh.setTokenHash(TokenHasher.sha256Hex(rawRefresh));
        refresh.setExpiresAt(now.plusSeconds(jwtProperties.getRefreshTokenTtlDays() * 24L * 3600L));
        refresh.setUserAgent(truncateUserAgent(userAgent));
        refresh.setCreatedAt(now);
        refreshTokenRepository.save(refresh);
        return new TokenPair(accessToken, rawRefresh, jwtService.getAccessTokenTtlSeconds());
    }

    private void revokeToken(RefreshTokenEntity token) {
        token.setRevokedAt(Instant.now());
        refreshTokenRepository.save(token);
    }

    private static String generateRawRefreshToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }

    private static ApiException invalidCredentials() {
        return new ApiException(ErrorCode.AUTH_INVALID, HttpStatus.UNAUTHORIZED, "Invalid email or password");
    }

    private static String truncateUserAgent(String userAgent) {
        if (userAgent == null) {
            return null;
        }
        return userAgent.length() > 512 ? userAgent.substring(0, 512) : userAgent;
    }

    public record TokenPair(String accessToken, String refreshToken, long expiresIn) {
    }
}
