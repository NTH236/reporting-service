package com.example.reporting.config;

import com.example.reporting.client.AuthServiceClient;
import com.example.reporting.dto.ApiResponse;
import com.example.reporting.dto.AuthValidationResponse;
import com.example.reporting.exception.ServiceUnavailableException;
import com.example.reporting.exception.UnauthorizedException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
@Slf4j
public class AuthFilter extends OncePerRequestFilter {

    public static final String AUTH_USER_ATTR = "AUTHENTICATED_USER";
    public static final String RAW_TOKEN_ATTR = "RAW_BEARER_TOKEN";

    private final AuthServiceClient authServiceClient;
    private final ObjectMapper objectMapper;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String path = request.getRequestURI();
        return path.startsWith("/swagger-ui")
                || path.startsWith("/v3/api-docs")
                || path.equals("/swagger-ui.html")
                || path.startsWith("/h2-console")
                || path.startsWith("/actuator")
                || path.equals("/reports/health")
                || path.equals("/health")
                || path.equals("/error")
                || path.equals("/favicon.ico");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            log.warn("Unauthorized access to {}: Missing or invalid Authorization header", request.getRequestURI());
            writeErrorResponse(response, HttpStatus.UNAUTHORIZED, "Authorization header with Bearer token is required");
            return;
        }

        String token = authHeader.substring(7).trim();
        if (token.isEmpty()) {
            writeErrorResponse(response, HttpStatus.UNAUTHORIZED, "Bearer token is empty");
            return;
        }

        try {
            AuthValidationResponse validation = authServiceClient.validateToken(token);
            if (validation == null || !validation.isValid()) {
                writeErrorResponse(response, HttpStatus.UNAUTHORIZED, "Invalid or expired token");
                return;
            }

            request.setAttribute(AUTH_USER_ATTR, validation);
            request.setAttribute(RAW_TOKEN_ATTR, authHeader);

            filterChain.doFilter(request, response);
        } catch (UnauthorizedException e) {
            log.warn("Auth Service rejected token: {}", e.getMessage());
            writeErrorResponse(response, HttpStatus.UNAUTHORIZED, e.getMessage());
        } catch (ServiceUnavailableException e) {
            log.error("Auth Service unavailable on {}: {}", request.getRequestURI(), e.getMessage());
            writeErrorResponse(response, HttpStatus.SERVICE_UNAVAILABLE, e.getMessage());
        } catch (Exception e) {
            log.error("Authentication error on {}: {}", request.getRequestURI(), e.getMessage());
            writeErrorResponse(response, HttpStatus.UNAUTHORIZED, "Authentication verification failed: " + e.getMessage());
        }
    }

    private void writeErrorResponse(HttpServletResponse response, HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(ApiResponse.error(status.value(), message)));
    }
}
