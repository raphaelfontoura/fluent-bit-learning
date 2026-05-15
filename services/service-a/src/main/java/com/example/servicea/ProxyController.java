package com.example.servicea;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ProxyController {

    private static final Logger LOGGER = LoggerFactory.getLogger(ProxyController.class);

    private final ServiceBClient serviceBClient;

    public ProxyController(ServiceBClient serviceBClient) {
        this.serviceBClient = serviceBClient;
    }

    @GetMapping("/proxy")
    public ResponseEntity<Map<String, Object>> proxy() {
        LOGGER.info("Recebida chamada em /api/proxy");
        Map<String, Object> responseFromB = serviceBClient.fetchMessage();

        Map<String, Object> payload = new HashMap<>();
        payload.put("service", "service-a");
        payload.put("timestamp", Instant.now().toString());
        payload.put("serviceBResponse", responseFromB);

        LOGGER.info("Resposta do service-b recebida com sucesso");
        return ResponseEntity.ok(payload);
    }
}