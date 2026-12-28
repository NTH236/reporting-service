package com.example.reporting.client;

import com.example.reporting.dto.ExternalOrderDto;
import com.example.reporting.exception.OrderNotFoundException;
import com.example.reporting.exception.ServiceUnavailableException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.Collections;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderServiceClient {

    private final RestClient orderRestClient;
    private final ObjectMapper objectMapper;

    public ExternalOrderDto getOrderById(Long orderId, String bearerToken) {
        log.debug("Fetching order ID: {} from Order Service", orderId);
        try {
            var request = orderRestClient.get()
                    .uri("/orders/{orderId}", orderId);

            if (bearerToken != null && !bearerToken.isBlank()) {
                String headerVal = bearerToken.startsWith("Bearer ") ? bearerToken : "Bearer " + bearerToken;
                request.header(HttpHeaders.AUTHORIZATION, headerVal);
            }

            String rawJson = request.retrieve()
                    .onStatus(status -> status.value() == 404, (req, res) -> {
                        log.warn("Order ID: {} not found in Order Service", orderId);
                        throw new OrderNotFoundException(orderId);
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (req, res) -> {
                        log.error("Order Service returned 5xx server error: {}", res.getStatusCode());
                        throw new ServiceUnavailableException("Order Service", "Internal server error: " + res.getStatusCode());
                    })
                    .body(String.class);

            if (rawJson == null || rawJson.isBlank()) {
                throw new OrderNotFoundException(orderId);
            }

            JsonNode root = objectMapper.readTree(rawJson);
            JsonNode payload = root.has("data") && !root.get("data").isNull() ? root.get("data") : root;
            return objectMapper.treeToValue(payload, ExternalOrderDto.class);
        } catch (OrderNotFoundException e) {
            throw e;
        } catch (HttpClientErrorException.NotFound e) {
            throw new OrderNotFoundException(orderId);
        } catch (ResourceAccessException e) {
            log.error("Failed to connect to Order Service: {}", e.getMessage());
            throw new ServiceUnavailableException("Order Service", "Service is offline or request timed out");
        } catch (ServiceUnavailableException e) {
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error calling Order Service: {}", e.getMessage());
            throw new ServiceUnavailableException("Order Service", e.getMessage());
        }
    }

    public List<ExternalOrderDto> getAllOrders(String bearerToken) {
        log.debug("Fetching all orders from Order Service");
        try {
            var request = orderRestClient.get()
                    .uri("/orders");

            if (bearerToken != null && !bearerToken.isBlank()) {
                String headerVal = bearerToken.startsWith("Bearer ") ? bearerToken : "Bearer " + bearerToken;
                request.header(HttpHeaders.AUTHORIZATION, headerVal);
            }

            String rawJson = request.retrieve().body(String.class);
            if (rawJson == null || rawJson.isBlank()) {
                return Collections.emptyList();
            }

            JsonNode root = objectMapper.readTree(rawJson);
            JsonNode payload = root.has("data") && !root.get("data").isNull() ? root.get("data") : root;
            List<ExternalOrderDto> orders = objectMapper.convertValue(payload, new TypeReference<>() {});
            return orders != null ? orders : Collections.emptyList();
        } catch (ResourceAccessException e) {
            log.error("Failed to connect to Order Service: {}", e.getMessage());
            throw new ServiceUnavailableException("Order Service", "Service is offline or request timed out");
        } catch (Exception e) {
            log.error("Error fetching all orders from Order Service: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
}
