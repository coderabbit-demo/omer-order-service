package com.coderabbitdemo.orders.domain;

/** Lifecycle states an order moves through. */
public enum OrderStatus {
    PENDING,
    CONFIRMED,
    SHIPPED,
    CANCELLED,
    REFUNDED
}
