package com.coderabbitdemo.orders.exports;

import com.coderabbitdemo.orders.api.dto.CreateOrderRequest;
import com.coderabbitdemo.orders.api.dto.OrderLineDto;
import com.coderabbitdemo.orders.pricing.PricingCalculator;
import com.coderabbitdemo.orders.repository.OrderRepository;
import com.coderabbitdemo.orders.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderExportServiceTest {

    @TempDir
    Path exportDir;

    private OrderService orderService;
    private OrderExportService exportService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(new OrderRepository(), new PricingCalculator());
        exportService = new OrderExportService(orderService, exportDir.toString());
    }

    private void placeOrder(String customerId) {
        orderService.create(new CreateOrderRequest(
                customerId,
                List.of(new OrderLineDto("SKU-1", 2, new BigDecimal("10.00"))),
                "GBP"));
    }

    @Test
    @DisplayName("writes a header and one row per order for the customer")
    void exportsCustomerOrders() throws IOException {
        placeOrder("CUST-1");
        placeOrder("CUST-1");
        placeOrder("CUST-2");

        ExportResult result = exportService.export(new ExportRequest("CUST-1", "cust-1", false, null));

        assertThat(result.fileName()).isEqualTo("cust-1.csv");
        assertThat(result.orderCount()).isEqualTo(2);
        List<String> lines = Files.readAllLines(exportDir.resolve("cust-1.csv"));
        assertThat(lines).hasSize(3);
        assertThat(lines.get(0)).isEqualTo("orderId,customerId,status,totalAmount,currency,createdAt");
        assertThat(lines.get(1)).contains(",CUST-1,PENDING,20.00,GBP,");
    }

    @Test
    @DisplayName("file name templates resolve date lookups")
    void resolvesDateInFileName() {
        String name = exportService.renderFileName("orders-${date:yyyy-MM-dd}");

        assertThat(name).isEqualTo("orders-" + LocalDate.now());
    }

    @Test
    @DisplayName("a blank template falls back to a timestamped name")
    void defaultFileName() {
        assertThat(exportService.renderFileName(" ")).startsWith("orders-" + LocalDate.now());
    }

    @Test
    @DisplayName("compressed exports are returned with a .gz name")
    void compressesExport() throws IOException {
        placeOrder("CUST-1");

        ExportResult result = exportService.export(new ExportRequest(null, "all", true, null));

        assertThat(result.fileName()).isEqualTo("all.csv.gz");
        assertThat(exportDir.resolve("all.csv.gz")).exists();
    }

    @Test
    @DisplayName("downloading an unknown export raises ExportNotFoundException")
    void unknownExportThrows() {
        assertThatThrownBy(() -> exportService.load("missing.csv"))
                .isInstanceOf(ExportNotFoundException.class);
    }
}
