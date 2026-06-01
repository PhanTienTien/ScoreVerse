package com.scoreverse.subscription.api;

import com.scoreverse.subscription.api.dto.SubscriptionCheckoutRequest;
import com.scoreverse.subscription.api.dto.SubscriptionCheckoutResponse;
import com.scoreverse.subscription.api.dto.SubscriptionPlanResponse;
import com.scoreverse.subscription.api.dto.SubscriptionStatusResponse;
import com.scoreverse.subscription.application.SubscriptionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/subscription")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    public SubscriptionController(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    @GetMapping("/plans")
    List<SubscriptionPlanResponse> listPlans() {
        return subscriptionService.listActivePlans();
    }

    @GetMapping("/me")
    ResponseEntity<SubscriptionStatusResponse> getMySubscription() {
        return subscriptionService.getMySubscription()
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.noContent().build());
    }

    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    SubscriptionCheckoutResponse checkout(
            @Valid @RequestBody SubscriptionCheckoutRequest request,
            HttpServletRequest httpRequest
    ) {
        return subscriptionService.checkoutSubscription(request.planCode(), resolveClientIp(httpRequest));
    }

    @PostMapping("/cancel")
    SubscriptionStatusResponse cancel() {
        return subscriptionService.cancelSubscription();
    }

    private static String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
