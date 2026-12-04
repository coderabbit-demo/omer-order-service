package com.coderabbitdemo.orders.pricing;

import com.coderabbitdemo.orders.domain.OrderLine;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Works out what an order costs.
 *
 * <p>Money is handled with {@link BigDecimal} throughout and rounded only once,
 * at the end, using {@link RoundingMode#HALF_UP}.
 */
@Component
public class PricingCalculator {

    /** Orders at or above this value qualify for the bulk discount. */
    private static final BigDecimal BULK_THRESHOLD = new BigDecimal("500.00");

    /** Discount applied to qualifying orders. */
    private static final BigDecimal BULK_DISCOUNT_RATE = new BigDecimal("0.05");

    private static final int MONEY_SCALE = 2;

    /**
     * Total payable for the given lines, after any bulk discount.
     *
     * @param lines the order lines, must not be empty
     * @return the total, scaled to 2 decimal places
     */
    public BigDecimal totalFor(List<OrderLine> lines) {
        if (lines == null || lines.isEmpty()) {
            throw new IllegalArgumentException("an order must have at least one line");
        }

        BigDecimal subtotal = lines.stream()
                .map(OrderLine::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal discount = qualifiesForBulkDiscount(subtotal)
                ? subtotal.multiply(BULK_DISCOUNT_RATE)
                : BigDecimal.ZERO;

        return subtotal.subtract(discount).setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    private boolean qualifiesForBulkDiscount(BigDecimal subtotal) {
        return subtotal.compareTo(BULK_THRESHOLD) >= 0;
    }
}
