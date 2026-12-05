package com.asmitcod.yubi.pricing;

import com.asmitcod.yubi.api.BondPriceRequest;
import com.asmitcod.yubi.api.BondPriceResponse;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class BondPricingService {

    private static final MathContext CALCULATION_CONTEXT = new MathContext(20, RoundingMode.HALF_EVEN);
    private static final int OUTPUT_SCALE = 10;

    public BondPriceResponse price(BondPriceRequest request) {
        validate(request);

        int frequency = request.couponFrequency();
        int monthsPerPeriod = 12 / frequency;
        BigDecimal discountBase = BigDecimal.ONE.add(
                request.annualYield().divide(BigDecimal.valueOf(frequency), CALCULATION_CONTEXT));
        List<LocalDate> paymentDates = paymentDates(request.issueDate(), request.maturityDate(), monthsPerPeriod);

        BigDecimal dirtyPrice = BigDecimal.ZERO;
        BigDecimal durationNumerator = BigDecimal.ZERO;
        BigDecimal convexityNumerator = BigDecimal.ZERO;
        LocalDate previousCouponDate = request.issueDate();

        for (int index = 0; index < paymentDates.size(); index++) {
            LocalDate paymentDate = paymentDates.get(index);
            BigDecimal coupon = request.faceValue()
                    .multiply(request.annualCouponRate(), CALCULATION_CONTEXT)
                    .divide(BigDecimal.valueOf(frequency), CALCULATION_CONTEXT);
            if (index == 0 && !request.issueDate().plusMonths(monthsPerPeriod).equals(paymentDate)) {
                coupon = request.faceValue()
                        .multiply(request.annualCouponRate(), CALCULATION_CONTEXT)
                        .multiply(BigDecimal.valueOf(DayCount.yearFraction(
                                request.issueDate(), paymentDate, request.dayCountConvention())),
                                CALCULATION_CONTEXT);
            }

            if (paymentDate.isAfter(request.settlementDate())) {
                double timeToPayment = DayCount.yearFraction(
                        request.settlementDate(), paymentDate, request.dayCountConvention());
                double periods = timeToPayment * frequency;
                BigDecimal cashFlow = coupon;
                if (paymentDate.equals(request.maturityDate())) {
                    cashFlow = cashFlow.add(request.faceValue(), CALCULATION_CONTEXT);
                }

                double discountFactor = StrictMath.pow(discountBase.doubleValue(), -periods);
                if (!Double.isFinite(discountFactor) || discountFactor <= 0.0) {
                    throw new IllegalArgumentException(
                            "Yield and maturity produce an unrepresentable discount factor");
                }
                BigDecimal presentValue = cashFlow.multiply(BigDecimal.valueOf(discountFactor), CALCULATION_CONTEXT);
                dirtyPrice = dirtyPrice.add(presentValue, CALCULATION_CONTEXT);

                BigDecimal time = BigDecimal.valueOf(timeToPayment);
                durationNumerator = durationNumerator.add(
                        presentValue.multiply(time, CALCULATION_CONTEXT), CALCULATION_CONTEXT);
                BigDecimal convexityTerm = time.multiply(
                        time.add(BigDecimal.ONE.divide(BigDecimal.valueOf(frequency), CALCULATION_CONTEXT)),
                        CALCULATION_CONTEXT);
                BigDecimal baseSquared = discountBase.multiply(discountBase, CALCULATION_CONTEXT);
                convexityNumerator = convexityNumerator.add(
                        presentValue.multiply(convexityTerm, CALCULATION_CONTEXT)
                                .divide(baseSquared, CALCULATION_CONTEXT),
                        CALCULATION_CONTEXT);
            }

            if (!paymentDate.isAfter(request.settlementDate())) {
                previousCouponDate = paymentDate;
            }
        }

        BigDecimal accruedInterest = request.faceValue()
                .multiply(request.annualCouponRate(), CALCULATION_CONTEXT)
                .multiply(BigDecimal.valueOf(DayCount.yearFraction(
                        previousCouponDate, request.settlementDate(), request.dayCountConvention())),
                        CALCULATION_CONTEXT);
        BigDecimal cleanPrice = dirtyPrice.subtract(accruedInterest, CALCULATION_CONTEXT);
        BigDecimal macaulayDuration = durationNumerator.divide(dirtyPrice, CALCULATION_CONTEXT);
        BigDecimal modifiedDuration = macaulayDuration.divide(discountBase, CALCULATION_CONTEXT);
        BigDecimal convexity = convexityNumerator.divide(dirtyPrice, CALCULATION_CONTEXT);

        return new BondPriceResponse(
                request.settlementDate(),
                cleanPrice.setScale(OUTPUT_SCALE, RoundingMode.HALF_EVEN),
                dirtyPrice.setScale(OUTPUT_SCALE, RoundingMode.HALF_EVEN),
                accruedInterest.setScale(OUTPUT_SCALE, RoundingMode.HALF_EVEN),
                macaulayDuration.setScale(OUTPUT_SCALE, RoundingMode.HALF_EVEN),
                modifiedDuration.setScale(OUTPUT_SCALE, RoundingMode.HALF_EVEN),
                convexity.setScale(OUTPUT_SCALE, RoundingMode.HALF_EVEN));
    }

    private static List<LocalDate> paymentDates(LocalDate issueDate, LocalDate maturityDate, int monthsPerPeriod) {
        List<LocalDate> dates = new ArrayList<>();
        for (int period = 0; ; period++) {
            LocalDate paymentDate = maturityDate.minusMonths((long) period * monthsPerPeriod);
            if (!paymentDate.isAfter(issueDate)) {
                break;
            }
            dates.add(paymentDate);
        }
        Collections.reverse(dates);
        return dates;
    }

    private static void validate(BondPriceRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Pricing request is required");
        }
        if (request.faceValue() == null || request.annualCouponRate() == null || request.annualYield() == null
                || request.issueDate() == null || request.settlementDate() == null || request.maturityDate() == null
                || request.couponFrequency() == null || request.dayCountConvention() == null) {
            throw new IllegalArgumentException("All pricing fields are required");
        }
        if (request.faceValue().signum() <= 0) {
            throw new IllegalArgumentException("Face value must be positive");
        }
        if (request.annualCouponRate().signum() < 0) {
            throw new IllegalArgumentException("Annual coupon rate must be non-negative");
        }
        if (!List.of(1, 2, 4, 12).contains(request.couponFrequency())) {
            throw new IllegalArgumentException("Coupon frequency must be 1, 2, 4, or 12");
        }
        if (!request.issueDate().isBefore(request.maturityDate())) {
            throw new IllegalArgumentException("Issue date must be before maturity date");
        }
        if (request.settlementDate().isBefore(request.issueDate())
                || !request.settlementDate().isBefore(request.maturityDate())) {
            throw new IllegalArgumentException("Settlement date must be on or after issue and before maturity");
        }
        BigDecimal frequency = BigDecimal.valueOf(request.couponFrequency());
        if (BigDecimal.ONE.add(request.annualYield().divide(frequency, CALCULATION_CONTEXT)).signum() <= 0) {
            throw new IllegalArgumentException("Annual yield must keep the per-period discount base positive");
        }
    }
}
