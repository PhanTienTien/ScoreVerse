package com.scoreverse.identity.security;

import com.scoreverse.common.exception.ApiException;
import com.scoreverse.common.exception.ErrorCode;
import com.scoreverse.identity.domain.UserEntity;
import com.scoreverse.identity.infrastructure.UserRepository;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class SecurityContextHelper {

    private final UserRepository userRepository;

    public SecurityContextHelper(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UUID requireUserId() {
        return requirePrincipal().getId();
    }

    public AuthenticatedUser requirePrincipal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser user) {
            return user;
        }
        throw new ApiException(ErrorCode.AUTH_INVALID, HttpStatus.UNAUTHORIZED, "Authentication required");
    }

    public UserEntity requireUser() {
        UUID userId = requireUserId();
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(
                        ErrorCode.AUTH_INVALID, HttpStatus.UNAUTHORIZED, "User not found"));
    }
}
