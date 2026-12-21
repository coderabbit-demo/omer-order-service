package com.coderabbitdemo.orders.exports;

/**
 * Payload for POST /api/exports.
 *
 * @param customerId       only export this customer's orders; all orders when blank
 * @param fileNameTemplate file name without extension. Supports lookups such as
 *                         {@code orders-${date:yyyy-MM-dd}}; defaults to a timestamped name
 * @param compress         gzip the file after writing it
 * @param callbackUrl      optional URL that is POSTed to once the export is ready,
 *                         so finance-reporting can pick the file up
 */
public record ExportRequest(
        String customerId,
        String fileNameTemplate,
        boolean compress,
        String callbackUrl) {
}
