package com.shramii.controller;

import com.shramii.dto.AgentResponse;
import com.shramii.dto.AssignAgentRequest;
import com.shramii.dto.OrderResponse;
import com.shramii.dto.PageResponse;
import com.shramii.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')") // every method in this class is ADMIN-only
public class AdminController {

    private final OrderService orderService;

    public AdminController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/orders")
    public PageResponse<OrderResponse> allOrders(
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return orderService.allOrders(pageable);
    }

    @GetMapping("/agents")
    public PageResponse<AgentResponse> agents(@PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return orderService.agents(pageable);
    }

    @PatchMapping("/orders/{id}/assign")
    public OrderResponse assign(@PathVariable Long id, @Valid @RequestBody AssignAgentRequest request) {
        return orderService.assignAgent(id, request.agentId());
    }
}
