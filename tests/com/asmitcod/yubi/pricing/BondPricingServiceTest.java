package com.asmitcod.yubi.pricing;

import com.asmitcod.yubi.api.BondPriceRequest;
import com.asmitcod.yubi.api.BondPriceResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BondPricingServiceTest {

    private final BondPricingService pricingService = new BondPricingService();

    @Test
    void pricesParBondAtFaceValueWhenCouponEqualsYield() {
        BondPriceResponse result = pricingService.price(request(
                "1000", "0.05", "0.05", "2025-01-01", "2025-01-01", "2027-01-01", 1,
                DayCountConvention.ACT_365F));

        assertEquals(0, result.cleanPrice().compareTo(new BigDecimal("1000.0000000000")));
        assertEquals(0, result.dirtyPrice().compareTo(new BigDecimal("1000.0000000000")));
        assertEquals(0, result.accruedInterest().signum());
        assertEquals(10, result.macaulayDurationYears().scale());
    }

    @Test
    void paysContractualAnnualCouponWithoutLeapYearOverpayment() {
        BondPriceResponse result = pricingService.price(request(
                "1000", "0.05", "0", "2024-01-01", "2024-01-01", "2025-01-01", 1,
                DayCountConvention.ACT_365F));

        assertEquals(0, result.dirtyPrice().compareTo(new BigDecimal("1050.0000000000")));
    }

    @Test
    void calculatesAccruedInterestFromPreviousCouponBoundary() {
        BondPriceResponse result = pricingService.price(request(
                "1000", "0.05", "0.05", "2025-01-01", "2025-07-01", "2026-01-01", 1,
                DayCountConvention.ACT_365F));
        BigDecimal expectedAccrued = new BigDecimal("50")
                .multiply(BigDecimal.valueOf(181.0 / 365.0))
                .setScale(10, java.math.RoundingMode.HALF_EVEN);

        assertEquals(expectedAccrued, result.accruedInterest());
        assertTrue(result.dirtyPrice().subtract(result.cleanPrice()).subtract(result.accruedInterest())
                .abs().compareTo(new BigDecimal("0.000000001")) < 0);
    }

    @Test
    void rejectsSettlementOnMaturity() {
        BondPriceRequest request = request(
                "1000", "0.05", "0.05", "2025-01-01", "2026-01-01", "2026-01-01", 1,
                DayCountConvention.ACT_365F);

        assertThrows(IllegalArgumentException.class, () -> pricingService.price(request));
    }

    @Test
    void rejectsYieldThatMakesDiscountBaseNonPositive() {
        BondPriceRequest request = request(
                "1000", "0.05", "-1.0", "2025-01-01", "2025-01-01", "2026-01-01", 1,
                DayCountConvention.ACT_365F);

        assertThrows(IllegalArgumentException.class, () -> pricingService.price(request));
    }

    private static BondPriceRequest request(
            String faceValue,
            String couponRate,
            String annualYield,
            String issueDate,
            String settlementDate,
            String maturityDate,
            int frequency,
            DayCountConvention convention) {
        return new BondPriceRequest(
                new BigDecimal(faceValue),
                new BigDecimal(couponRate),
                new BigDecimal(annualYield),
                LocalDate.parse(issueDate),
                LocalDate.parse(settlementDate),
                LocalDate.parse(maturityDate),
                frequency,
                convention);
    }
}
