package com.scoreverse.commerce.infrastructure.vnpay;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Decides which "get paid" path a checkout should be sent to, in priority order:
 * 1. Real VNPay gateway, if configured.
 * 2. VietQR bank-transfer page, if VNPay isn't configured but a receiving
 *    bank account is.
 * 3. Local dev-mode mock payment page (VnPayClient's existing fallback),
 *    if neither is configured.
 */
@Component
public class PaymentUrlResolver {

    private final VnPayClient vnPayClient;
    private final VnPayProperties vnPayProperties;
    private final BankTransferProperties bankTransferProperties;

    public PaymentUrlResolver(
            VnPayClient vnPayClient,
            VnPayProperties vnPayProperties,
            BankTransferProperties bankTransferProperties
    ) {
        this.vnPayClient = vnPayClient;
        this.vnPayProperties = vnPayProperties;
        this.bankTransferProperties = bankTransferProperties;
    }

    public String resolve(UUID orderId, String orderNumber, long amountVnd, String orderInfo, String clientIp) {
        if (!vnPayProperties.isConfigured() && bankTransferProperties.isConfigured()) {
            return buildBankTransferUrl(orderId, orderNumber, amountVnd);
        }
        return vnPayClient.buildPaymentUrl(orderNumber, amountVnd, orderInfo, clientIp);
    }

    private String buildBankTransferUrl(UUID orderId, String orderNumber, long amountVnd) {
        String frontendBase = vnPayProperties.getFrontendReturnBase()
                .replaceFirst("/checkout/result.*", "");
        String accountName = URLEncoder.encode(bankTransferProperties.getAccountName(), StandardCharsets.UTF_8);
        return frontendBase + "/payment/bank-transfer"
                + "?orderId=" + orderId
                + "&orderNumber=" + orderNumber
                + "&amount=" + amountVnd
                + "&bankBin=" + bankTransferProperties.getBankBin()
                + "&accountNo=" + bankTransferProperties.getAccountNo()
                + "&accountName=" + accountName;
    }
}
