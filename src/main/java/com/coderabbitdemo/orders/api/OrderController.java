package com.coderabbitdemo.orders.api;

import com.coderabbitdemo.orders.api.dto.CreateOrderRequest;
import com.coderabbitdemo.orders.api.dto.OrderEventDto;
import com.coderabbitdemo.orders.api.dto.OrderResponse;
import com.coderabbitdemo.orders.audit.OrderEventLog;
import com.coderabbitdemo.orders.api.dto.UpdateStatusRequest;
import com.coderabbitdemo.orders.domain.Order;
import com.coderabbitdemo.orders.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;
import java.util.UUID;

/**
 * Public HTTP API for orders.
 *
 * <p>Every response here is part of a contract consumed by fulfilment-service,
 * which lives in a different repository.
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final OrderEventLog eventLog;

    public OrderController(OrderService orderService, OrderEventLog eventLog) {
        this.orderService = orderService;
        this.eventLog = eventLog;
    }

    /** Create a new order. Returns 201 with a Location header. */
    @PostMapping
    public ResponseEntity<OrderResponse> create(
            @Valid @RequestBody CreateOrderRequest request,
            UriComponentsBuilder uriBuilder) {

        Order order = orderService.create(request);

        var location = uriBuilder.path("/api/orders/{id}").buildAndExpand(order.id()).toUri();
        return ResponseEntity.created(location).body(OrderResponse.from(order));
    }

    /** Fetch one order by id. This is the endpoint fulfilment-service calls. */
    @GetMapping("/{id}")
    public OrderResponse getById(@PathVariable UUID id) {
        return OrderResponse.from(orderService.findById(id));
    }

    /** List orders, optionally filtered by customer. */
    @GetMapping
    public List<OrderResponse> list(@RequestParam(required = false) String customerId) {
        return orderService.findAll(customerId).stream()
                .map(OrderResponse::from)
                .toList();
    }

    /** Move an order to a new status, if the lifecycle allows it. */
    @PatchMapping("/{id}/status")
    public OrderResponse updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateStatusRequest request) {

        return OrderResponse.from(orderService.updateStatus(id, request.status()));
    }

    /** The history of one order, newest last. Optionally filtered by event type. */
    @GetMapping("/{id}/events")
    public List<OrderEventDto> events(
            @PathVariable UUID id,
            @RequestParam(required = false) String type) {

        orderService.findById(id);

        List<com.coderabbitdemo.orders.audit.OrderEvent> found = type == null || type.isBlank()
                ? eventLog.findByOrderId(id)
                : eventLog.findByOrderIdAndType(id, type);

        return found.stream().map(OrderEventDto::from).toList();
    }

    /** Cancel an order. */
    @DeleteMapping("/{id}")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable UUID id) {
        orderService.cancel(id);
    }
}
