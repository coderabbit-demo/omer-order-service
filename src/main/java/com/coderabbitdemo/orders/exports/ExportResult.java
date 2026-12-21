package com.coderabbitdemo.orders.exports;

/**
 * Response for POST /api/exports.
 *
 * @param fileName         name to pass to GET /api/exports/download
 * @param orderCount       number of orders written
 * @param callbackStatus   HTTP status the callback returned, if one was requested
 * @param callbackResponse body the callback returned, so the caller can see why it failed
 */
public record ExportResult(
        String fileName,
        int orderCount,
        Integer callbackStatus,
        String callbackResponse) {
}
