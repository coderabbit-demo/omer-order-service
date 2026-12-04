package com.coderabbitdemo.orders.refund;

import java.math.BigDecimal;

/**
 * The outcome of applying {@link RefundPolicy} to an order.
 *
 * @param allowed      whether a refund may go ahead
 * @param refundAmount what the customer gets back, zero when refused
 * @param restockingFee what was withheld, zero when refused or fully refunded
 * @param reason       why the refund was refused, null when allowed
 */
public record RefundQuote(boolean allowed, BigDecimal refundAmount, BigDecimal restockingFee, String reason) {

    static RefundQuote full(BigDecimal total) {
        return new RefundQuote(true, total, BigDecimal.ZERO, null);
    }

    static RefundQuote refused(String reason) {
        return new RefundQuote(false, BigDecimal.ZERO, BigDecimal.ZERO, reason);
    }
}
