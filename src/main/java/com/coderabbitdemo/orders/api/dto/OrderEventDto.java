package com.coderabbitdemo.orders.api.dto;

import com.coderabbitdemo.orders.audit.OrderEvent;

import java.time.Instant;
import java.util.UUID;

/** One entry in an order's history, as returned by the API. */
public record OrderEventDto(UUID id, String type, String detail, Instant at) {

    public static OrderEventDto from(OrderEvent event) {
        return new OrderEventDto(event.id(), event.type(), event.detail(), event.at());
    }
}
