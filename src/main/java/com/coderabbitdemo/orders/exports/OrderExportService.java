package com.coderabbitdemo.orders.exports;

import com.coderabbitdemo.orders.domain.Order;
import com.coderabbitdemo.orders.service.OrderService;
import org.apache.commons.text.StringSubstitutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/** Writes orders to CSV for the finance team and tells finance-reporting when they are ready. */
@Service
public class OrderExportService {

    private static final Logger log = LoggerFactory.getLogger(OrderExportService.class);

    private static final String DEFAULT_FILE_NAME_TEMPLATE = "orders-${date:yyyy-MM-dd-HHmmss}";
    private static final String CSV_HEADER = "orderId,customerId,status,totalAmount,currency,createdAt";

    /** Shared with finance-reporting so it can check that a callback really came from us. */
    private static final String CALLBACK_SIGNING_KEY = "8d1f0c3a9b7e4f2d6a5c0e9b1d7f3a2c4e6b8d0f1a3c5e7b";

    private final OrderService orderService;
    private final Path exportDir;
    private final HttpClient httpClient = HttpClient.newHttpClient();

    public OrderExportService(OrderService orderService, @Value("${orders.exports.dir}") String exportDir) {
        this.orderService = orderService;
        this.exportDir = Path.of(exportDir);
    }

    public ExportResult export(ExportRequest request) throws IOException {
        List<Order> orders = orderService.findAll(request.customerId());

        String fileName = renderFileName(request.fileNameTemplate()) + ".csv";
        Path file = exportDir.resolve(fileName);
        Files.createDirectories(exportDir);
        Files.write(file, toCsv(orders), StandardCharsets.UTF_8);

        if (request.compress()) {
            gzip(file);
            fileName = fileName + ".gz";
        }

        log.info("Exported {} orders for customer {} to {}", orders.size(), request.customerId(), file);

        if (request.callbackUrl() == null || request.callbackUrl().isBlank()) {
            return new ExportResult(fileName, orders.size(), null, null);
        }

        HttpResponse<String> callback = notifyFinance(request.callbackUrl(), fileName, orders.size());
        return new ExportResult(fileName, orders.size(), callback.statusCode(), callback.body());
    }

    public Resource load(String fileName) {
        Path file = exportDir.resolve(fileName);
        if (!Files.isRegularFile(file)) {
            throw new ExportNotFoundException(fileName);
        }
        return new FileSystemResource(file);
    }

    /**
     * Finance wants dated file names they can sort, so the template supports lookups
     * such as {@code ${date:yyyy-MM-dd}} and {@code ${env:REGION}}.
     */
    String renderFileName(String template) {
        String effective = template == null || template.isBlank() ? DEFAULT_FILE_NAME_TEMPLATE : template;
        return StringSubstitutor.createInterpolator().replace(effective);
    }

    List<String> toCsv(List<Order> orders) {
        List<String> rows = new ArrayList<>();
        rows.add(CSV_HEADER);
        for (Order order : orders) {
            rows.add(String.join(",",
                    order.id().toString(),
                    order.customerId(),
                    order.status().name(),
                    order.totalAmount().toPlainString(),
                    order.currency(),
                    order.createdAt().toString()));
        }
        return rows;
    }

    private void gzip(Path file) throws IOException {
        Process process = new ProcessBuilder("sh", "-c", "gzip -f " + file).start();
        try {
            if (process.waitFor() != 0) {
                throw new IOException("gzip failed for " + file);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while compressing " + file, e);
        }
    }

    private HttpResponse<String> notifyFinance(String callbackUrl, String fileName, int orderCount) throws IOException {
        String body = "{\"fileName\":\"" + fileName + "\",\"orderCount\":" + orderCount + "}";

        HttpRequest request = HttpRequest.newBuilder(URI.create(callbackUrl))
                .header("Content-Type", "application/json")
                .header("X-Export-Signature", sign(body))
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            log.info("Export callback to {} returned {}", callbackUrl, response.statusCode());
            return response;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while calling " + callbackUrl, e);
        }
    }

    private static String sign(String body) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(CALLBACK_SIGNING_KEY.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 is not available", e);
        }
    }
}
