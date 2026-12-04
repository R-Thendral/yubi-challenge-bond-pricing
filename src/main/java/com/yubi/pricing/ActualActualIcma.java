package com.yubi.pricing;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Actual/Actual (ICMA): real days passed divided by real days in this coupon period. */
public final class ActualActualIcma implements DayCount {

    @Override
    public double accruedShare(LocalDate start, LocalDate settlement, LocalDate end, int paymentsPerYear) {
        return (double) ChronoUnit.DAYS.between(start, settlement) / ChronoUnit.DAYS.between(start, end);
    }

    @Override
    public double elapsedShare(LocalDate start, LocalDate settlement, LocalDate end, int paymentsPerYear) {
        return accruedShare(start, settlement, end, paymentsPerYear);
    }
}
