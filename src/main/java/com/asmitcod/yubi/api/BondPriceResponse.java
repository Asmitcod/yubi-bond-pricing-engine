package com.asmitcod.yubi.api;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BondPriceResponse(
        LocalDate settlementDate,
        BigDecimal cleanPrice,
        BigDecimal dirtyPrice,
        BigDecimal accruedInterest,
        BigDecimal macaulayDurationYears,
        BigDecimal modifiedDurationYears,
        BigDecimal convexityYearsSquared
) {
}
