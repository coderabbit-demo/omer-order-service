package com.coderabbitdemo.orders.refund;

import com.coderabbitdemo.orders.domain.Order;
import com.coderabbitdemo.orders.domain.OrderStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;

/** Works out how much of an order is refundable, and what it costs the customer. */
@Component
public class RefundPolicy {

    private static final Duration FULL_REFUND_WINDOW = Duration.ofDays(14);
    private static final Duration REFUND_CUTOFF = Duration.ofDays(30);

    private static final BigDecimal LOW_BAND = new BigDecimal("100.00");
    private static final BigDecimal HIGH_BAND = new BigDecimal("500.00");

    private static final BigDecimal LOW_FEE_RATE = new BigDecimal("0.05");
    private static final BigDecimal MID_FEE_RATE = new BigDecimal("0.10");
    private static final BigDecimal HIGH_FEE_RATE = new BigDecimal("0.15");

    private static final BigDecimal FEE_CAP = new BigDecimal("50.00");

    private static final int MONEY_SCALE = 2;

    public RefundQuote quoteFor(Order order, Instant now) {
        Duration age = Duration.between(order.createdAt(), now);

        if (age.compareTo(REFUND_CUTOFF) > 0) {
            return RefundQuote.refused("order is older than the 30 day refund window");
        }

        return switch (order.status()) {
            case PENDING -> RefundQuote.refused("nothing has been taken for a pending order");
            case REFUNDED -> RefundQuote.refused("order has already been refunded");
            case CANCELLED -> RefundQuote.full(order.totalAmount());
            case CONFIRMED -> age.compareTo(FULL_REFUND_WINDOW) <= 0
                    ? RefundQuote.full(order.totalAmount())
                    : withRestockingFee(order);
            case SHIPPED -> withRestockingFee(order);
        };
    }

    private RefundQuote withRestockingFee(Order order) {
        BigDecimal total = order.totalAmount();
        BigDecimal rate = rateFor(total);

        BigDecimal fee = total.multiply(rate).min(FEE_CAP).setScale(MONEY_SCALE, RoundingMode.HALF_UP);

        return new RefundQuote(true, total.subtract(fee), fee, null);
    }

    private BigDecimal rateFor(BigDecimal total) {
        if (total.compareTo(LOW_BAND) < 0) {
            return LOW_FEE_RATE;
        }
        if (total.compareTo(HIGH_BAND) <= 0) {
            return MID_FEE_RATE;
        }
        return HIGH_FEE_RATE;
    }
}
