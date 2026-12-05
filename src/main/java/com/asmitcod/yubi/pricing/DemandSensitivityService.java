package com.asmitcod.yubi.pricing;

import com.asmitcod.yubi.api.DemandSensitivityRequest;
import com.asmitcod.yubi.api.DemandSensitivityResponse;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

@Service
public class DemandSensitivityService {

    private static final MathContext CALCULATION_CONTEXT = new MathContext(20, RoundingMode.HALF_EVEN);
    private static final int OUTPUT_SCALE = 10;

    public DemandSensitivityResponse project(DemandSensitivityRequest request) {
        if (request == null || request.basePrice() == null || request.priceChangePercent() == null
                || request.priceElasticity() == null) {
            throw new IllegalArgumentException("Base price, price change, and elasticity are required");
        }
        if (request.basePrice().signum() <= 0) {
            throw new IllegalArgumentException("Base price must be positive");
        }

        BigDecimal priceFactor = BigDecimal.ONE.add(
                request.priceChangePercent().movePointLeft(2), CALCULATION_CONTEXT);
        if (priceFactor.signum() <= 0) {
            throw new IllegalArgumentException("Price change must be greater than -100 percent");
        }

        double demandFactor = StrictMath.pow(priceFactor.doubleValue(), request.priceElasticity().doubleValue());
        if (!Double.isFinite(demandFactor) || demandFactor <= 0.0) {
            throw new IllegalArgumentException("Elasticity and price change produce an unrepresentable result");
        }

        BigDecimal shockedPrice = request.basePrice().multiply(priceFactor, CALCULATION_CONTEXT);
        BigDecimal demandChangePercent = BigDecimal.valueOf(demandFactor - 1.0)
                .movePointRight(2);

        return new DemandSensitivityResponse(
                request.basePrice().setScale(OUTPUT_SCALE, RoundingMode.HALF_EVEN),
                shockedPrice.setScale(OUTPUT_SCALE, RoundingMode.HALF_EVEN),
                request.priceChangePercent().setScale(OUTPUT_SCALE, RoundingMode.HALF_EVEN),
                request.priceElasticity().setScale(OUTPUT_SCALE, RoundingMode.HALF_EVEN),
                demandChangePercent.setScale(OUTPUT_SCALE, RoundingMode.HALF_EVEN));
    }
}
