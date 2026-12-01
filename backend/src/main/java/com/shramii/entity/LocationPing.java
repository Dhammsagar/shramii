package com.shramii.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/** One GPS point sent by an agent. Stored in MongoDB and auto-deleted after 24 hours (TTL index). */
@Document(collection = "location_pings")
@CompoundIndex(name = "idx_order_time", def = "{'orderId': 1, 'createdAt': -1}")
public class LocationPing {

    @Id
    private String id;

    private Long orderId;
    private Long agentId;
    private double lat;
    private double lng;

    @Indexed(name = "ttl_created_at", expireAfter = "24h")
    private Instant createdAt;

    protected LocationPing() {
        // required by Spring Data
    }

    public LocationPing(Long orderId, Long agentId, double lat, double lng, Instant createdAt) {
        this.orderId = orderId;
        this.agentId = agentId;
        this.lat = lat;
        this.lng = lng;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public Long getOrderId() { return orderId; }
    public Long getAgentId() { return agentId; }
    public double getLat() { return lat; }
    public double getLng() { return lng; }
    public Instant getCreatedAt() { return createdAt; }
}
