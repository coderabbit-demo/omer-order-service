package com.coderabbitdemo.orders.reconciliation;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * What finance sees after uploading a statement.
 *
 * @param entriesRead         statement lines read
 * @param matched             orders paid in full
 * @param mismatched          orders paid with the wrong amount or currency
 * @param unmatchedReferences references that do not point at a known order
 */
public record ReconciliationReport(
        int entriesRead,
        List<UUID> matched,
        List<Mismatch> mismatched,
        List<String> unmatchedReferences) {

    /** An order that was paid, but not with what it costs. */
    public record Mismatch(
            UUID orderId,
            BigDecimal expected,
            String expectedCurrency,
            BigDecimal received,
            String receivedCurrency) {
    }
}
