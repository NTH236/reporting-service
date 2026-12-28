package com.example.reporting.controller;

import com.example.reporting.client.AuthServiceClient;
import com.example.reporting.client.OrderServiceClient;
import com.example.reporting.client.ProductServiceClient;
import com.example.reporting.dto.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ReportingControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuthServiceClient authServiceClient;

    @MockBean
    private OrderServiceClient orderServiceClient;

    @MockBean
    private ProductServiceClient productServiceClient;

    private static final String BEARER = "Bearer test-jwt-token";

    @BeforeEach
    void setUp() {
        when(authServiceClient.validateToken(eq("test-jwt-token")))
                .thenReturn(AuthValidationResponse.builder()
                        .valid(true)
                        .username("admin")
                        .roles(List.of("ROLE_ADMIN"))
                        .message("Token is valid")
                        .build());
    }

    @Test
    @DisplayName("Public health check endpoint returns 200 OK in unified ApiResponse format")
    void testHealthEndpoint() throws Exception {
        mockMvc.perform(get("/reports/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data.status").value("UP"))
                .andExpect(jsonPath("$.data.port").value("8084"));
    }

    @Test
    @DisplayName("Requests without Bearer token return 401 in unified ApiResponse format")
    void testUnauthorizedWithoutToken() throws Exception {
        mockMvc.perform(get("/reports/orders"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @DisplayName("POST /reports/orders returns unified ApiResponse<OrderReportResponse> and supports snake_case")
    void testCreateAndGetOrderReport() throws Exception {
        ExternalOrderDto orderDto = ExternalOrderDto.builder()
                .id(10L)
                .items(List.of(ExternalOrderItemDto.builder()
                        .productId(1L)
                        .quantity(2)
                        .unitPrice(new BigDecimal("1500.00"))
                        .build()))
                .build();

        ExternalProductDto productDto = ExternalProductDto.builder()
                .id(1L)
                .name("Laptop Dell XPS 15")
                .unitPrice(new BigDecimal("1500.00"))
                .costPrice(new BigDecimal("1100.00"))
                .stockQuantity(8)
                .build();

        when(orderServiceClient.getOrderById(eq(10L), anyString())).thenReturn(orderDto);
        when(productServiceClient.getProductById(eq(1L), anyString())).thenReturn(productDto);

        mockMvc.perform(post("/reports/orders")
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"order_id\": 10}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value(201))
                .andExpect(jsonPath("$.data.orderId").value(10))
                .andExpect(jsonPath("$.data.totalRevenue").value(3000.00))
                .andExpect(jsonPath("$.data.totalCost").value(2200.00))
                .andExpect(jsonPath("$.data.totalProfit").value(800.00))
                .andExpect(jsonPath("$.data.productReports[0].productName").value("Laptop Dell XPS 15"))
                .andExpect(jsonPath("$.data.productReports[0].stockQuantity").value(8));
    }

    @Test
    @DisplayName("POST /reports/products supports TH6 snake_case params (product_id, total_sold, revenue, cost)")
    void testCreateProductReportTH6Format() throws Exception {
        when(productServiceClient.getProductById(eq(2L), anyString()))
                .thenReturn(ExternalProductDto.builder()
                        .id(2L)
                        .unitPrice(new BigDecimal("1200.00"))
                        .costPrice(new BigDecimal("900.00"))
                        .build());

        mockMvc.perform(post("/reports/products")
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"product_id\": 2, \"total_sold\": 3, \"revenue\": 3600.00, \"cost\": 2700.00}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value(201))
                .andExpect(jsonPath("$.data.productId").value(2))
                .andExpect(jsonPath("$.data.totalSold").value(3))
                .andExpect(jsonPath("$.data.revenue").value(3600.00))
                .andExpect(jsonPath("$.data.cost").value(2700.00))
                .andExpect(jsonPath("$.data.profit").value(900.00));
    }
}
