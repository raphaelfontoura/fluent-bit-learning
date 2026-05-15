package com.example.serviceb;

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
public class MessageController {

    private static final Logger LOGGER = LoggerFactory.getLogger(MessageController.class);

    @GetMapping("/message")
    public ResponseEntity<Map<String, Object>> message() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("service", "service-b");
        payload.put("message", "Ola do service-b");
        payload.put("timestamp", Instant.now().toString());

        LOGGER.info("Requisicao recebida em /api/message");
        return ResponseEntity.ok(payload);
    }
}