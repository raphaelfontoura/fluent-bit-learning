package com.example.servicea;

import org.slf4j.MDC;
import org.springframework.http.client.ClientHttpRequestInterceptor;

@org.springframework.stereotype.Component
public class TracingClientInterceptor implements ClientHttpRequestInterceptor {

    private static final String REQUEST_ID = "X-Request-ID";
    private static final String TRACE_ID = "traceId";
    private static final String SPAN_ID = "spanId";

    @Override
    public org.springframework.http.client.ClientHttpResponse intercept(
            org.springframework.http.HttpRequest request,
            byte[] body,
            org.springframework.http.client.ClientHttpRequestExecution execution) throws java.io.IOException {

        String requestId = MDC.get(REQUEST_ID);
        if (requestId != null) {
            request.getHeaders().set(REQUEST_ID, requestId);
        }

        String traceId = MDC.get(TRACE_ID);
        if (traceId != null) {
            request.getHeaders().set(TRACE_ID, traceId);
        }

        String spanId = MDC.get(SPAN_ID);
        if (spanId != null) {
            request.getHeaders().set(SPAN_ID, spanId);
        }

        return execution.execute(request, body);
    }
}
