package com.example.reporting.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Request body to generate or manually record a product report")
public class ProductReportRequest {

    @NotNull(message = "productId is required")
    @JsonAlias({"product_id", "productId"})
    @Schema(description = "ID of the product from Product Service", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long productId;

    @JsonAlias({"order_report_id", "orderReportId"})
    @Schema(description = "Optional Order Report ID to associate with", example = "1")
    private Long orderReportId;

    @JsonAlias({"total_sold", "totalSold", "quantity"})
    @Schema(description = "Total quantity sold (defaults to 1 if omitted)", example = "2")
    private Integer totalSold;

    @JsonAlias({"unit_price", "unitPrice", "price"})
    @Schema(description = "Selling unit price (if omitted, fetched from Product Service)", example = "1500.00")
    private BigDecimal unitPrice;

    @JsonAlias({"cost_price", "costPrice"})
    @Schema(description = "Cost / import price per unit (if omitted, fetched from Product Service)", example = "1100.00")
    private BigDecimal costPrice;

    @Schema(description = "Optional explicit total revenue (used if unitPrice is omitted, TH6 compatible)", example = "3000.00")
    private BigDecimal revenue;

    @Schema(description = "Optional explicit total cost (used if costPrice is omitted, TH6 compatible)", example = "2200.00")
    private BigDecimal cost;
}
