package com.scoreverse.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.scoreverse.common.exception.ApiException;
import com.scoreverse.common.exception.ErrorCode;
import com.scoreverse.identity.application.AuthService;
import com.scoreverse.identity.domain.RefreshTokenEntity;
import com.scoreverse.identity.domain.UserEntity;
import com.scoreverse.identity.domain.UserRole;
import com.scoreverse.identity.domain.UserStatus;
import com.scoreverse.identity.infrastructure.RefreshTokenRepository;
import com.scoreverse.identity.infrastructure.UserRepository;
import com.scoreverse.identity.security.JwtProperties;
import com.scoreverse.identity.security.JwtService;
import com.scoreverse.identity.security.TokenHasher;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    UserRepository userRepository;

    @Mock
    RefreshTokenRepository refreshTokenRepository;

    AuthService authService;
    BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @BeforeEach
    void setUp() {
        JwtProperties props = new JwtProperties();
        props.setSecret("unit-test-secret-key-minimum-32-characters-long");
        props.setAccessTokenTtlSeconds(900);
        props.setRefreshTokenTtlDays(14);
        authService = new AuthService(
                userRepository,
                refreshTokenRepository,
                passwordEncoder,
                new JwtService(props),
                props
        );
    }

    @Test
    void refreshRotatesToken() {
        UserEntity user = activeUser();
        String rawRefresh = "raw-refresh-token-value";
        RefreshTokenEntity stored = new RefreshTokenEntity();
        stored.setUser(user);
        stored.setExpiresAt(Instant.now().plusSeconds(3600));

        org.mockito.Mockito.when(refreshTokenRepository.findByTokenHashAndRevokedAtIsNull(TokenHasher.sha256Hex(rawRefresh)))
                .thenReturn(Optional.of(stored));

        AuthService.TokenPair pair = authService.refresh(rawRefresh, "JUnit");

        assertThat(pair.accessToken()).isNotBlank();
        assertThat(pair.refreshToken()).isNotEqualTo(rawRefresh);

        ArgumentCaptor<RefreshTokenEntity> captor = ArgumentCaptor.forClass(RefreshTokenEntity.class);
        org.mockito.Mockito.verify(refreshTokenRepository, org.mockito.Mockito.atLeastOnce()).save(captor.capture());
        assertThat(captor.getAllValues().stream().anyMatch(t -> t.getRevokedAt() != null)).isTrue();
    }

    @Test
    void loginRejectsWrongPassword() {
        UserEntity user = activeUser();
        user.setPasswordHash(passwordEncoder.encode("correct"));
        org.mockito.Mockito.when(userRepository.findByEmail("a@b.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login("a@b.com", "wrong", null))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getCode())
                .isEqualTo(ErrorCode.AUTH_INVALID);
    }

    private static UserEntity activeUser() {
        UserEntity user = new UserEntity();
        user.setId(UUID.randomUUID());
        user.setEmail("user@test.com");
        user.setPasswordHash("hash");
        user.setRole(UserRole.CUSTOMER);
        user.setStatus(UserStatus.ACTIVE);
        user.setCreatedAt(Instant.now());
        user.setUpdatedAt(Instant.now());
        return user;
    }
}
