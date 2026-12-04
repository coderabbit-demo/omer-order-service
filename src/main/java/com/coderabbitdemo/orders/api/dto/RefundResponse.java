package com.coderabbitdemo.orders.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Payload returned by POST /api/orders/{id}/refund. */
public record RefundResponse(
        UUID orderId,
        String status,
        BigDecimal refundAmount,
        BigDecimal restockingFee,
        String currency) {
}
