package com.yubi.pricing;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Actual/365 Fixed: real days for interest, always divided by 365. */
public final class Actual365Fixed implements DayCount {

    @Override
    public double accruedShare(LocalDate start, LocalDate settlement, LocalDate end, int paymentsPerYear) {
        return ChronoUnit.DAYS.between(start, settlement) * paymentsPerYear / 365.0;
    }

    /** Assumption: discounting uses the real position inside the period, which stays within 0 to 1. */
    @Override
    public double elapsedShare(LocalDate start, LocalDate settlement, LocalDate end, int paymentsPerYear) {
        return (double) ChronoUnit.DAYS.between(start, settlement) / ChronoUnit.DAYS.between(start, end);
    }
}
