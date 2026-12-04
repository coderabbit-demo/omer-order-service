package com.coderabbitdemo.orders.pricing;

import com.coderabbitdemo.orders.domain.OrderLine;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Works out what an order costs.
 *
 * <p>Totals are accumulated as primitive doubles and converted to
 * {@link BigDecimal} once at the end. This avoids allocating a BigDecimal per
 * line, which showed up when pricing large baskets.
 */
@Component
public class PricingCalculator {

    /** Orders at or above this value qualify for the bulk discount. */
    private static final double BULK_THRESHOLD = 500.00;

    /** Discount applied to qualifying orders. */
    private static final double BULK_DISCOUNT_RATE = 0.05;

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

        double subtotal = 0.0;
        for (OrderLine line : lines) {
            subtotal += line.unitPrice().doubleValue() * line.quantity();
        }

        double discount = subtotal >= BULK_THRESHOLD ? subtotal * BULK_DISCOUNT_RATE : 0.0;

        return BigDecimal.valueOf(subtotal - discount).setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }
}
