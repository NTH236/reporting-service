package com.example.mock.product;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@RestController
@RequestMapping("/products")
@Profile({"product", "default"})
public class MockProductController {

    private final Map<Long, Map<String, Object>> productDatabase = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(10);

    public MockProductController() {
        seedInitialProducts();
    }

    private void seedInitialProducts() {
        productDatabase.put(1L, new LinkedHashMap<>(Map.of(
                "id", 1L,
                "name", "Laptop Dell XPS 15",
                "price", new BigDecimal("1500.00"),
                "costPrice", new BigDecimal("1100.00"),
                "quantity", 50,
                "stockQuantity", 50,
                "description", "High-performance ultrabook with 4K OLED display"
        )));

        productDatabase.put(2L, new LinkedHashMap<>(Map.of(
                "id", 2L,
                "name", "Logitech MX Master 3S Mouse",
                "price", new BigDecimal("25.00"),
                "costPrice", new BigDecimal("15.00"),
                "quantity", 200,
                "stockQuantity", 200,
                "description", "Ergonomic wireless mouse"
        )));

        productDatabase.put(3L, new LinkedHashMap<>(Map.of(
                "id", 3L,
                "name", "Keychron K2 Mechanical Keyboard",
                "price", new BigDecimal("80.00"),
                "costPrice", new BigDecimal("45.00"),
                "quantity", 120,
                "stockQuantity", 120,
                "description", "Wireless mechanical keyboard with Gateron switches"
        )));

        productDatabase.put(4L, new LinkedHashMap<>(Map.of(
                "id", 4L,
                "name", "LG UltraFine 27-inch 4K Monitor",
                "price", new BigDecimal("450.00"),
                "costPrice", new BigDecimal("320.00"),
                "quantity", 30,
                "stockQuantity", 30,
                "description", "Color-accurate IPS display with USB-C"
        )));
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getAllProducts() {
        return ResponseEntity.ok(wrap(200, "Fetched all products successfully", new ArrayList<>(productDatabase.values())));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getProductById(@PathVariable("id") Long id) {
        Map<String, Object> product = productDatabase.get(id);
        if (product == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("timestamp", LocalDateTime.now().toString(), "status", 404, "message", "Product not found with ID: " + id));
        }
        return ResponseEntity.ok(wrap(200, "Product details retrieved successfully", product));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createProduct(@RequestBody Map<String, Object> payload) {
        Long id = idGenerator.incrementAndGet();
        Object rawPrice = payload.getOrDefault("price", payload.getOrDefault("unit_price", "100.00"));
        Object rawCost = payload.getOrDefault("costPrice", payload.getOrDefault("cost_price", "60.00"));
        Object rawQty = payload.getOrDefault("quantity", payload.getOrDefault("stockQuantity", payload.getOrDefault("stock_quantity", "10")));
        int qty = Integer.parseInt(rawQty.toString());

        Map<String, Object> product = new LinkedHashMap<>();
        product.put("id", id);
        product.put("name", payload.getOrDefault("name", "Product " + id));
        product.put("price", new BigDecimal(rawPrice.toString()));
        product.put("costPrice", new BigDecimal(rawCost.toString()));
        product.put("quantity", qty);
        product.put("stockQuantity", qty);
        product.put("description", payload.getOrDefault("description", ""));

        productDatabase.put(id, product);
        return ResponseEntity.status(HttpStatus.CREATED).body(wrap(201, "Product created successfully", product));
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(wrap(200, "Product service is running", Map.of("status", "UP", "service", "product-service", "port", "8082")));
    }

    private Map<String, Object> wrap(int status, String message, Object data) {
        return Map.of(
                "timestamp", LocalDateTime.now().toString(),
                "status", status,
                "message", message,
                "data", data
        );
    }
}
