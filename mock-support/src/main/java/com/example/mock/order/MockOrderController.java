package com.example.mock.order;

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
@RequestMapping("/orders")
@Profile({"order", "default"})
public class MockOrderController {

    private final Map<Long, Map<String, Object>> orderDatabase = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(10);

    public MockOrderController() {
        seedInitialOrders();
    }

    private void seedInitialOrders() {
        Map<String, Object> order1 = new LinkedHashMap<>();
        order1.put("id", 1L);
        order1.put("customerName", "Nguyen Van A");
        order1.put("customerEmail", "anguyen@example.com");
        order1.put("status", "completed");
        order1.put("totalAmount", new BigDecimal("3075.00"));

        List<Map<String, Object>> items1 = List.of(
                Map.of(
                        "id", 101L,
                        "orderId", 1L,
                        "productId", 1L,
                        "productName", "Laptop Dell XPS 15",
                        "quantity", 2,
                        "unitPrice", new BigDecimal("1500.00"),
                        "totalPrice", new BigDecimal("3000.00")
                ),
                Map.of(
                        "id", 102L,
                        "orderId", 1L,
                        "productId", 2L,
                        "productName", "Logitech MX Master 3S Mouse",
                        "quantity", 3,
                        "unitPrice", new BigDecimal("25.00"),
                        "totalPrice", new BigDecimal("75.00")
                )
        );
        order1.put("items", items1);
        orderDatabase.put(1L, order1);

        Map<String, Object> order2 = new LinkedHashMap<>();
        order2.put("id", 2L);
        order2.put("customerName", "Tran Thi B");
        order2.put("customerEmail", "btran@example.com");
        order2.put("status", "completed");
        order2.put("totalAmount", new BigDecimal("320.00"));

        List<Map<String, Object>> items2 = List.of(
                Map.of(
                        "id", 201L,
                        "orderId", 2L,
                        "productId", 3L,
                        "productName", "Keychron K2 Mechanical Keyboard",
                        "quantity", 4,
                        "unitPrice", new BigDecimal("80.00"),
                        "totalPrice", new BigDecimal("320.00")
                )
        );
        order2.put("items", items2);
        orderDatabase.put(2L, order2);
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getAllOrders() {
        return ResponseEntity.ok(wrap(200, "Fetched all orders successfully", new ArrayList<>(orderDatabase.values())));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getOrderById(@PathVariable("id") Long id) {
        Map<String, Object> order = orderDatabase.get(id);
        if (order == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("timestamp", LocalDateTime.now().toString(), "status", 404, "message", "Order not found with ID: " + id));
        }
        return ResponseEntity.ok(wrap(200, "Order details retrieved successfully", order));
    }

    @PostMapping
    @SuppressWarnings("unchecked")
    public ResponseEntity<Map<String, Object>> createOrder(@RequestBody Map<String, Object> payload) {
        Long id = idGenerator.incrementAndGet();
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("id", id);
        order.put("customerName", payload.getOrDefault("customerName", payload.getOrDefault("customer_name", "Customer " + id)));
        order.put("customerEmail", payload.getOrDefault("customerEmail", payload.getOrDefault("customer_email", "customer" + id + "@example.com")));
        order.put("status", payload.getOrDefault("status", "pending"));

        List<Map<String, Object>> items = (List<Map<String, Object>>) payload.getOrDefault("items",
                payload.getOrDefault("order_items", new ArrayList<>()));
        order.put("items", items);

        BigDecimal total = BigDecimal.ZERO;
        for (Map<String, Object> item : items) {
            Object rawPrice = item.getOrDefault("unitPrice", item.getOrDefault("unit_price", "0"));
            BigDecimal price = new BigDecimal(rawPrice.toString());
            int qty = Integer.parseInt(item.getOrDefault("quantity", "1").toString());
            total = total.add(price.multiply(BigDecimal.valueOf(qty)));
        }
        order.put("totalAmount", total);

        orderDatabase.put(id, order);
        return ResponseEntity.status(HttpStatus.CREATED).body(wrap(201, "Order created successfully", order));
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(wrap(200, "Order Service is running", Map.of("status", "UP", "service", "order-service", "port", "8083")));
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
