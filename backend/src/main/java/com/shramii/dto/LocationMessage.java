package com.shramii.dto;

/** Sent by the agent to /app/location. */
public record LocationMessage(Long orderId, Double lat, Double lng) {
}
