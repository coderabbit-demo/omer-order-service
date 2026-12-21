package com.coderabbitdemo.orders.reconciliation;

import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.IOException;
import java.io.StringReader;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads the credit lines out of an ISO 20022 camt.053 bank statement.
 *
 * <p>Only the fields reconciliation needs are read: each {@code Ntry} element's
 * {@code Amt} (with its {@code Ccy} attribute) and the unstructured remittance
 * text in {@code RmtInf/Ustrd}. Debit entries are skipped.
 */
@Component
public class StatementParser {

    public List<StatementEntry> parse(String statementXml) {
        Document document = read(statementXml);

        NodeList entries = document.getElementsByTagNameNS("*", "Ntry");
        List<StatementEntry> result = new ArrayList<>(entries.getLength());

        for (int i = 0; i < entries.getLength(); i++) {
            Element entry = (Element) entries.item(i);

            if (!"CRDT".equals(text(entry, "CdtDbtInd"))) {
                continue;
            }

            Element amount = (Element) entry.getElementsByTagNameNS("*", "Amt").item(0);
            if (amount == null) {
                throw new IllegalArgumentException("Statement entry " + (i + 1) + " has no Amt");
            }

            result.add(new StatementEntry(
                    text(entry, "Ustrd"),
                    new BigDecimal(amount.getTextContent().trim()),
                    amount.getAttribute("Ccy")));
        }

        return result;
    }

    private Document read(String statementXml) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            DocumentBuilder builder = factory.newDocumentBuilder();
            return builder.parse(new InputSource(new StringReader(statementXml)));
        } catch (ParserConfigurationException | SAXException | IOException e) {
            throw new IllegalArgumentException("Could not read bank statement: " + e.getMessage(), e);
        }
    }

    private static String text(Element parent, String localName) {
        NodeList nodes = parent.getElementsByTagNameNS("*", localName);
        return nodes.getLength() == 0 ? "" : nodes.item(0).getTextContent().trim();
    }
}
