package com.example.servicea;

import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class HeartbeatScheduler {

    private static final Logger LOGGER = LoggerFactory.getLogger(HeartbeatScheduler.class);
    private static final String TRACE_ID = "traceId";
    private static final String SPAN_ID = "spanId";
    private static final String REQUEST_ID = "X-Request-ID";

    private final ServiceBClient serviceBClient;

    public HeartbeatScheduler(ServiceBClient serviceBClient) {
        this.serviceBClient = serviceBClient;
    }

    @Scheduled(fixedDelayString = "${heartbeat.delay-ms:10000}", initialDelayString = "${heartbeat.initial-delay-ms:5000}")
    public void heartbeat() {
        // Initialize tracing context
        String traceId = UUID.randomUUID().toString();
        String spanId = UUID.randomUUID().toString();
        String requestId = UUID.randomUUID().toString();
        
        MDC.put(TRACE_ID, traceId);
        MDC.put(SPAN_ID, spanId);
        MDC.put(REQUEST_ID, requestId);
        
        try {
            Map<String, Object> response = serviceBClient.fetchMessage();
            LOGGER.info("Heartbeat OK. service-b respondeu: {}", response.get("message"));
        } catch (Exception ex) {
            LOGGER.error("Heartbeat falhou ao chamar service-b", ex);
        } finally {
            // Clean up MDC
            MDC.remove(TRACE_ID);
            MDC.remove(SPAN_ID);
            MDC.remove(REQUEST_ID);
        }
    }
}