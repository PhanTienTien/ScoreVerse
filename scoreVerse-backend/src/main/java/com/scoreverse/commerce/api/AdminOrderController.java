package com.scoreverse.commerce.api;

import com.scoreverse.commerce.api.dto.OrderDetailResponse;
import com.scoreverse.commerce.api.dto.OrderSummaryResponse;
import com.scoreverse.commerce.application.OrderService;
import com.scoreverse.common.web.PageResponse;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/orders")
@PreAuthorize("hasRole('ADMIN')")
public class AdminOrderController {

    private final OrderService orderService;

    public AdminOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    PageResponse<OrderSummaryResponse> listAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String orderType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to
    ) {
        return orderService.listAllOrdersForAdmin(page, size, orderType, status, from, to);
    }

    @GetMapping("/{id}")
    OrderDetailResponse get(@PathVariable UUID id) {
        return orderService.getOrderForAdmin(id);
    }

    @PostMapping("/{id}/refund")
    OrderDetailResponse refund(@PathVariable UUID id) {
        return orderService.refundOrder(id);
    }

    @PostMapping("/{id}/confirm-payment")
    OrderDetailResponse confirmPayment(@PathVariable UUID id) {
        return orderService.confirmPaymentManually(id);
    }
}
