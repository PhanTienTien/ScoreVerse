package com.scoreverse.commerce.api;

import com.scoreverse.commerce.api.dto.OrderDetailResponse;
import com.scoreverse.commerce.application.OrderService;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/orders")
@PreAuthorize("hasRole('ADMIN')")
public class AdminOrderController {

    private final OrderService orderService;

    public AdminOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/{id}/refund")
    OrderDetailResponse refund(@PathVariable UUID id) {
        return orderService.refundOrder(id);
    }
}
