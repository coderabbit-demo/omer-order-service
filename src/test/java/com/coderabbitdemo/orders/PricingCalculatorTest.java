package com.coderabbitdemo.orders;

import com.coderabbitdemo.orders.domain.OrderLine;
import com.coderabbitdemo.orders.pricing.PricingCalculator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PricingCalculatorTest {

    private final PricingCalculator calculator = new PricingCalculator();

    @Test
    @DisplayName("sums line totals when the order is below the bulk threshold")
    void sumsLinesBelowThreshold() {
        List<OrderLine> lines = List.of(
                new OrderLine("SKU-1", 2, new BigDecimal("10.00")),
                new OrderLine("SKU-2", 1, new BigDecimal("5.50")));

        assertThat(calculator.totalFor(lines)).isEqualByComparingTo("25.50");
    }

    @Test
    @DisplayName("applies a 5% discount at exactly the bulk threshold")
    void appliesDiscountAtThreshold() {
        List<OrderLine> lines = List.of(new OrderLine("SKU-1", 5, new BigDecimal("100.00")));

        // 500.00 - 5% = 475.00
        assertThat(calculator.totalFor(lines)).isEqualByComparingTo("475.00");
    }

    @Test
    @DisplayName("rounds half up to two decimal places")
    void roundsHalfUp() {
        List<OrderLine> lines = List.of(new OrderLine("SKU-1", 3, new BigDecimal("199.99")));

        // 599.97 - 5% = 569.9715 -> 569.97
        assertThat(calculator.totalFor(lines)).isEqualByComparingTo("569.97");
    }

    @Test
    @DisplayName("rejects an empty order")
    void rejectsEmptyOrder() {
        assertThatThrownBy(() -> calculator.totalFor(List.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at least one line");
    }
}
