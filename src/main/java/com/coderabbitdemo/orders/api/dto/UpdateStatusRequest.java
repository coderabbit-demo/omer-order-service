package com.coderabbitdemo.orders.api.dto;

import com.coderabbitdemo.orders.domain.OrderStatus;
import jakarta.validation.constraints.NotNull;

/** Payload for PATCH /api/orders/{id}/status. */
public record UpdateStatusRequest(

        @NotNull(message = "status is required")
        OrderStatus status) {
}
