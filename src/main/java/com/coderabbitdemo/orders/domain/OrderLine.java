package com.coderabbitdemo.orders.domain;

import java.math.BigDecimal;

/**
 * A single line on an order.
 *
 * @param sku       stock keeping unit, unique per product
 * @param quantity  number of units ordered, always positive
 * @param unitPrice price of one unit, excluding tax
 */
public record OrderLine(String sku, int quantity, BigDecimal unitPrice) {

    public OrderLine {
        if (sku == null || sku.isBlank()) {
            throw new IllegalArgumentException("sku must not be blank");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive, got " + quantity);
        }
        if (unitPrice == null || unitPrice.signum() < 0) {
            throw new IllegalArgumentException("unitPrice must not be negative");
        }
    }

    /** Line total before tax and before any order-level discount. */
    public BigDecimal lineTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
