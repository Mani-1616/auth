package com.dsh.auth.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/test-logging")
public class LoggingTestController {

    @GetMapping("/simple")
    public ResponseEntity<String> simpleGet() {
        return ResponseEntity.ok("Simple GET response");
    }

    @PostMapping("/with-body")
    public ResponseEntity<Map<String, Object>> postWithBody(@RequestBody Map<String, Object> requestBody) {
        Map<String, Object> response = new HashMap<>();
        response.put("message", "POST request received");
        response.put("receivedData", requestBody);
        response.put("timestamp", System.currentTimeMillis());
        return ResponseEntity.ok(response);
    }

    @PutMapping("/update/{id}")
    public ResponseEntity<Map<String, Object>> updateWithParams(
            @PathVariable String id,
            @RequestParam String name,
            @RequestBody Map<String, Object> requestBody) {
        Map<String, Object> response = new HashMap<>();
        response.put("message", "PUT request received");
        response.put("id", id);
        response.put("name", name);
        response.put("receivedData", requestBody);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<Void> deleteResource(@PathVariable String id) {
        // Simulate some processing
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/error")
    public ResponseEntity<String> simulateError() {
        throw new RuntimeException("This is a simulated error for testing logging");
    }

    @GetMapping("/large-response")
    public ResponseEntity<Map<String, Object>> largeResponse() {
        Map<String, Object> response = new HashMap<>();
        response.put("message", "Large response test");
        
        // Create a large response to test truncation
        StringBuilder largeData = new StringBuilder();
        for (int i = 0; i < 2000; i++) {
            largeData.append("This is a very long response data entry number ").append(i).append(". ");
        }
        response.put("largeData", largeData.toString());
        
        return ResponseEntity.ok(response);
    }
}
