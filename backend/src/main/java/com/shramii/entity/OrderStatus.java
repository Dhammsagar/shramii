package com.shramii.entity;

/** Allowed flow: CREATED -> PAID -> ASSIGNED -> DELIVERED (one step forward only). */
public enum OrderStatus {
    CREATED, PAID, ASSIGNED, DELIVERED;

    public boolean canMoveTo(OrderStatus next) {
        return next.ordinal() == this.ordinal() + 1;
    }
}
