package com.unibox.gateway.filter;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicReference;

class CorrelationIdFilterTest {

    private final CorrelationIdFilter filter = new CorrelationIdFilter();

    @Test
    void keepsAWellFormedIncomingId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(CorrelationIdFilter.HEADER, "abc-12345678");
        MockHttpServletResponse response = new MockHttpServletResponse();

        AtomicReference<String> forwarded = new AtomicReference<>();
        filter.doFilter(
                request,
                response,
                (req, res) ->
                        forwarded.set(
                                ((HttpServletRequest) req).getHeader(CorrelationIdFilter.HEADER)));

        assertThat(forwarded.get()).isEqualTo("abc-12345678");
        assertThat(response.getHeader(CorrelationIdFilter.HEADER)).isEqualTo("abc-12345678");
    }

    @Test
    void replacesAnIdThatIsUnsafeToLog() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(CorrelationIdFilter.HEADER, "evil\nInjected: log line");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> {});

        assertThat(response.getHeader(CorrelationIdFilter.HEADER)).matches("[0-9a-f-]{36}");
    }
}
