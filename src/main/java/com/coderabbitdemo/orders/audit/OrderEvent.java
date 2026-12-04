package com.coderabbitdemo.orders.audit;

import java.time.Instant;
import java.util.UUID;

/**
 * Something that happened to an order.
 *
 * @param id      unique id for the event itself
 * @param orderId the order the event belongs to
 * @param type    short machine-readable name, e.g. ORDER_CREATED
 * @param detail  human-readable description
 * @param at      when it happened
 */
public record OrderEvent(UUID id, UUID orderId, String type, String detail, Instant at) {

    public static OrderEvent of(UUID orderId, String type, String detail) {
        return new OrderEvent(UUID.randomUUID(), orderId, type, detail, Instant.now());
    }
}
