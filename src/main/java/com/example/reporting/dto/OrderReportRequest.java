package com.example.reporting.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Request body to generate an order report")
public class OrderReportRequest {

    @NotNull(message = "orderId is required")
    @JsonAlias({"order_id", "orderId"})
    @Schema(description = "ID of the order from Order Service", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long orderId;
}
