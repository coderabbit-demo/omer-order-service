package com.coderabbitdemo.orders.service;

import com.coderabbitdemo.orders.api.dto.CreateOrderRequest;
import com.coderabbitdemo.orders.domain.Order;
import com.coderabbitdemo.orders.domain.OrderLine;
import com.coderabbitdemo.orders.domain.OrderStatus;
import com.coderabbitdemo.orders.pricing.PricingCalculator;
import com.coderabbitdemo.orders.refund.RefundPolicy;
import com.coderabbitdemo.orders.refund.RefundQuote;
import com.coderabbitdemo.orders.repository.OrderRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Business rules for creating and transitioning orders. */
@Service
public class OrderService {

    /** Which statuses an order is allowed to move to from each state. */
    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED_TRANSITIONS = Map.of(
            OrderStatus.PENDING, EnumSet.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED),
            OrderStatus.CONFIRMED, EnumSet.of(OrderStatus.SHIPPED, OrderStatus.CANCELLED),
            OrderStatus.SHIPPED, EnumSet.noneOf(OrderStatus.class),
            OrderStatus.CANCELLED, EnumSet.noneOf(OrderStatus.class));

    private final OrderRepository repository;
    private final PricingCalculator pricingCalculator;
    private final RefundPolicy refundPolicy;

    public OrderService(OrderRepository repository, PricingCalculator pricingCalculator,
                        RefundPolicy refundPolicy) {
        this.repository = repository;
        this.pricingCalculator = pricingCalculator;
        this.refundPolicy = refundPolicy;
    }

    public Order create(CreateOrderRequest request) {
        List<OrderLine> lines = request.lines().stream()
                .map(dto -> new OrderLine(dto.sku(), dto.quantity(), dto.unitPrice()))
                .toList();

        Instant now = Instant.now();
        Order order = new Order(
                UUID.randomUUID(),
                request.customerId(),
                lines,
                OrderStatus.PENDING,
                pricingCalculator.totalFor(lines),
                request.currency(),
                now,
                now);

        return repository.save(order);
    }

    public Order findById(UUID id) {
        return repository.findById(id).orElseThrow(() -> new OrderNotFoundException(id));
    }

    public List<Order> findAll(String customerId) {
        return customerId == null || customerId.isBlank()
                ? repository.findAll()
                : repository.findByCustomerId(customerId);
    }

    public Order updateStatus(UUID id, OrderStatus newStatus) {
        Order order = findById(id);

        if (!ALLOWED_TRANSITIONS.getOrDefault(order.status(), Set.of()).contains(newStatus)) {
            throw new InvalidStatusTransitionException(order.status(), newStatus);
        }

        return repository.save(order.withStatus(newStatus));
    }

    /**
     * Refunds an order according to {@link RefundPolicy} and marks it REFUNDED.
     *
     * @return the quote that was applied
     */
    public RefundQuote refund(UUID id) {
        Order order = findById(id);

        RefundQuote quote = refundPolicy.quoteFor(order, Instant.now());
        if (!quote.allowed()) {
            throw new RefundNotAllowedException(id, quote.reason());
        }

        repository.save(order.withStatus(OrderStatus.REFUNDED));
        return quote;
    }

    public void cancel(UUID id) {
        updateStatus(id, OrderStatus.CANCELLED);
    }
}
