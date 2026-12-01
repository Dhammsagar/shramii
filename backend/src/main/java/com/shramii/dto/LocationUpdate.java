package com.shramii.dto;

import java.time.Instant;

/** Broadcast to /topic/order/{id} and returned by GET /api/orders/{id}/location. */
public record LocationUpdate(Long orderId, double lat, double lng, Instant timestamp) {
}
