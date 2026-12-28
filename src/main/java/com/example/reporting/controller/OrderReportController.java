package com.example.reporting.controller;

import com.example.reporting.dto.ApiResponse;
import com.example.reporting.dto.OrderReportRequest;
import com.example.reporting.dto.OrderReportResponse;
import com.example.reporting.service.OrderReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/reports")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Order Reports", description = "APIs for analyzing and reporting order finances (Revenue, Cost, Profit)")
@SecurityRequirement(name = "Bearer Authentication")
public class OrderReportController {

    private final OrderReportService orderReportService;

    @PostMapping("/orders")
    @Operation(summary = "Generate order report", description = "Fetches order items from Order Service and cost prices from Product Service, computes totals and persists the report.")
    public ResponseEntity<ApiResponse<OrderReportResponse>> createOrderReport(
            @Valid @RequestBody OrderReportRequest request,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        log.info("REST request to generate report for order ID: {}", request.getOrderId());
        OrderReportResponse response = orderReportService.createOrderReport(request, authHeader);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(response, "Order report generated successfully"));
    }

    @GetMapping("/orders")
    @Operation(summary = "List all order reports", description = "Retrieves all persisted order reports along with their product breakdowns.")
    public ResponseEntity<ApiResponse<List<OrderReportResponse>>> getAllOrderReports() {
        log.info("REST request to get all order reports");
        List<OrderReportResponse> reports = orderReportService.getAllOrderReports();
        return ResponseEntity.ok(ApiResponse.success(reports, "Fetched all order reports successfully"));
    }

    @GetMapping("/orders/{id}")
    @Operation(summary = "Get order report by ID", description = "Retrieves the financial breakdown for a specific order report.")
    public ResponseEntity<ApiResponse<OrderReportResponse>> getOrderReportById(
            @Parameter(description = "ID of the order report", example = "1") @PathVariable("id") Long id) {
        log.info("REST request to get order report ID: {}", id);
        return ResponseEntity.ok(ApiResponse.success(orderReportService.getOrderReportById(id),
                "Order report retrieved successfully"));
    }

    @DeleteMapping("/orders/{id}")
    @Operation(summary = "Delete order report", description = "Deletes an order report and cascade deletes associated product reports.")
    public ResponseEntity<ApiResponse<Void>> deleteOrderReport(
            @Parameter(description = "ID of the order report to delete", example = "1") @PathVariable("id") Long id) {
        log.info("REST request to delete order report ID: {}", id);
        orderReportService.deleteOrderReport(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Order report deleted successfully"));
    }

    @GetMapping("/health")
    @Operation(summary = "Reporting Service Health Check (Public)")
    public ResponseEntity<ApiResponse<Map<String, String>>> health() {
        return ResponseEntity.ok(ApiResponse.success(
                Map.of("status", "UP", "service", "reporting-service", "port", "8084"),
                "Reporting Service is running"
        ));
    }
}
