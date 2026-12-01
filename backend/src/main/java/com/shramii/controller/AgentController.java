package com.shramii.controller;

import com.shramii.dto.OrderResponse;
import com.shramii.dto.PageResponse;
import com.shramii.security.AuthUser;
import com.shramii.service.OrderService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/agent")
@PreAuthorize("hasRole('AGENT')")
public class AgentController {

    private final OrderService orderService;

    public AgentController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/orders")
    public PageResponse<OrderResponse> assignedOrders(
            @AuthenticationPrincipal AuthUser user,
            @PageableDefault(size = 10, sort = "updatedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return orderService.agentOrders(user, pageable);
    }

    @PatchMapping("/orders/{id}/deliver")
    public OrderResponse markDelivered(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return orderService.markDelivered(user, id);
    }
}
