package com.yubi.pricing;

import java.time.LocalDate;

/** A rule for measuring time inside a coupon period. */
public interface DayCount {

    /** Interest earned so far, as a share of one regular coupon. */
    double accruedShare(LocalDate periodStart, LocalDate settlement, LocalDate periodEnd, int paymentsPerYear);

    /** How far through the period we are, from 0 to 1. Used for discounting. */
    double elapsedShare(LocalDate periodStart, LocalDate settlement, LocalDate periodEnd, int paymentsPerYear);
}
