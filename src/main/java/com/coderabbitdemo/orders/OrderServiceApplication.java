package com.coderabbitdemo.orders;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Order Service — the PRODUCER in this demo pair.
 *
 * It owns the Order API contract. fulfilment-service is a consumer of that
 * contract, living in a different repository. Changing the shape of
 * {@code OrderResponse} here can break fulfilment-service at runtime, and
 * nothing in this repository will tell you that.
 */
@SpringBootApplication
public class OrderServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderServiceApplication.class, args);
    }
}
