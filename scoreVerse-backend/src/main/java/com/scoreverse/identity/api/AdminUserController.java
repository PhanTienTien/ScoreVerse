package com.scoreverse.identity.api;

import com.scoreverse.common.exception.ApiException;
import com.scoreverse.common.exception.ErrorCode;
import com.scoreverse.common.web.PageResponse;
import com.scoreverse.identity.api.dto.UserProfileResponse;
import com.scoreverse.identity.domain.UserEntity;
import com.scoreverse.identity.domain.UserRole;
import com.scoreverse.identity.domain.UserStatus;
import com.scoreverse.identity.infrastructure.UserRepository;
import com.scoreverse.identity.security.SecurityContextHelper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final UserRepository userRepository;
    private final SecurityContextHelper securityContextHelper;

    public AdminUserController(UserRepository userRepository, SecurityContextHelper securityContextHelper) {
        this.userRepository = userRepository;
        this.securityContextHelper = securityContextHelper;
    }

    @GetMapping
    PageResponse<UserProfileResponse> listUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Page<UserEntity> result = userRepository.findAllByOrderByCreatedAtDesc(
                PageRequest.of(page, Math.min(size, 100)));
        return new PageResponse<>(
                result.getContent().stream().map(UserProfileResponse::from).toList(),
                result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages()
        );
    }

    @PatchMapping("/{id}/status")
    UserProfileResponse updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateStatusRequest body
    ) {
        UUID currentUserId = securityContextHelper.requireUserId();
        if (id.equals(currentUserId)) {
            throw new ApiException(ErrorCode.BAD_REQUEST, HttpStatus.BAD_REQUEST, "Cannot change your own status");
        }
        UserEntity user = userRepository.findById(id)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, HttpStatus.NOT_FOUND, "User not found"));
        user.setStatus(body.status());
        user.setUpdatedAt(Instant.now());
        userRepository.save(user);
        return UserProfileResponse.from(user);
    }

    @PatchMapping("/{id}/role")
    UserProfileResponse updateRole(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateRoleRequest body
    ) {
        UUID currentUserId = securityContextHelper.requireUserId();
        if (id.equals(currentUserId)) {
            throw new ApiException(ErrorCode.BAD_REQUEST, HttpStatus.BAD_REQUEST, "Cannot change your own role");
        }
        UserEntity user = userRepository.findById(id)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, HttpStatus.NOT_FOUND, "User not found"));
        user.setRole(body.role());
        user.setUpdatedAt(Instant.now());
        userRepository.save(user);
        return UserProfileResponse.from(user);
    }

    public record UpdateStatusRequest(@NotNull UserStatus status) {}
    public record UpdateRoleRequest(@NotNull UserRole role) {}
}
