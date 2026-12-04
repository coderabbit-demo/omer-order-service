package com.coderabbitdemo.orders.api.dto;

import com.coderabbitdemo.orders.domain.Order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * The public shape of an order.
 *
 * <p><b>THIS IS A PUBLISHED CONTRACT.</b> fulfilment-service, in a separate
 * repository, deserialises this exact structure. Renaming a field, changing a
 * type, or removing a value from {@code status} will break that service at
 * runtime. Nothing in this repository will warn you.
 *
 * <p>This is the class the cross-repo demo changes.
 */
public record OrderResponse(
        UUID id,
        String customerId,
        List<OrderLineDto> lines,
        String status,
        BigDecimal totalAmount,
        String currency,
        Instant createdAt,
        Instant updatedAt) {

    public static OrderResponse from(Order order) {
        List<OrderLineDto> lineDtos = order.lines().stream()
                .map(line -> new OrderLineDto(line.sku(), line.quantity(), line.unitPrice()))
                .toList();

        return new OrderResponse(
                order.id(),
                order.customerId(),
                lineDtos,
                order.status().name(),
                order.totalAmount(),
                order.currency(),
                order.createdAt(),
                order.updatedAt());
    }
}
