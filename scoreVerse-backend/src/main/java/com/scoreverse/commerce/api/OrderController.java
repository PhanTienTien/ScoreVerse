package com.scoreverse.commerce.api;

import com.scoreverse.commerce.api.dto.OrderDetailResponse;
import com.scoreverse.commerce.api.dto.OrderSummaryResponse;
import com.scoreverse.commerce.application.OrderService;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    List<OrderSummaryResponse> listOrders() {
        return orderService.listMyOrders();
    }

    @GetMapping("/{id}")
    OrderDetailResponse getOrder(@PathVariable UUID id) {
        return orderService.getMyOrder(id);
    }
}
