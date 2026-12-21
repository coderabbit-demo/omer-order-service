package com.coderabbitdemo.orders.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class FinanceApiKeyFilterTest {

    private final FinanceApiKeyFilter filter = new FinanceApiKeyFilter("test-key");

    private MockHttpServletResponse call(String path, String key) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
        request.setRequestURI(path);
        if (key != null) {
            request.addHeader(FinanceApiKeyFilter.HEADER, key);
        }
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }

    @Test
    @DisplayName("finance endpoints reject a missing key")
    void rejectsMissingKey() throws Exception {
        assertThat(call("/api/exports/download", null).getStatus()).isEqualTo(401);
    }

    @Test
    @DisplayName("finance endpoints reject the wrong key")
    void rejectsWrongKey() throws Exception {
        assertThat(call("/api/reconciliation", "nope").getStatus()).isEqualTo(401);
    }

    @Test
    @DisplayName("finance endpoints accept the configured key")
    void acceptsKey() throws Exception {
        assertThat(call("/api/exports", "test-key").getStatus()).isEqualTo(200);
    }

    @Test
    @DisplayName("order endpoints stay open")
    void orderEndpointsOpen() throws Exception {
        assertThat(call("/api/orders", null).getStatus()).isEqualTo(200);
    }
}
