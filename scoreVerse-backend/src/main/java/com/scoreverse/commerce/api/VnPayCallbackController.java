package com.scoreverse.commerce.api;

import com.scoreverse.commerce.application.PaymentWebhookService;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/payments/vnpay")
public class VnPayCallbackController {

    private final PaymentWebhookService paymentWebhookService;

    public VnPayCallbackController(PaymentWebhookService paymentWebhookService) {
        this.paymentWebhookService = paymentWebhookService;
    }

    @GetMapping("/dev-simulate")
    ResponseEntity<Void> devSimulate(@RequestParam String txnRef) {
        try {
            String redirectUrl = paymentWebhookService.devSimulate(txnRef);
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create(redirectUrl))
                    .build();
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @GetMapping("/return")
    ResponseEntity<Void> returnUrl(@RequestParam Map<String, String> params) {
        Map<String, String> vnpParams = filterVnpParams(params);
        if (!paymentWebhookService.verifyReturn(vnpParams)) {
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create(paymentWebhookService.buildFrontendRedirect(
                            Map.of("status", "invalid_signature")
                    )))
                    .build();
        }
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(paymentWebhookService.buildFrontendRedirect(vnpParams)))
                .build();
    }

    @PostMapping(value = "/ipn", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    Map<String, String> ipn(HttpServletRequest request) {
        return paymentWebhookService.handleIpn(extractParams(request));
    }

    @GetMapping("/ipn")
    Map<String, String> ipnGet(HttpServletRequest request) {
        return paymentWebhookService.handleIpn(extractParams(request));
    }

    private static Map<String, String> filterVnpParams(Map<String, String> params) {
        Map<String, String> result = new LinkedHashMap<>();
        params.forEach((key, value) -> {
            if (key.startsWith("vnp_")) {
                result.put(key, value);
            }
        });
        return result;
    }

    private static Map<String, String> extractParams(HttpServletRequest request) {
        Map<String, String> result = new LinkedHashMap<>();
        request.getParameterMap().forEach((key, values) -> {
            if (key.startsWith("vnp_") && values != null && values.length > 0) {
                result.put(key, values[0]);
            }
        });
        return result;
    }
}
