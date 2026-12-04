package com.coderabbitdemo.orders.service;

import com.coderabbitdemo.orders.domain.OrderStatus;

/** Thrown when a caller asks for a status change the lifecycle does not allow. */
public class InvalidStatusTransitionException extends RuntimeException {

    public InvalidStatusTransitionException(OrderStatus from, OrderStatus to) {
        super("Cannot move an order from " + from + " to " + to);
    }
}
