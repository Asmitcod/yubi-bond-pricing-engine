package com.asmitcod.yubi.pricing;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DayCountTest {

    @Test
    void actual365FixedUsesCalendarDayCountOver365() {
        double fraction = DayCount.yearFraction(
                LocalDate.parse("2024-01-01"), LocalDate.parse("2025-01-01"), DayCountConvention.ACT_365F);

        assertEquals(366.0 / 365.0, fraction, 1e-12);
    }

    @Test
    void actualActualIsdaSplitsLeapAndNonLeapYears() {
        double fraction = DayCount.yearFraction(
                LocalDate.parse("2023-07-01"), LocalDate.parse("2024-07-01"), DayCountConvention.ACT_ACT_ISDA);

        assertEquals(184.0 / 365.0 + 182.0 / 366.0, fraction, 1e-12);
    }

    @Test
    void thirty360UsAdjustsMonthEnds() {
        double fraction = DayCount.yearFraction(
                LocalDate.parse("2024-01-31"), LocalDate.parse("2024-02-29"), DayCountConvention.THIRTY_360_US);

        assertEquals(29.0 / 360.0, fraction, 1e-12);
    }

    @Test
    void rejectsNegativeDateRanges() {
        assertThrows(IllegalArgumentException.class, () -> DayCount.yearFraction(
                LocalDate.parse("2025-01-02"), LocalDate.parse("2025-01-01"), DayCountConvention.ACT_365F));
    }
}
