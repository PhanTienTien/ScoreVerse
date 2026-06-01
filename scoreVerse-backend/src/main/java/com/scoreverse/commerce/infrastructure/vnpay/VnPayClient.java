package com.scoreverse.commerce.infrastructure.vnpay;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class VnPayClient {

    private static final DateTimeFormatter VNPAY_DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final VnPayProperties properties;
    private final VnPaySignatureService signatureService;

    public VnPayClient(VnPayProperties properties, VnPaySignatureService signatureService) {
        this.properties = properties;
        this.signatureService = signatureService;
    }

    public String buildPaymentUrl(String txnRef, long amountVnd, String orderInfo, String clientIp) {
        if (!properties.isConfigured()) {
            // Dev mode: redirect to a frontend mock payment page so the user
            // sees order details and must explicitly confirm before simulating success.
            String frontendBase = properties.getFrontendReturnBase()
                    .replaceFirst("/checkout/result.*", "");
            String info = URLEncoder.encode(orderInfo, StandardCharsets.UTF_8);
            return frontendBase + "/payment/mock"
                    + "?txnRef=" + txnRef
                    + "&amount=" + amountVnd
                    + "&orderInfo=" + info;
        }
        Map<String, String> params = new LinkedHashMap<>();
        params.put("vnp_Version", properties.getVersion());
        params.put("vnp_Command", properties.getCommand());
        params.put("vnp_TmnCode", properties.getTmnCode());
        params.put("vnp_Amount", String.valueOf(amountVnd * 100L));
        params.put("vnp_CurrCode", properties.getCurrency());
        params.put("vnp_TxnRef", txnRef);
        params.put("vnp_OrderInfo", orderInfo);
        params.put("vnp_OrderType", "other");
        params.put("vnp_Locale", properties.getLocale());
        params.put("vnp_ReturnUrl", properties.getReturnUrl());
        params.put("vnp_IpAddr", clientIp != null && !clientIp.isBlank() ? clientIp : "127.0.0.1");
        params.put("vnp_CreateDate", ZonedDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh")).format(VNPAY_DATE_FORMAT));

        Map<String, String> sorted = new java.util.TreeMap<>(params);
        String secureHash = signatureService.sign(sorted, properties.getHashSecret());
        sorted.put("vnp_SecureHash", secureHash);

        return properties.getPayUrl() + "?" + signatureService.buildQueryString(sorted);
    }
}
