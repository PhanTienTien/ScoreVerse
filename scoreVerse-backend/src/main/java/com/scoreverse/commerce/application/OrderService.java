package com.scoreverse.commerce.application;

import com.scoreverse.commerce.api.dto.OrderDetailResponse;
import com.scoreverse.commerce.api.dto.OrderSummaryResponse;
import com.scoreverse.commerce.domain.OrderEntity;
import com.scoreverse.commerce.domain.OrderItemEntity;
import com.scoreverse.commerce.domain.OrderStatus;
import com.scoreverse.commerce.domain.OrderType;
import com.scoreverse.commerce.domain.PaymentEntity;
import com.scoreverse.commerce.infrastructure.OrderItemRepository;
import com.scoreverse.commerce.infrastructure.OrderRepository;
import com.scoreverse.commerce.infrastructure.PaymentRepository;
import com.scoreverse.common.exception.ApiException;
import com.scoreverse.common.exception.ErrorCode;
import com.scoreverse.common.web.PageResponse;
import com.scoreverse.subscription.application.SubscriptionService;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final CommerceAuth commerceAuth;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final PaymentRepository paymentRepository;
    private final EntitlementGrantService entitlementGrantService;
    private final CartService cartService;
    private final SubscriptionService subscriptionService;

    public OrderService(
            CommerceAuth commerceAuth,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            PaymentRepository paymentRepository,
            EntitlementGrantService entitlementGrantService,
            CartService cartService,
            SubscriptionService subscriptionService
    ) {
        this.commerceAuth = commerceAuth;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.paymentRepository = paymentRepository;
        this.entitlementGrantService = entitlementGrantService;
        this.cartService = cartService;
        this.subscriptionService = subscriptionService;
    }

    @Transactional(readOnly = true)
    public List<OrderSummaryResponse> listMyOrders() {
        UUID userId = commerceAuth.requireUserId();
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(OrderSummaryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderDetailResponse getMyOrder(UUID orderId) {
        UUID userId = commerceAuth.requireUserId();
        OrderEntity order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> notFound("Order not found"));
        List<OrderItemEntity> items = orderItemRepository.findByOrderId(orderId);
        PaymentEntity payment = paymentRepository.findFirstByOrderId(orderId).orElse(null);
        return OrderDetailResponse.from(order, items, payment);
    }

    @Transactional
    public OrderDetailResponse refundOrder(UUID orderId) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> notFound("Order not found"));
        if (order.getStatus() != OrderStatus.PAID) {
            throw new ApiException(ErrorCode.BAD_REQUEST, HttpStatus.BAD_REQUEST, "Only paid orders can be refunded");
        }
        PaymentEntity payment = paymentRepository.findFirstByOrderId(orderId)
                .orElseThrow(() -> notFound("Payment not found"));

        order.setStatus(OrderStatus.REFUNDED);
        payment.setStatus(com.scoreverse.commerce.domain.PaymentStatus.REFUNDED);
        orderRepository.save(order);
        paymentRepository.save(payment);
        entitlementGrantService.revokeForRefundedOrder(orderId);
        List<OrderItemEntity> items = orderItemRepository.findByOrderId(orderId);
        return OrderDetailResponse.from(order, items, payment);
    }

    @Transactional
    public OrderDetailResponse confirmPaymentManually(UUID orderId) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> notFound("Order not found"));
        if (order.getStatus() == OrderStatus.PAID || order.getStatus() == OrderStatus.REFUNDED) {
            throw new ApiException(ErrorCode.BAD_REQUEST, HttpStatus.BAD_REQUEST,
                    "Order is already " + order.getStatus());
        }
        PaymentEntity payment = paymentRepository.findFirstByOrderId(orderId)
                .orElseThrow(() -> notFound("Payment not found"));

        markOrderPaid(order, payment);

        List<OrderItemEntity> items = orderItemRepository.findByOrderId(orderId);
        return OrderDetailResponse.from(order, items, payment);
    }

    @Transactional
    public void markOrderPaid(OrderEntity order, PaymentEntity payment) {
        if (order.getStatus() == OrderStatus.PAID) {
            return;
        }
        Instant now = Instant.now();
        order.setStatus(OrderStatus.PAID);
        order.setPaidAt(now);
        payment.setStatus(com.scoreverse.commerce.domain.PaymentStatus.SUCCESS);
        orderRepository.save(order);
        paymentRepository.save(payment);

        if (order.getOrderType() == OrderType.SUBSCRIPTION) {
            if (order.getSubscriptionId() != null) {
                subscriptionService.activateSubscription(order.getSubscriptionId());
            }
        } else {
            List<OrderItemEntity> items = orderItemRepository.findByOrderId(order.getId());
            entitlementGrantService.grantForPaidOrder(order, items);
            cartService.clearCart(order.getUser().getId());
        }
    }

    @Transactional
    public void markOrderFailed(OrderEntity order, PaymentEntity payment) {
        if (order.getStatus() == OrderStatus.PAID) {
            return;
        }
        order.setStatus(OrderStatus.FAILED);
        payment.setStatus(com.scoreverse.commerce.domain.PaymentStatus.FAILED);
        orderRepository.save(order);
        paymentRepository.save(payment);
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderSummaryResponse> listAllOrdersForAdmin(
            int page, int size, String orderType, String status, String from, String to) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));

        Specification<OrderEntity> spec = Specification.where(null);
        if (orderType != null && !orderType.isBlank()) {
            OrderType type = OrderType.valueOf(orderType.trim());
            spec = spec.and((root, q, cb) -> cb.equal(root.get("orderType"), type));
        }
        if (status != null && !status.isBlank()) {
            OrderStatus st = OrderStatus.valueOf(status.trim());
            spec = spec.and((root, q, cb) -> cb.equal(root.get("status"), st));
        }
        if (from != null && !from.isBlank()) {
            Instant fromInstant = LocalDate.parse(from).atStartOfDay().toInstant(ZoneOffset.UTC);
            spec = spec.and((root, q, cb) -> cb.greaterThanOrEqualTo(root.get("createdAt"), fromInstant));
        }
        if (to != null && !to.isBlank()) {
            Instant toInstant = LocalDate.parse(to).plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
            spec = spec.and((root, q, cb) -> cb.lessThan(root.get("createdAt"), toInstant));
        }

        Page<OrderEntity> result = orderRepository.findAll(spec, pageable);
        return new PageResponse<>(
                result.getContent().stream().map(OrderSummaryResponse::from).toList(),
                result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages()
        );
    }

    @Transactional(readOnly = true)
    public OrderDetailResponse getOrderForAdmin(UUID orderId) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> notFound("Order not found"));
        List<OrderItemEntity> items = orderItemRepository.findByOrderId(orderId);
        PaymentEntity payment = paymentRepository.findFirstByOrderId(orderId).orElse(null);
        return OrderDetailResponse.from(order, items, payment);
    }

    private static ApiException notFound(String message) {
        return new ApiException(ErrorCode.NOT_FOUND, HttpStatus.NOT_FOUND, message);
    }
}
