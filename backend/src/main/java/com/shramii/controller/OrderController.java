package com.shramii.controller;

import com.shramii.dto.CreateOrderRequest;
import com.shramii.dto.LocationUpdate;
import com.shramii.dto.OrderResponse;
import com.shramii.dto.PageResponse;
import com.shramii.security.AuthUser;
import com.shramii.service.LocationService;
import com.shramii.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final LocationService locationService;

    public OrderController(OrderService orderService, LocationService locationService) {
        this.orderService = orderService;
        this.locationService = locationService;
    }

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse create(@AuthenticationPrincipal AuthUser user,
                                @Valid @RequestBody CreateOrderRequest request) {
        return orderService.create(user, request);
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('CUSTOMER')")
    public PageResponse<OrderResponse> myOrders(
            @AuthenticationPrincipal AuthUser user,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return orderService.customerOrders(user, pageable);
    }

    /** Ownership is checked in the service (customer = own, agent = assigned, admin = all). */
    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public OrderResponse get(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return orderService.getOrder(user, id);
    }

    /** Last known agent position, so the map has a marker before the first live update. */
    @GetMapping("/{id}/location")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<LocationUpdate> latestLocation(@AuthenticationPrincipal AuthUser user,
                                                         @PathVariable Long id) {
        return locationService.latest(user, id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}
