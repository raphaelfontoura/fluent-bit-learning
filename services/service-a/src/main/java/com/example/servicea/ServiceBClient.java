package com.example.servicea;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ServiceBClient {

    private static final Logger LOGGER = LoggerFactory.getLogger(ServiceBClient.class);
    private static final String TRACE_ID = "traceId";
    private static final String SPAN_ID = "spanId";
    private static final String REQUEST_ID = "X-Request-ID";

    private final RestClient restClient;

    public ServiceBClient(RestClient.Builder restClientBuilder,
                          @Value("${service-b.base-url:http://service-b:8081}") String serviceBBaseUrl) {
        this.restClient = restClientBuilder
            .baseUrl(serviceBBaseUrl)
            .requestInitializer(request -> {
                // Forward trace headers from MDC to downstream service
                String traceId = MDC.get(TRACE_ID);
                if (traceId != null) {
                    request.getHeaders().set(TRACE_ID, traceId);
                }
                String spanId = MDC.get(SPAN_ID);
                if (spanId != null) {
                    request.getHeaders().set(SPAN_ID, spanId);
                }
                String requestId = MDC.get(REQUEST_ID);
                if (requestId != null) {
                    request.getHeaders().set(REQUEST_ID, requestId);
                }
            })
            .build();
    }

    public Map<String, Object> fetchMessage() {
        LOGGER.info("Chamando endpoint do service-b");
        return restClient.get()
            .uri("/api/message")
            .retrieve()
            .body(new ParameterizedTypeReference<>() {});
    }
}