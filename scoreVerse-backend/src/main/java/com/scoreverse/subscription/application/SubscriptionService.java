package com.scoreverse.subscription.application;

import com.scoreverse.commerce.application.OrderNumberGenerator;
import com.scoreverse.commerce.domain.OrderEntity;
import com.scoreverse.commerce.domain.OrderStatus;
import com.scoreverse.commerce.domain.OrderType;
import com.scoreverse.commerce.domain.PaymentEntity;
import com.scoreverse.commerce.domain.PaymentStatus;
import com.scoreverse.commerce.infrastructure.OrderRepository;
import com.scoreverse.commerce.infrastructure.PaymentRepository;
import com.scoreverse.commerce.infrastructure.vnpay.VnPayClient;
import com.scoreverse.common.exception.ApiException;
import com.scoreverse.common.exception.ErrorCode;
import com.scoreverse.identity.domain.UserEntity;
import com.scoreverse.identity.infrastructure.UserRepository;
import com.scoreverse.identity.security.AuthenticatedUser;
import com.scoreverse.subscription.api.dto.SubscriptionCheckoutResponse;
import com.scoreverse.subscription.api.dto.SubscriptionPlanResponse;
import com.scoreverse.subscription.api.dto.SubscriptionStatusResponse;
import com.scoreverse.subscription.domain.BillingInterval;
import com.scoreverse.subscription.domain.EntitlementEntity;
import com.scoreverse.subscription.domain.EntitlementPermission;
import com.scoreverse.subscription.domain.EntitlementSourceType;
import com.scoreverse.subscription.domain.ResourceType;
import com.scoreverse.subscription.domain.SubscriptionEntity;
import com.scoreverse.subscription.domain.SubscriptionPlanEntity;
import com.scoreverse.subscription.domain.SubscriptionStatus;
import com.scoreverse.subscription.infrastructure.EntitlementRepository;
import com.scoreverse.subscription.infrastructure.SubscriptionPlanRepository;
import com.scoreverse.subscription.infrastructure.SubscriptionRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SubscriptionService {

    private static final List<SubscriptionStatus> EFFECTIVE_STATUSES = List.of(
            SubscriptionStatus.ACTIVE, SubscriptionStatus.CANCELLED
    );

    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionPlanRepository subscriptionPlanRepository;
    private final EntitlementRepository entitlementRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final OrderNumberGenerator orderNumberGenerator;
    private final VnPayClient vnPayClient;

    public SubscriptionService(
            SubscriptionRepository subscriptionRepository,
            SubscriptionPlanRepository subscriptionPlanRepository,
            EntitlementRepository entitlementRepository,
            UserRepository userRepository,
            OrderRepository orderRepository,
            PaymentRepository paymentRepository,
            OrderNumberGenerator orderNumberGenerator,
            VnPayClient vnPayClient
    ) {
        this.subscriptionRepository = subscriptionRepository;
        this.subscriptionPlanRepository = subscriptionPlanRepository;
        this.entitlementRepository = entitlementRepository;
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.orderNumberGenerator = orderNumberGenerator;
        this.vnPayClient = vnPayClient;
    }

    @Transactional(readOnly = true)
    public List<SubscriptionPlanResponse> listActivePlans() {
        return subscriptionPlanRepository.findByActiveTrueOrderByPriceAmountAsc()
                .stream()
                .map(SubscriptionPlanResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public SubscriptionStatusResponse getMySubscription() {
        UUID userId = requireUserId();
        return subscriptionRepository
                .findEffectiveSubscription(userId, Instant.now(), EFFECTIVE_STATUSES)
                .map(SubscriptionStatusResponse::from)
                .orElseThrow(() -> new ApiException(
                        ErrorCode.NOT_FOUND, HttpStatus.NOT_FOUND, "No active subscription found"));
    }

    @Transactional
    public SubscriptionCheckoutResponse checkoutSubscription(String planCode, String clientIp) {
        UserEntity user = requireUser();

        subscriptionRepository.findEffectiveSubscription(user.getId(), Instant.now(), EFFECTIVE_STATUSES)
                .ifPresent(existing -> {
                    throw new ApiException(
                            ErrorCode.SUBSCRIPTION_ALREADY_ACTIVE,
                            HttpStatus.CONFLICT,
                            "Already has an active subscription");
                });

        SubscriptionPlanEntity plan = subscriptionPlanRepository.findByCode(planCode)
                .filter(SubscriptionPlanEntity::isActive)
                .orElseThrow(() -> new ApiException(
                        ErrorCode.PLAN_NOT_FOUND, HttpStatus.NOT_FOUND,
                        "Subscription plan not found: " + planCode));

        Instant now = Instant.now();
        String orderNumber = orderNumberGenerator.next();

        SubscriptionEntity subscription = new SubscriptionEntity();
        subscription.setId(UUID.randomUUID());
        subscription.setUser(user);
        subscription.setPlan(plan);
        subscription.setStatus(SubscriptionStatus.PENDING_PAYMENT);
        subscription.setCancelAtPeriodEnd(false);
        subscription.setCreatedAt(now);
        subscriptionRepository.save(subscription);

        OrderEntity order = new OrderEntity();
        order.setId(UUID.randomUUID());
        order.setOrderNumber(orderNumber);
        order.setUser(user);
        order.setOrderType(OrderType.SUBSCRIPTION);
        order.setStatus(OrderStatus.PENDING);
        order.setTotalAmount(plan.getPriceAmount());
        order.setCurrency("VND");
        order.setCreatedAt(now);
        order.setSubscriptionId(subscription.getId());
        orderRepository.save(order);

        PaymentEntity payment = new PaymentEntity();
        payment.setId(UUID.randomUUID());
        payment.setOrder(order);
        payment.setGateway("VNPAY");
        payment.setGatewayTxnRef(orderNumber);
        payment.setStatus(PaymentStatus.PENDING);
        payment.setAmount(plan.getPriceAmount());
        payment.setCreatedAt(now);
        paymentRepository.save(payment);

        String paymentUrl;
        try {
            paymentUrl = vnPayClient.buildPaymentUrl(
                    orderNumber,
                    plan.getPriceAmount(),
                    "ScoreVerse Pro " + plan.getName(),
                    clientIp
            );
        } catch (IllegalStateException ex) {
            throw new ApiException(ErrorCode.BAD_REQUEST, HttpStatus.BAD_REQUEST, ex.getMessage());
        }

        return new SubscriptionCheckoutResponse(
                subscription.getId(),
                order.getId(),
                orderNumber,
                payment.getId(),
                paymentUrl
        );
    }

    @Transactional
    public SubscriptionStatusResponse cancelSubscription() {
        UUID userId = requireUserId();
        SubscriptionEntity sub = subscriptionRepository
                .findEffectiveSubscription(userId, Instant.now(), List.of(SubscriptionStatus.ACTIVE))
                .orElseThrow(() -> new ApiException(
                        ErrorCode.NOT_FOUND, HttpStatus.NOT_FOUND, "No active subscription to cancel"));
        sub.setStatus(SubscriptionStatus.CANCELLED);
        sub.setCancelAtPeriodEnd(true);
        subscriptionRepository.save(sub);
        return SubscriptionStatusResponse.from(sub);
    }

    @Transactional
    public void activateSubscription(UUID subscriptionId) {
        SubscriptionEntity sub = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new ApiException(
                        ErrorCode.NOT_FOUND, HttpStatus.NOT_FOUND, "Subscription not found"));

        if (sub.getStatus() != SubscriptionStatus.PENDING_PAYMENT) {
            return;
        }

        Instant now = Instant.now();
        Instant periodEnd = computePeriodEnd(now, sub.getPlan().getBillingInterval());
        sub.setStatus(SubscriptionStatus.ACTIVE);
        sub.setCurrentPeriodStart(now);
        sub.setCurrentPeriodEnd(periodEnd);
        subscriptionRepository.save(sub);

        if (!entitlementRepository.existsByUserIdAndPermissionAndResourceTypeAndResourceIdAndRevokedAtIsNull(
                sub.getUser().getId(),
                EntitlementPermission.FULL_AUDIO_CATALOG,
                ResourceType.CATALOG,
                null
        )) {
            EntitlementEntity entitlement = new EntitlementEntity();
            entitlement.setId(UUID.randomUUID());
            entitlement.setUser(sub.getUser());
            entitlement.setPermission(EntitlementPermission.FULL_AUDIO_CATALOG);
            entitlement.setResourceType(ResourceType.CATALOG);
            entitlement.setSourceType(EntitlementSourceType.SUBSCRIPTION);
            entitlement.setSourceId(sub.getId());
            entitlement.setValidFrom(now);
            entitlement.setValidUntil(periodEnd);
            entitlement.setCreatedAt(now);
            entitlementRepository.save(entitlement);
        }
    }

    private static Instant computePeriodEnd(Instant from, BillingInterval interval) {
        return switch (interval) {
            case MONTH -> from.plus(30, ChronoUnit.DAYS);
            case YEAR -> from.plus(365, ChronoUnit.DAYS);
        };
    }

    private UUID requireUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser user) {
            return user.getId();
        }
        throw new ApiException(ErrorCode.AUTH_INVALID, HttpStatus.UNAUTHORIZED, "Authentication required");
    }

    private UserEntity requireUser() {
        UUID userId = requireUserId();
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(
                        ErrorCode.AUTH_INVALID, HttpStatus.UNAUTHORIZED, "User not found"));
    }
}
