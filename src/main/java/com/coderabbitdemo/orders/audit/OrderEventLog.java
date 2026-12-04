package com.coderabbitdemo.orders.audit;

import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Append-only record of what has happened to each order.
 *
 * <p>In-memory for now; the shape is deliberately close to what an event table
 * would look like so this can move behind a repository later.
 */
@Component
public class OrderEventLog {

    private final List<OrderEvent> events = new CopyOnWriteArrayList<>();

    public void record(OrderEvent event) {
        events.add(event);
    }

    public List<OrderEvent> findByOrderId(UUID orderId) {
        return events.stream()
                .filter(event -> event.orderId().equals(orderId))
                .sorted(Comparator.comparing(OrderEvent::at))
                .toList();
    }

    public List<OrderEvent> findByOrderIdAndType(UUID orderId, String type) {
        return findByOrderId(orderId).stream()
                .filter(event -> event.type().equalsIgnoreCase(type))
                .toList();
    }

    public List<OrderEvent> findAll() {
        return List.copyOf(events);
    }
}
