package com.asmitcod.yubi.pricing;

import java.time.LocalDate;
import java.time.Year;
import java.time.temporal.ChronoUnit;

public final class DayCount {

    private DayCount() {
    }

    public static double yearFraction(LocalDate start, LocalDate end, DayCountConvention convention) {
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("Date range must be non-negative");
        }

        return switch (convention) {
            case ACT_365F -> ChronoUnit.DAYS.between(start, end) / 365.0;
            case ACT_ACT_ISDA -> actualActualIsda(start, end);
            case THIRTY_360_US -> thirty360Us(start, end) / 360.0;
        };
    }

    private static double actualActualIsda(LocalDate start, LocalDate end) {
        double fraction = 0.0;
        LocalDate cursor = start;

        while (cursor.isBefore(end)) {
            LocalDate nextYear = LocalDate.of(cursor.getYear() + 1, 1, 1);
            LocalDate segmentEnd = nextYear.isBefore(end) ? nextYear : end;
            long days = ChronoUnit.DAYS.between(cursor, segmentEnd);
            fraction += days / (Year.isLeap(cursor.getYear()) ? 366.0 : 365.0);
            cursor = segmentEnd;
        }

        return fraction;
    }

    private static int thirty360Us(LocalDate start, LocalDate end) {
        int startDay = start.getDayOfMonth();
        int endDay = end.getDayOfMonth();
        boolean startIsLastFebruaryDay = start.getMonthValue() == 2 && startDay == start.lengthOfMonth();
        boolean endIsLastFebruaryDay = end.getMonthValue() == 2 && endDay == end.lengthOfMonth();

        if (startIsLastFebruaryDay) {
            startDay = 30;
        }
        if (endIsLastFebruaryDay && startIsLastFebruaryDay) {
            endDay = 30;
        }
        if (endDay == 31 && startDay >= 30) {
            endDay = 30;
        } else if (endDay == 31) {
            endDay = 1;
            end = end.plusMonths(1);
        }
        if (startDay == 31) {
            startDay = 30;
        }

        return 360 * (end.getYear() - start.getYear())
                + 30 * (end.getMonthValue() - start.getMonthValue())
                + endDay - startDay;
    }
}
