package com.coderabbitdemo.orders.exports;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

/**
 * Order exports for the finance team.
 *
 * <p>finance-reporting calls POST to build a CSV of orders, then downloads it
 * once the callback fires.
 */
@RestController
@RequestMapping("/api/exports")
public class ExportController {

    private final OrderExportService exportService;

    public ExportController(OrderExportService exportService) {
        this.exportService = exportService;
    }

    /** Build an export. Returns 201 with the file name to download. */
    @PostMapping
    public ResponseEntity<ExportResult> create(@RequestBody ExportRequest request) throws IOException {
        return ResponseEntity.status(HttpStatus.CREATED).body(exportService.export(request));
    }

    /** Download a finished export by the file name returned from POST. */
    @GetMapping("/download")
    public ResponseEntity<Resource> download(@RequestParam("file") String fileName) {
        Resource export = exportService.load(fileName);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(export);
    }
}
