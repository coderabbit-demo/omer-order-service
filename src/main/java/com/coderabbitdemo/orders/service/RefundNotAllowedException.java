package com.coderabbitdemo.orders.service;

import java.util.UUID;

/** Raised when an order cannot be refunded under the current policy. */
public class RefundNotAllowedException extends RuntimeException {

    public RefundNotAllowedException(UUID orderId, String reason) {
        super("order " + orderId + " cannot be refunded: " + reason);
    }
}
