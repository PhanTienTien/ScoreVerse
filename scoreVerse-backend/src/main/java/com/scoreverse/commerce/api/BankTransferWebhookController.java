package com.scoreverse.commerce.api;

import com.scoreverse.commerce.api.dto.CassoWebhookPayload;
import com.scoreverse.commerce.application.BankTransferWebhookService;
import com.scoreverse.common.exception.ApiException;
import com.scoreverse.common.exception.ErrorCode;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/payments/bank-transfer")
public class BankTransferWebhookController {

    private final BankTransferWebhookService webhookService;

    public BankTransferWebhookController(BankTransferWebhookService webhookService) {
        this.webhookService = webhookService;
    }

    @PostMapping("/webhook")
    Map<String, String> webhook(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestBody CassoWebhookPayload payload
    ) {
        if (!webhookService.verifyToken(authorization)) {
            throw new ApiException(ErrorCode.AUTH_INVALID, HttpStatus.UNAUTHORIZED, "Invalid or missing token");
        }
        webhookService.processTransactions(payload.data());
        return Map.of("status", "ok");
    }
}
