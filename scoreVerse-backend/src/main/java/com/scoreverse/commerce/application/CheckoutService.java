package com.scoreverse.commerce.application;

import com.scoreverse.catalog.domain.ProductStatus;
import com.scoreverse.catalog.domain.ProductVisibility;
import com.scoreverse.commerce.api.dto.CheckoutResponse;
import com.scoreverse.commerce.domain.CartEntity;
import com.scoreverse.commerce.domain.CartItemEntity;
import com.scoreverse.commerce.domain.OrderEntity;
import com.scoreverse.commerce.domain.OrderItemEntity;
import com.scoreverse.commerce.domain.OrderLineType;
import com.scoreverse.commerce.domain.OrderStatus;
import com.scoreverse.commerce.domain.OrderType;
import com.scoreverse.commerce.domain.PaymentEntity;
import com.scoreverse.commerce.domain.PaymentStatus;
import com.scoreverse.commerce.infrastructure.OrderItemRepository;
import com.scoreverse.commerce.infrastructure.OrderRepository;
import com.scoreverse.commerce.infrastructure.PaymentRepository;
import com.scoreverse.commerce.infrastructure.vnpay.PaymentUrlResolver;
import com.scoreverse.common.exception.ApiException;
import com.scoreverse.common.exception.ErrorCode;
import com.scoreverse.identity.domain.UserEntity;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CheckoutService {

    private final CommerceAuth commerceAuth;
    private final CartService cartService;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final PaymentRepository paymentRepository;
    private final OrderNumberGenerator orderNumberGenerator;
    private final PaymentUrlResolver paymentUrlResolver;

    public CheckoutService(
            CommerceAuth commerceAuth,
            CartService cartService,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            PaymentRepository paymentRepository,
            OrderNumberGenerator orderNumberGenerator,
            PaymentUrlResolver paymentUrlResolver
    ) {
        this.commerceAuth = commerceAuth;
        this.cartService = cartService;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.paymentRepository = paymentRepository;
        this.orderNumberGenerator = orderNumberGenerator;
        this.paymentUrlResolver = paymentUrlResolver;
    }

    @Transactional
    public CheckoutResponse checkout(String clientIp) {
        UserEntity user = commerceAuth.requireUser();
        CartEntity cart = cartService.requireNonEmptyCart(user.getId());
        List<CartItemEntity> cartItems = cartService.getCartItems(cart.getId());
        validateCartItems(cartItems);

        long total = cartItems.stream()
                .mapToLong(item -> item.getVariant().getPriceAmount() * item.getQuantity())
                .sum();

        Instant now = Instant.now();
        String orderNumber = orderNumberGenerator.next();

        OrderEntity order = new OrderEntity();
        order.setId(UUID.randomUUID());
        order.setOrderNumber(orderNumber);
        order.setUser(user);
        order.setOrderType(OrderType.PURCHASE);
        order.setStatus(OrderStatus.PENDING);
        order.setTotalAmount(total);
        order.setCurrency("VND");
        order.setCreatedAt(now);
        orderRepository.save(order);

        List<OrderItemEntity> orderItems = new ArrayList<>();
        for (CartItemEntity cartItem : cartItems) {
            var variant = cartItem.getVariant();
            var product = variant.getProduct();
            OrderItemEntity line = new OrderItemEntity();
            line.setId(UUID.randomUUID());
            line.setOrder(order);
            line.setVariant(variant);
            line.setLineType(OrderLineType.VARIANT);
            line.setQuantity(cartItem.getQuantity());
            line.setUnitPrice(variant.getPriceAmount());
            // Snapshot at purchase time — library data stays permanent
            line.setVariantSku(variant.getSku());
            line.setVariantTitle(variant.getTitle());
            line.setProductTitle(product.getTitle());
            line.setProductSlug(product.getSlug());
            line.setInstrument(variant.getInstrument());
            line.setGenre(variant.getGenre());
            line.setDifficulty(variant.getDifficulty());
            line.setMusicalKey(variant.getMusicalKey());
            orderItems.add(line);
        }
        orderItemRepository.saveAll(orderItems);

        PaymentEntity payment = new PaymentEntity();
        payment.setId(UUID.randomUUID());
        payment.setOrder(order);
        payment.setGateway("VNPAY");
        payment.setGatewayTxnRef(orderNumber);
        payment.setStatus(PaymentStatus.PENDING);
        payment.setAmount(total);
        payment.setCreatedAt(now);
        paymentRepository.save(payment);

        String paymentUrl;
        try {
            paymentUrl = paymentUrlResolver.resolve(
                    order.getId(),
                    orderNumber,
                    total,
                    "ScoreVerse order " + orderNumber,
                    clientIp
            );
        } catch (IllegalStateException ex) {
            throw new ApiException(ErrorCode.BAD_REQUEST, HttpStatus.BAD_REQUEST, ex.getMessage());
        }

        return new CheckoutResponse(order.getId(), orderNumber, payment.getId(), paymentUrl);
    }

    private void validateCartItems(List<CartItemEntity> cartItems) {
        for (CartItemEntity item : cartItems) {
            var product = item.getVariant().getProduct();
            if (product.getStatus() != ProductStatus.PUBLISHED
                    || product.getVisibility() != ProductVisibility.PUBLIC) {
                throw new ApiException(
                        ErrorCode.VARIANT_NOT_AVAILABLE,
                        HttpStatus.BAD_REQUEST,
                        "Variant is not available: " + item.getVariant().getSku()
                );
            }
        }
    }
}
