package com.example.reporting.controller;

import com.example.reporting.dto.ApiResponse;
import com.example.reporting.dto.ProductReportRequest;
import com.example.reporting.dto.ProductReportResponse;
import com.example.reporting.service.ProductReportService;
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

@RestController
@RequestMapping("/reports/products")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Product Reports", description = "APIs for analyzing and reporting product-level financial metrics")
@SecurityRequirement(name = "Bearer Authentication")
public class ProductReportController {

    private final ProductReportService productReportService;

    @PostMapping
    @Operation(summary = "Create product report", description = "Creates a product report based on data from product and order services.")
    public ResponseEntity<ApiResponse<ProductReportResponse>> createProductReport(
            @Valid @RequestBody ProductReportRequest request,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        log.info("REST request to create product report for productId: {}", request.getProductId());
        ProductReportResponse response = productReportService.createProductReport(request, authHeader);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(response, "Product report created successfully"));
    }

    @GetMapping
    @Operation(summary = "List all product reports", description = "Retrieves all product reports with optional filtering by productId or orderReportId.")
    public ResponseEntity<ApiResponse<List<ProductReportResponse>>> getAllProductReports(
            @Parameter(description = "Optional filter by Product ID") @RequestParam(value = "productId", required = false) Long productId,
            @Parameter(description = "Optional filter by Order Report ID") @RequestParam(value = "orderReportId", required = false) Long orderReportId) {
        log.info("REST request to get product reports [productId={}, orderReportId={}]", productId, orderReportId);
        List<ProductReportResponse> reports = productReportService.getAllProductReports(productId, orderReportId);
        return ResponseEntity.ok(ApiResponse.success(reports, "Fetched product reports successfully"));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get product report by ID", description = "Retrieves details of a specific product report.")
    public ResponseEntity<ApiResponse<ProductReportResponse>> getProductReportById(
            @Parameter(description = "ID of the product report", example = "1") @PathVariable("id") Long id) {
        log.info("REST request to get product report ID: {}", id);
        return ResponseEntity.ok(ApiResponse.success(productReportService.getProductReportById(id),
                "Product report retrieved successfully"));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete product report", description = "Deletes a specific product report.")
    public ResponseEntity<ApiResponse<Void>> deleteProductReport(
            @Parameter(description = "ID of the product report to delete", example = "1") @PathVariable("id") Long id) {
        log.info("REST request to delete product report ID: {}", id);
        productReportService.deleteProductReport(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Product report deleted successfully"));
    }
}
