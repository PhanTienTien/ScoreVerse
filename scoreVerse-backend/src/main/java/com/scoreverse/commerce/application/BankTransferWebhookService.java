package com.scoreverse.commerce.application;

import com.scoreverse.commerce.api.dto.CassoWebhookPayload.CassoTransaction;
import com.scoreverse.commerce.domain.OrderEntity;
import com.scoreverse.commerce.domain.OrderStatus;
import com.scoreverse.commerce.domain.PaymentEntity;
import com.scoreverse.commerce.infrastructure.PaymentRepository;
import com.scoreverse.commerce.infrastructure.vnpay.CassoProperties;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles Casso webhook calls for the VietQR bank-transfer checkout path
 * (see {@link com.scoreverse.commerce.infrastructure.vnpay.PaymentUrlResolver}).
 * Mirrors {@link PaymentWebhookService}'s role for VNPay, but the "gateway"
 * here never holds funds — it only tells us a matching transfer landed in
 * our own bank account.
 */
@Service
public class BankTransferWebhookService {

    private static final Logger log = LoggerFactory.getLogger(BankTransferWebhookService.class);

    // Matches OrderNumberGenerator's exact output: "SV" + 14-digit
    // yyyyMMddHHmmss + 6-char random suffix.
    private static final Pattern ORDER_NUMBER_PATTERN = Pattern.compile("SV\\d{14}[A-Z0-9]{6}");

    private final CassoProperties cassoProperties;
    private final PaymentRepository paymentRepository;
    private final OrderService orderService;

    public BankTransferWebhookService(
            CassoProperties cassoProperties,
            PaymentRepository paymentRepository,
            OrderService orderService
    ) {
        this.cassoProperties = cassoProperties;
        this.paymentRepository = paymentRepository;
        this.orderService = orderService;
    }

    public boolean verifyToken(String authorizationHeader) {
        if (!cassoProperties.isConfigured()) {
            return false;
        }
        return authorizationHeader != null
                && authorizationHeader.equals("Apikey " + cassoProperties.getSecureToken());
    }

    @Transactional
    public void processTransactions(List<CassoTransaction> transactions) {
        if (transactions == null) {
            return;
        }
        for (CassoTransaction transaction : transactions) {
            processOne(transaction);
        }
    }

    private void processOne(CassoTransaction transaction) {
        String description = transaction.description();
        if (description == null) {
            return;
        }
        Matcher matcher = ORDER_NUMBER_PATTERN.matcher(description);
        if (!matcher.find()) {
            log.warn("Casso webhook: no order number found in description '{}'", description);
            return;
        }
        String orderNumber = matcher.group();

        PaymentEntity payment = paymentRepository.findByGatewayTxnRef(orderNumber).orElse(null);
        if (payment == null) {
            log.warn("Casso webhook: no payment found for order number '{}'", orderNumber);
            return;
        }
        OrderEntity order = payment.getOrder();
        if (order.getStatus() == OrderStatus.PAID || order.getStatus() == OrderStatus.REFUNDED) {
            return; // already resolved — replay-safe no-op
        }

        long amountReceived = transaction.amount() != null ? transaction.amount() : 0L;
        if (amountReceived < payment.getAmount()) {
            log.warn("Casso webhook: underpaid transfer for order '{}' — received {}, expected {}",
                    orderNumber, amountReceived, payment.getAmount());
            return;
        }

        orderService.markOrderPaid(order, payment);
    }
}
