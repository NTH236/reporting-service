package com.example.reporting.client;

import com.example.reporting.dto.ExternalProductDto;
import com.example.reporting.exception.ProductNotFoundException;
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
public class ProductServiceClient {

    private final RestClient productRestClient;
    private final ObjectMapper objectMapper;

    public ExternalProductDto getProductById(Long productId, String bearerToken) {
        log.debug("Fetching product ID: {} from Product Service", productId);
        try {
            var request = productRestClient.get()
                    .uri("/products/{productId}", productId);

            if (bearerToken != null && !bearerToken.isBlank()) {
                String headerVal = bearerToken.startsWith("Bearer ") ? bearerToken : "Bearer " + bearerToken;
                request.header(HttpHeaders.AUTHORIZATION, headerVal);
            }

            String rawJson = request.retrieve()
                    .onStatus(status -> status.value() == 404, (req, res) -> {
                        log.warn("Product ID: {} not found in Product Service", productId);
                        throw new ProductNotFoundException(productId);
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (req, res) -> {
                        log.error("Product Service returned 5xx server error: {}", res.getStatusCode());
                        throw new ServiceUnavailableException("Product Service", "Internal server error: " + res.getStatusCode());
                    })
                    .body(String.class);

            if (rawJson == null || rawJson.isBlank()) {
                throw new ProductNotFoundException(productId);
            }

            JsonNode root = objectMapper.readTree(rawJson);
            JsonNode payload = root.has("data") && !root.get("data").isNull() ? root.get("data") : root;
            return objectMapper.treeToValue(payload, ExternalProductDto.class);
        } catch (ProductNotFoundException e) {
            throw e;
        } catch (HttpClientErrorException.NotFound e) {
            throw new ProductNotFoundException(productId);
        } catch (ResourceAccessException e) {
            log.error("Failed to connect to Product Service: {}", e.getMessage());
            throw new ServiceUnavailableException("Product Service", "Service is offline or request timed out");
        } catch (ServiceUnavailableException e) {
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error calling Product Service: {}", e.getMessage());
            throw new ServiceUnavailableException("Product Service", e.getMessage());
        }
    }

    public List<ExternalProductDto> getAllProducts(String bearerToken) {
        log.debug("Fetching all products from Product Service");
        try {
            var request = productRestClient.get()
                    .uri("/products");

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
            List<ExternalProductDto> products = objectMapper.convertValue(payload, new TypeReference<>() {});
            return products != null ? products : Collections.emptyList();
        } catch (ResourceAccessException e) {
            log.error("Failed to connect to Product Service: {}", e.getMessage());
            throw new ServiceUnavailableException("Product Service", "Service is offline or request timed out");
        } catch (Exception e) {
            log.error("Error fetching all products from Product Service: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
}
