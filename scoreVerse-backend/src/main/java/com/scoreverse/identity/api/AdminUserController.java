package com.scoreverse.identity.api;

import com.scoreverse.common.exception.ApiException;
import com.scoreverse.common.exception.ErrorCode;
import com.scoreverse.common.web.PageResponse;
import com.scoreverse.identity.api.dto.AdminUserSummary;
import com.scoreverse.identity.api.dto.UserProfileResponse;
import com.scoreverse.identity.domain.UserEntity;
import com.scoreverse.identity.domain.UserRole;
import com.scoreverse.identity.domain.UserStatus;
import com.scoreverse.identity.infrastructure.UserRepository;
import com.scoreverse.identity.security.SecurityContextHelper;
import com.scoreverse.subscription.domain.SubscriptionEntity;
import com.scoreverse.subscription.domain.SubscriptionStatus;
import com.scoreverse.subscription.infrastructure.SubscriptionRepository;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private static final List<SubscriptionStatus> ACTIVE_STATUSES =
            List.of(SubscriptionStatus.ACTIVE, SubscriptionStatus.CANCELLED);

    private final UserRepository userRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final SecurityContextHelper securityContextHelper;
    private final PasswordEncoder passwordEncoder;

    public AdminUserController(
            UserRepository userRepository,
            SubscriptionRepository subscriptionRepository,
            SecurityContextHelper securityContextHelper,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.securityContextHelper = securityContextHelper;
        this.passwordEncoder = passwordEncoder;
    }

    // ── List with filters ─────────────────────────────────────────────────────

    @GetMapping
    PageResponse<AdminUserSummary> listUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) UserRole role,
            @RequestParam(required = false) String planCode,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        Specification<UserEntity> spec = buildSpec(q, role, planCode, from, to);
        var pageable = PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<UserEntity> result = userRepository.findAll(spec, pageable);

        List<UserProfileResponse> profiles = result.getContent().stream()
                .map(UserProfileResponse::from).toList();

        List<UUID> userIds = result.getContent().stream().map(UserEntity::getId).toList();
        Map<UUID, SubscriptionEntity> subByUser = subscriptionRepository.findByUserIdIn(userIds)
                .stream()
                .collect(Collectors.toMap(
                        s -> s.getUser().getId(),
                        s -> s,
                        (existing, replacement) -> existing
                ));

        List<AdminUserSummary> items = profiles.stream()
                .map(u -> AdminUserSummary.of(u, subByUser.get(u.id())))
                .toList();

        return new PageResponse<>(items, result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    private Specification<UserEntity> buildSpec(
            String q, UserRole role, String planCode, LocalDate from, LocalDate to
    ) {
        Specification<UserEntity> spec = Specification.where(null);

        if (q != null && !q.isBlank()) {
            String pattern = "%" + q.trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) ->
                    cb.like(cb.lower(root.get("email")), pattern));
        }

        if (role != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("role"), role));
        }

        if (from != null) {
            Instant fromInstant = from.atStartOfDay(ZoneOffset.UTC).toInstant();
            spec = spec.and((root, query, cb) ->
                    cb.greaterThanOrEqualTo(root.get("createdAt"), fromInstant));
        }

        if (to != null) {
            Instant toInstant = to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
            spec = spec.and((root, query, cb) ->
                    cb.lessThan(root.get("createdAt"), toInstant));
        }

        if ("NONE".equals(planCode)) {
            // Users with NO active subscription
            spec = spec.and((root, query, cb) -> {
                Subquery<UUID> sub = query.subquery(UUID.class);
                Root<SubscriptionEntity> subRoot = sub.from(SubscriptionEntity.class);
                sub.select(subRoot.get("user").get("id"))
                        .where(cb.and(
                                subRoot.get("status").in(ACTIVE_STATUSES),
                                cb.greaterThan(subRoot.get("currentPeriodEnd"), Instant.now())
                        ));
                return cb.not(root.get("id").in(sub));
            });
        } else if (planCode != null && !planCode.isBlank()) {
            // Users with active subscription of a specific plan code
            spec = spec.and((root, query, cb) -> {
                Subquery<UUID> sub = query.subquery(UUID.class);
                Root<SubscriptionEntity> subRoot = sub.from(SubscriptionEntity.class);
                sub.select(subRoot.get("user").get("id"))
                        .where(cb.and(
                                cb.equal(subRoot.get("plan").get("code"), planCode),
                                subRoot.get("status").in(ACTIVE_STATUSES),
                                cb.greaterThan(subRoot.get("currentPeriodEnd"), Instant.now())
                        ));
                return root.get("id").in(sub);
            });
        }

        return spec;
    }

    // ── Create ────────────────────────────────────────────────────────────────

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    UserProfileResponse createUser(@Valid @RequestBody CreateUserRequest body) {
        String email = body.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ApiException(ErrorCode.CONFLICT, HttpStatus.CONFLICT, "Email đã tồn tại");
        }
        Instant now = Instant.now();
        UserEntity user = new UserEntity();
        user.setId(UUID.randomUUID());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(body.password()));
        user.setRole(body.role() != null ? body.role() : UserRole.CUSTOMER);
        user.setStatus(UserStatus.ACTIVE);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        userRepository.save(user);
        return UserProfileResponse.from(user);
    }

    // ── Update ────────────────────────────────────────────────────────────────

    @PatchMapping("/{id}")
    UserProfileResponse updateUser(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUserRequest body
    ) {
        UUID currentUserId = securityContextHelper.requireUserId();
        UserEntity user = userRepository.findById(id)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, HttpStatus.NOT_FOUND, "User not found"));

        if (body.email() != null && !body.email().isBlank()) {
            String newEmail = body.email().trim().toLowerCase();
            if (!newEmail.equals(user.getEmail()) && userRepository.existsByEmail(newEmail)) {
                throw new ApiException(ErrorCode.CONFLICT, HttpStatus.CONFLICT, "Email đã tồn tại");
            }
            user.setEmail(newEmail);
        }
        if (body.role() != null) {
            if (id.equals(currentUserId)) {
                throw new ApiException(ErrorCode.BAD_REQUEST, HttpStatus.BAD_REQUEST, "Cannot change your own role");
            }
            user.setRole(body.role());
        }
        if (body.status() != null) {
            if (id.equals(currentUserId)) {
                throw new ApiException(ErrorCode.BAD_REQUEST, HttpStatus.BAD_REQUEST, "Cannot change your own status");
            }
            user.setStatus(body.status());
        }
        if (body.newPassword() != null && !body.newPassword().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(body.newPassword()));
        }
        user.setUpdatedAt(Instant.now());
        userRepository.save(user);
        return UserProfileResponse.from(user);
    }

    // ── Delete ────────────────────────────────────────────────────────────────

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteUser(@PathVariable UUID id) {
        UUID currentUserId = securityContextHelper.requireUserId();
        if (id.equals(currentUserId)) {
            throw new ApiException(ErrorCode.BAD_REQUEST, HttpStatus.BAD_REQUEST, "Cannot delete your own account");
        }
        UserEntity user = userRepository.findById(id)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, HttpStatus.NOT_FOUND, "User not found"));
        userRepository.delete(user);
    }

    // ── Legacy single-field patches ───────────────────────────────────────────

    @PatchMapping("/{id}/status")
    UserProfileResponse updateStatus(@PathVariable UUID id, @Valid @RequestBody UpdateStatusRequest body) {
        return updateUser(id, new UpdateUserRequest(null, null, body.status(), null));
    }

    @PatchMapping("/{id}/role")
    UserProfileResponse updateRole(@PathVariable UUID id, @Valid @RequestBody UpdateRoleRequest body) {
        return updateUser(id, new UpdateUserRequest(null, body.role(), null, null));
    }

    // ── Request records ───────────────────────────────────────────────────────

    public record CreateUserRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 6, max = 128) String password,
            UserRole role
    ) {}

    public record UpdateUserRequest(
            @Email String email,
            UserRole role,
            UserStatus status,
            @Size(min = 6, max = 128) String newPassword
    ) {}

    public record UpdateStatusRequest(@NotNull UserStatus status) {}
    public record UpdateRoleRequest(@NotNull UserRole role) {}
}
