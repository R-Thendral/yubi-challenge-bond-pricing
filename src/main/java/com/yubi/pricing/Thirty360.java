package com.yubi.pricing;

import java.time.LocalDate;

/** 30/360 Bond Basis: every month counts as 30 days, every year as 360. */
public final class Thirty360 implements DayCount {

    public static long days(LocalDate start, LocalDate end) {
        int d1 = Math.min(start.getDayOfMonth(), 30);
        int d2 = end.getDayOfMonth();
        if (d2 == 31 && d1 == 30) {
            d2 = 30;
        }
        return 360L * (end.getYear() - start.getYear())
                + 30L * (end.getMonthValue() - start.getMonthValue())
                + (d2 - d1);
    }

    @Override
    public double accruedShare(LocalDate start, LocalDate settlement, LocalDate end, int paymentsPerYear) {
        return days(start, settlement) * paymentsPerYear / 360.0;
    }

    @Override
    public double elapsedShare(LocalDate start, LocalDate settlement, LocalDate end, int paymentsPerYear) {
        // Month-end periods can count slightly over a full period, so cap at 1.
        return Math.min(1.0, accruedShare(start, settlement, end, paymentsPerYear));
    }
}
