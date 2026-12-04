package com.coderabbitdemo.orders;

import com.coderabbitdemo.orders.api.dto.CreateOrderRequest;
import com.coderabbitdemo.orders.api.dto.OrderLineDto;
import com.coderabbitdemo.orders.domain.Order;
import com.coderabbitdemo.orders.domain.OrderStatus;
import com.coderabbitdemo.orders.audit.OrderEventLog;
import com.coderabbitdemo.orders.pricing.PricingCalculator;
import com.coderabbitdemo.orders.repository.OrderRepository;
import com.coderabbitdemo.orders.service.InvalidStatusTransitionException;
import com.coderabbitdemo.orders.service.OrderNotFoundException;
import com.coderabbitdemo.orders.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderServiceTest {

    private OrderService service;

    @BeforeEach
    void setUp() {
        service = new OrderService(new OrderRepository(), new PricingCalculator(), new OrderEventLog());
    }

    private CreateOrderRequest sampleRequest() {
        return new CreateOrderRequest(
                "CUST-1",
                List.of(new OrderLineDto("SKU-1", 2, new BigDecimal("10.00"))),
                "GBP");
    }

    @Test
    @DisplayName("new orders start as PENDING with a calculated total")
    void createsPendingOrder() {
        Order order = service.create(sampleRequest());

        assertThat(order.status()).isEqualTo(OrderStatus.PENDING);
        assertThat(order.totalAmount()).isEqualByComparingTo("20.00");
        assertThat(order.currency()).isEqualTo("GBP");
    }

    @Test
    @DisplayName("PENDING can move to CONFIRMED")
    void allowsPendingToConfirmed() {
        Order order = service.create(sampleRequest());

        Order confirmed = service.updateStatus(order.id(), OrderStatus.CONFIRMED);

        assertThat(confirmed.status()).isEqualTo(OrderStatus.CONFIRMED);
    }

    @Test
    @DisplayName("PENDING cannot jump straight to SHIPPED")
    void rejectsPendingToShipped() {
        Order order = service.create(sampleRequest());

        assertThatThrownBy(() -> service.updateStatus(order.id(), OrderStatus.SHIPPED))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    @Test
    @DisplayName("a shipped order is terminal")
    void shippedIsTerminal() {
        Order order = service.create(sampleRequest());
        service.updateStatus(order.id(), OrderStatus.CONFIRMED);
        service.updateStatus(order.id(), OrderStatus.SHIPPED);

        assertThatThrownBy(() -> service.updateStatus(order.id(), OrderStatus.CANCELLED))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    @Test
    @DisplayName("unknown ids raise OrderNotFoundException")
    void unknownIdThrows() {
        assertThatThrownBy(() -> service.findById(UUID.randomUUID()))
                .isInstanceOf(OrderNotFoundException.class);
    }
}
