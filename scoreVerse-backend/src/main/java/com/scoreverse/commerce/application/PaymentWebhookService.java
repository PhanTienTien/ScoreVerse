package com.scoreverse.commerce.application;

import com.scoreverse.commerce.domain.PaymentEntity;
import com.scoreverse.commerce.domain.PaymentStatus;
import com.scoreverse.commerce.infrastructure.PaymentRepository;
import com.scoreverse.commerce.infrastructure.vnpay.VnPayProperties;
import com.scoreverse.commerce.infrastructure.vnpay.VnPaySignatureService;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentWebhookService {

    private final PaymentRepository paymentRepository;
    private final OrderService orderService;
    private final VnPayProperties vnPayProperties;
    private final VnPaySignatureService signatureService;

    public PaymentWebhookService(
            PaymentRepository paymentRepository,
            OrderService orderService,
            VnPayProperties vnPayProperties,
            VnPaySignatureService signatureService
    ) {
        this.paymentRepository = paymentRepository;
        this.orderService = orderService;
        this.vnPayProperties = vnPayProperties;
        this.signatureService = signatureService;
    }

    @Transactional
    public Map<String, String> handleIpn(Map<String, String> params) {
        if (!vnPayProperties.isConfigured()) {
            return response("99", "VNPay not configured");
        }
        String secureHash = params.get("vnp_SecureHash");
        if (!signatureService.verify(params, secureHash, vnPayProperties.getHashSecret())) {
            return response("97", "Invalid signature");
        }

        String txnRef = params.get("vnp_TxnRef");
        PaymentEntity payment = paymentRepository.findByGatewayTxnRef(txnRef)
                .orElse(null);
        if (payment == null) {
            return response("01", "Order not found");
        }

        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            return response("00", "Confirm Success");
        }

        long vnpAmount = Long.parseLong(params.getOrDefault("vnp_Amount", "0"));
        long expectedAmount = payment.getAmount() * 100L;
        if (vnpAmount != expectedAmount) {
            return response("04", "Invalid amount");
        }

        payment.setRawPayload(new HashMap<>(params));
        String responseCode = params.get("vnp_ResponseCode");
        if ("00".equals(responseCode)) {
            orderService.markOrderPaid(payment.getOrder(), payment);
            paymentRepository.save(payment);
            return response("00", "Confirm Success");
        }

        orderService.markOrderFailed(payment.getOrder(), payment);
        paymentRepository.save(payment);
        return response("00", "Confirm Success");
    }

    public boolean verifyReturn(Map<String, String> params) {
        if (!vnPayProperties.isConfigured()) {
            return false;
        }
        return signatureService.verify(params, params.get("vnp_SecureHash"), vnPayProperties.getHashSecret());
    }

    public String buildFrontendRedirect(Map<String, String> params) {
        String base = vnPayProperties.getFrontendReturnBase();
        if (base.contains("?")) {
            return base + "&" + signatureService.buildQueryString(params);
        }
        return base + "?" + signatureService.buildQueryString(params);
    }

    @Transactional
    public String devSimulate(String txnRef) {
        if (vnPayProperties.isConfigured()) {
            throw new IllegalStateException("Dev simulate is only available when VNPay is not configured");
        }
        if (!vnPayProperties.isDevPaymentEnabled()) {
            throw new IllegalStateException("Dev simulate is disabled (set DEV_PAYMENT_ENABLED=true to re-enable)");
        }
        PaymentEntity payment = paymentRepository.findByGatewayTxnRef(txnRef)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found: " + txnRef));
        orderService.markOrderPaid(payment.getOrder(), payment);
        return buildFrontendRedirect(Map.of("vnp_ResponseCode", "00", "vnp_TxnRef", txnRef));
    }

    private static Map<String, String> response(String code, String message) {
        return Map.of("RspCode", code, "Message", message);
    }
}
