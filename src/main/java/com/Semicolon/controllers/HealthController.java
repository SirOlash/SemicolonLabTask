package com.Semicolon.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
public class HealthController {

    private final JdbcTemplate jdbc;

    public HealthController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/.well-known/health")
    public ResponseEntity<Map<String,Object>> health() {
        Instant now = Instant.now();
        boolean dbOk = true;
        String dbError = null;
        try {
            jdbc.queryForObject("SELECT 1", Integer.class);
        } catch (Exception e) {
            dbOk = false;
            dbError = e.getMessage();
        }

        if (!dbOk) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of(
                            "status", "not_ok",
                            "timestamp", now.toString(),
                            "components", Map.of("database", "down"),
                            "message", "Database ping failed: " + (dbError==null ? "" : dbError)
                    ));
        }

        return ResponseEntity.ok(Map.of(
                "status", "ok",
                "timestamp", now.toString()
        ));
    }
}
