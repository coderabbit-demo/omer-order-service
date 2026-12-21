package com.coderabbitdemo.orders.reconciliation;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Finance uploads the day's camt.053 bank statement here and gets back which
 * orders were paid, which were paid the wrong amount, and which payments we
 * could not tie to an order.
 */
@RestController
@RequestMapping("/api/reconciliation")
public class ReconciliationController {

    private final StatementParser statementParser;
    private final ReconciliationService reconciliationService;

    public ReconciliationController(StatementParser statementParser, ReconciliationService reconciliationService) {
        this.statementParser = statementParser;
        this.reconciliationService = reconciliationService;
    }

    @PostMapping(consumes = {MediaType.APPLICATION_XML_VALUE, MediaType.TEXT_XML_VALUE})
    public ReconciliationReport reconcile(@RequestBody String statementXml) {
        return reconciliationService.reconcile(statementParser.parse(statementXml));
    }
}
