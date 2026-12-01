package com.shramii.dto;

import com.shramii.entity.DeliveryOrder;
import com.shramii.entity.OrderStatus;
import com.shramii.entity.User;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderResponse(
        Long id,
        String description,
        String pickupAddress,
        String deliveryAddress,
        BigDecimal amount,
        OrderStatus status,
        Long customerId,
        String customerName,
        Long agentId,
        String agentName,
        Instant createdAt,
        Instant updatedAt) {

    public static OrderResponse from(DeliveryOrder order) {
        User agent = order.getAgent();
        return new OrderResponse(
                order.getId(),
                order.getDescription(),
                order.getPickupAddress(),
                order.getDeliveryAddress(),
                BigDecimal.valueOf(order.getAmountPaise(), 2),
                order.getStatus(),
                order.getCustomer().getId(),
                order.getCustomer().getName(),
                agent == null ? null : agent.getId(),
                agent == null ? null : agent.getName(),
                order.getCreatedAt(),
                order.getUpdatedAt());
    }
}
