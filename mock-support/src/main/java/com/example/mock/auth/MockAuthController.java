package com.example.mock.auth;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/api/auth", "/auth"})
@Profile({"auth", "default"})
public class MockAuthController {

    public static final String DEFAULT_MOCK_TOKEN = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.mock-valid-token-admin.practice5";

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody(required = false) Map<String, Object> credentials) {
        String username = "admin";
        if (credentials != null) {
            if (credentials.containsKey("username")) {
                username = credentials.get("username").toString();
            } else if (credentials.containsKey("userName")) {
                username = credentials.get("userName").toString();
            }
        }

        Map<String, Object> data = Map.of(
                "token", DEFAULT_MOCK_TOKEN,
                "type", "Bearer",
                "username", username,
                "roles", List.of("ROLE_ADMIN", "ROLE_USER"),
                "expiresInMs", 86400000L
        );

        return ResponseEntity.ok(Map.of(
                "timestamp", LocalDateTime.now().toString(),
                "status", 200,
                "message", "Login successful",
                "data", data
        ));
    }

    @GetMapping("/validate")
    public ResponseEntity<Map<String, Object>> validateGet(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        return processValidation(authHeader, null);
    }

    @PostMapping("/validate")
    public ResponseEntity<Map<String, Object>> validatePost(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
            @RequestBody(required = false) Map<String, Object> body) {
        String bodyToken = (body != null && body.containsKey("token")) ? body.get("token").toString() : null;
        return processValidation(authHeader, bodyToken);
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "timestamp", LocalDateTime.now().toString(),
                "status", 200,
                "message", "Auth service is running",
                "data", Map.of("status", "UP", "service", "auth-service", "port", "8081")
        ));
    }

    private ResponseEntity<Map<String, Object>> processValidation(String authHeader, String bodyToken) {
        String token = null;
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            token = authHeader.substring(7).trim();
        } else if (bodyToken != null && !bodyToken.isBlank()) {
            token = bodyToken.trim();
        }

        if (token == null || token.isBlank() || token.equalsIgnoreCase("invalid") || token.contains("invalid")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                    "timestamp", LocalDateTime.now().toString(),
                    "status", 401,
                    "message", "Invalid, expired, or missing Bearer token",
                    "data", Map.of("valid", false, "message", "Invalid or expired token")
            ));
        }

        return ResponseEntity.ok(Map.of(
                "timestamp", LocalDateTime.now().toString(),
                "status", 200,
                "message", "Token validated successfully",
                "data", Map.of(
                        "valid", true,
                        "username", "admin",
                        "roles", List.of("ROLE_ADMIN", "ROLE_USER"),
                        "userId", 1,
                        "message", "Token is valid"
                )
        ));
    }
}
