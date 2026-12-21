package com.coderabbitdemo.orders.reconciliation;

import com.coderabbitdemo.orders.api.dto.CreateOrderRequest;
import com.coderabbitdemo.orders.api.dto.OrderLineDto;
import com.coderabbitdemo.orders.domain.Order;
import com.coderabbitdemo.orders.pricing.PricingCalculator;
import com.coderabbitdemo.orders.repository.OrderRepository;
import com.coderabbitdemo.orders.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReconciliationTest {

    private OrderService orderService;
    private final StatementParser parser = new StatementParser();
    private ReconciliationService reconciliation;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(new OrderRepository(), new PricingCalculator());
        reconciliation = new ReconciliationService(orderService);
    }

    private Order placeOrder(String unitPrice) {
        return orderService.create(new CreateOrderRequest(
                "CUST-1",
                List.of(new OrderLineDto("SKU-1", 1, new BigDecimal(unitPrice))),
                "GBP"));
    }

    private static String entry(String indicator, String amount, String currency, String reference) {
        return """
                <Ntry>
                  <Amt Ccy="%s">%s</Amt>
                  <CdtDbtInd>%s</CdtDbtInd>
                  <NtryDtls><TxDtls><RmtInf><Ustrd>%s</Ustrd></RmtInf></TxDtls></NtryDtls>
                </Ntry>
                """.formatted(currency, amount, indicator, reference);
    }

    private static String statement(String... entries) {
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <Document xmlns="urn:iso:std:iso:20022:tech:xsd:camt.053.001.02">
                  <BkToCstmrStmt><Stmt>%s</Stmt></BkToCstmrStmt>
                </Document>
                """.formatted(String.join("", entries));
    }

    @Test
    @DisplayName("reads credit entries and skips debits")
    void parsesCreditsOnly() {
        List<StatementEntry> entries = parser.parse(statement(
                entry("CRDT", "20.00", "GBP", "ref-1"),
                entry("DBIT", "5.00", "GBP", "bank fee")));

        assertThat(entries).containsExactly(new StatementEntry("ref-1", new BigDecimal("20.00"), "GBP"));
    }

    @Test
    @DisplayName("rejects a statement that is not XML")
    void rejectsBadXml() {
        assertThatThrownBy(() -> parser.parse("not xml"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("sorts payments into matched, mismatched and unmatched")
    void reconcilesStatement() {
        Order paidInFull = placeOrder("20.00");
        Order underpaid = placeOrder("50.00");

        ReconciliationReport report = reconciliation.reconcile(parser.parse(statement(
                entry("CRDT", "20.00", "GBP", paidInFull.id().toString()),
                entry("CRDT", "45.00", "GBP", underpaid.id().toString()),
                entry("CRDT", "12.00", "GBP", "INVOICE 4471"))));

        assertThat(report.entriesRead()).isEqualTo(3);
        assertThat(report.matched()).containsExactly(paidInFull.id());
        assertThat(report.mismatched()).extracting(ReconciliationReport.Mismatch::orderId)
                .containsExactly(underpaid.id());
        assertThat(report.unmatchedReferences()).containsExactly("INVOICE 4471");
    }
}
