package com.scoreverse.commerce.infrastructure.vnpay;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

@Component
public class VnPaySignatureService {

    public String sign(Map<String, String> params, String hashSecret) {
        String data = buildHashData(params);
        return hmacSha512(hashSecret, data);
    }

    public boolean verify(Map<String, String> params, String secureHash, String hashSecret) {
        if (secureHash == null || secureHash.isBlank()) {
            return false;
        }
        Map<String, String> signedParams = new java.util.TreeMap<>(params);
        signedParams.remove("vnp_SecureHash");
        signedParams.remove("vnp_SecureHashType");
        String calculated = sign(signedParams, hashSecret);
        return calculated.equalsIgnoreCase(secureHash);
    }

    public String buildHashData(Map<String, String> params) {
        return params.entrySet().stream()
                .filter(entry -> entry.getValue() != null && !entry.getValue().isBlank())
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> entry.getKey() + '=' + encode(entry.getValue()))
                .reduce((a, b) -> a + '&' + b)
                .orElse("");
    }

    public String buildQueryString(Map<String, String> params) {
        return params.entrySet().stream()
                .filter(entry -> entry.getValue() != null && !entry.getValue().isBlank())
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> encode(entry.getKey()) + '=' + encode(entry.getValue()))
                .reduce((a, b) -> a + '&' + b)
                .orElse("");
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.US_ASCII)
                .replace("+", "%20");
    }

    private static String hmacSha512(String key, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
            byte[] bytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                result.append(String.format("%02x", b));
            }
            return result.toString();
        } catch (Exception e) {
            throw new IllegalStateException("VNPay HMAC failed", e);
        }
    }
}
