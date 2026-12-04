package com.coderabbitdemo.orders.service;

import java.util.UUID;

/** Thrown when an order id does not resolve to a stored order. */
public class OrderNotFoundException extends RuntimeException {

    public OrderNotFoundException(UUID id) {
        super("No order found with id " + id);
    }
}
