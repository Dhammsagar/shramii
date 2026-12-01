package com.shramii.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

/** Named DeliveryOrder because ORDER is a reserved word in SQL/JPQL. */
@Entity
@Table(name = "orders", indexes = {
        @Index(name = "idx_orders_customer", columnList = "customer_id"),
        @Index(name = "idx_orders_agent", columnList = "agent_id"),
        @Index(name = "idx_orders_status", columnList = "status")
})
public class DeliveryOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private User customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agent_id")
    private User agent;

    @Column(nullable = false)
    private String description;

    @Column(name = "pickup_address", nullable = false)
    private String pickupAddress;

    @Column(name = "delivery_address", nullable = false)
    private String deliveryAddress;

    /** Stored in paise (smallest unit) to avoid floating point errors. */
    @Column(name = "amount_paise", nullable = false)
    private long amountPaise;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status = OrderStatus.CREATED;

    /** Optimistic locking: two parallel updates of the same order cannot both win. */
    @Version
    private Long version;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DeliveryOrder() {
        // required by JPA
    }

    public DeliveryOrder(User customer, String description, String pickupAddress,
                         String deliveryAddress, long amountPaise) {
        this.customer = customer;
        this.description = description;
        this.pickupAddress = pickupAddress;
        this.deliveryAddress = deliveryAddress;
        this.amountPaise = amountPaise;
    }

    /** Single place where status changes are validated. */
    public void moveTo(OrderStatus next) {
        if (!status.canMoveTo(next)) {
            throw new IllegalStateException("Cannot change order status from " + status + " to " + next);
        }
        this.status = next;
    }

    public void assignTo(User agent) {
        moveTo(OrderStatus.ASSIGNED);
        this.agent = agent;
    }

    public boolean isOwnedBy(Long userId) {
        return customer.getId().equals(userId);
    }

    public boolean isAssignedTo(Long userId) {
        return agent != null && agent.getId().equals(userId);
    }

    public Long getId() { return id; }
    public User getCustomer() { return customer; }
    public User getAgent() { return agent; }
    public String getDescription() { return description; }
    public String getPickupAddress() { return pickupAddress; }
    public String getDeliveryAddress() { return deliveryAddress; }
    public long getAmountPaise() { return amountPaise; }
    public OrderStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    /** Used only by tests. */
    public void setId(Long id) { this.id = id; }
}
