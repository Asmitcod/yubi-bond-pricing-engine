package com.asmitcod.yubi.api;

import com.asmitcod.yubi.pricing.DayCountConvention;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BondPriceRequest(
        @NotNull @DecimalMin(value = "0.00000001") BigDecimal faceValue,
        @NotNull @DecimalMin("0.0") BigDecimal annualCouponRate,
        @NotNull BigDecimal annualYield,
        @NotNull LocalDate issueDate,
        @NotNull LocalDate settlementDate,
        @NotNull LocalDate maturityDate,
        @NotNull @Min(1) @Max(12) Integer couponFrequency,
        @NotNull DayCountConvention dayCountConvention
) {
}
