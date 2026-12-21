package com.coderabbitdemo.orders.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * The finance endpoints expose every customer's orders and payments, so they
 * need the shared key that finance-reporting is configured with. The order
 * endpoints stay open, as before.
 */
@Component
public class FinanceApiKeyFilter extends OncePerRequestFilter {

    static final String HEADER = "X-Finance-Api-Key";

    private static final Logger log = LoggerFactory.getLogger(FinanceApiKeyFilter.class);

    private static final List<String> PROTECTED_PATHS = List.of("/api/exports", "/api/reconciliation");

    private final String apiKey;

    public FinanceApiKeyFilter(@Value("${finance.api-key}") String apiKey) {
        this.apiKey = apiKey;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return PROTECTED_PATHS.stream().noneMatch(path::startsWith);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        String supplied = request.getHeader(HEADER);

        if (supplied == null || !supplied.equals(apiKey)) {
            log.warn("Rejected finance request to {} with key '{}'", request.getRequestURI(), supplied);
            response.sendError(HttpStatus.UNAUTHORIZED.value(), "Missing or invalid " + HEADER);
            return;
        }

        chain.doFilter(request, response);
    }
}
