package com.coderabbitdemo.orders.reconciliation;

import com.coderabbitdemo.orders.domain.Order;
import com.coderabbitdemo.orders.service.OrderNotFoundException;
import com.coderabbitdemo.orders.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Matches money received against what each order costs.
 *
 * <p>Read-only for now: finance want to see the report before we start
 * changing order state from it.
 */
@Service
public class ReconciliationService {

    private static final Logger log = LoggerFactory.getLogger(ReconciliationService.class);

    private final OrderService orderService;

    public ReconciliationService(OrderService orderService) {
        this.orderService = orderService;
    }

    public ReconciliationReport reconcile(List<StatementEntry> entries) {
        List<UUID> matched = new ArrayList<>();
        List<ReconciliationReport.Mismatch> mismatched = new ArrayList<>();
        List<String> unmatched = new ArrayList<>();

        for (StatementEntry entry : entries) {
            Optional<Order> order = orderFor(entry.reference());

            if (order.isEmpty()) {
                unmatched.add(entry.reference());
                continue;
            }

            Order paid = order.get();
            if (paid.totalAmount().equals(entry.amount()) && paid.currency().equals(entry.currency())) {
                matched.add(paid.id());
            } else {
                mismatched.add(new ReconciliationReport.Mismatch(
                        paid.id(), paid.totalAmount(), paid.currency(), entry.amount(), entry.currency()));
            }
        }

        log.info("Reconciled {} statement entries: {} matched, {} mismatched, {} unmatched",
                entries.size(), matched.size(), mismatched.size(), unmatched.size());

        return new ReconciliationReport(entries.size(), matched, mismatched, unmatched);
    }

    private Optional<Order> orderFor(String reference) {
        try {
            return Optional.of(orderService.findById(UUID.fromString(reference.trim())));
        } catch (IllegalArgumentException | OrderNotFoundException e) {
            return Optional.empty();
        }
    }
}
