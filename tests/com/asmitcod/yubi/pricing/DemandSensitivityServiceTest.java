package com.asmitcod.yubi.pricing;

import com.asmitcod.yubi.api.DemandSensitivityRequest;
import com.asmitcod.yubi.api.DemandSensitivityResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DemandSensitivityServiceTest {

    private final DemandSensitivityService sensitivityService = new DemandSensitivityService();

    @Test
    void appliesConstantElasticityDemandCurve() {
        DemandSensitivityResponse result = sensitivityService.project(
                new DemandSensitivityRequest(
                        new BigDecimal("1000"),
                        new BigDecimal("1"),
                        new BigDecimal("-1.2")));

        assertEquals(0, result.shockedPrice().compareTo(new BigDecimal("1010.0000000000")));
        assertEquals(0, result.estimatedDemandChangePercent()
                .compareTo(new BigDecimal("-1.1869393368")));
    }

    @Test
    void rejectsTotalPriceLoss() {
        assertThrows(IllegalArgumentException.class, () -> sensitivityService.project(
                new DemandSensitivityRequest(
                        new BigDecimal("1000"),
                        new BigDecimal("-100"),
                        new BigDecimal("-1.2"))));
    }

    @Test
    void rejectsNonPositiveBasePrice() {
        assertThrows(IllegalArgumentException.class, () -> sensitivityService.project(
                new DemandSensitivityRequest(
                        BigDecimal.ZERO,
                        BigDecimal.ONE,
                        new BigDecimal("-1.2"))));
    }
}
