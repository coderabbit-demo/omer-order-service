package com.coderabbitdemo.orders.repository;

import com.coderabbitdemo.orders.domain.Order;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory order store.
 *
 * <p>Deliberately not a real database: this is a demo service and the
 * persistence layer is not the point. Data is lost on restart.
 */
@Repository
public class OrderRepository {

    private final Map<UUID, Order> orders = new ConcurrentHashMap<>();

    public Order save(Order order) {
        orders.put(order.id(), order);
        return order;
    }

    public Optional<Order> findById(UUID id) {
        return Optional.ofNullable(orders.get(id));
    }

    public List<Order> findAll() {
        return List.copyOf(orders.values());
    }

    public List<Order> findByCustomerId(String customerId) {
        return orders.values().stream()
                .filter(order -> order.customerId().equals(customerId))
                .toList();
    }

    public boolean deleteById(UUID id) {
        return orders.remove(id) != null;
    }
}
