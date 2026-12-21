package com.coderabbitdemo.orders.reconciliation;

import java.math.BigDecimal;

/**
 * One credit line from a bank statement.
 *
 * @param reference the remittance text the customer typed; we ask them to use the order id
 * @param amount    amount received
 * @param currency  ISO currency of the amount
 */
public record StatementEntry(String reference, BigDecimal amount, String currency) {
}
