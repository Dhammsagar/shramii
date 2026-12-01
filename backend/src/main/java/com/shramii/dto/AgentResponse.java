package com.shramii.dto;

/** available = agent has no order in ASSIGNED status right now. */
public record AgentResponse(Long id, String name, String email, boolean available) {
}
