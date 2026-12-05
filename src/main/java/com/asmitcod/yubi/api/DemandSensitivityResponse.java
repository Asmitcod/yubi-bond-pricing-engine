package com.asmitcod.yubi.api;

import java.math.BigDecimal;

public record DemandSensitivityResponse(
        BigDecimal basePrice,
        BigDecimal shockedPrice,
        BigDecimal priceChangePercent,
        BigDecimal priceElasticity,
        BigDecimal estimatedDemandChangePercent
) {
}
