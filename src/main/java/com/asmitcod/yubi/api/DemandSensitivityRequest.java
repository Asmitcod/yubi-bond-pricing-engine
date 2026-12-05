package com.asmitcod.yubi.api;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record DemandSensitivityRequest(
        @NotNull @DecimalMin(value = "0.00000001") BigDecimal basePrice,
        @NotNull BigDecimal priceChangePercent,
        @NotNull BigDecimal priceElasticity
) {
}
