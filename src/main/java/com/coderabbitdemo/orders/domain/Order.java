package com.coderabbitdemo.orders.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * An order placed by a customer.
 *
 * <p>Orders are immutable; status transitions produce a new instance.
 */
public record Order(
        UUID id,
        String customerId,
        List<OrderLine> lines,
        OrderStatus status,
        BigDecimal totalAmount,
        String currency,
        Instant createdAt,
        Instant updatedAt) {

    public Order withStatus(OrderStatus newStatus) {
        return new Order(id, customerId, lines, newStatus, totalAmount, currency, createdAt, Instant.now());
    }

    /** An order can only be shipped once it has been confirmed. */
    public boolean isShippable() {
        return status == OrderStatus.CONFIRMED;
    }
}
