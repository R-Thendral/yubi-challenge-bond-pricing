package com.yubi.pricing;

import java.time.LocalDate;
import java.util.List;

/** A bond prepared for one settlement date: the schedule is built once, then reused for any yield. */
final class Valuation {
    private final double[] periods;
    private final double[] amounts;
    private final int frequency;
    final double accrued;

    private Valuation(double[] periods, double[] amounts, int frequency, double accrued) {
        this.periods = periods;
        this.amounts = amounts;
        this.frequency = frequency;
        this.accrued = accrued;
    }

    static Valuation of(Bond bond, LocalDate settlement, DayCount dayCount) {
        if (settlement.isBefore(bond.issueDate()) || !settlement.isBefore(bond.maturityDate())) {
            throw new IllegalArgumentException("settlement must be from issue up to before maturity");
        }
        List<CashFlow> remaining = Schedule.of(bond).stream()
                .filter(f -> f.paymentDate().isAfter(settlement))
                .toList();
        CashFlow current = remaining.get(0);
        int f = bond.paymentsPerYear();
        double elapsed = dayCount.elapsedShare(current.periodStart(), settlement, current.paymentDate(), f);
        double accrued = current.coupon().doubleValue()
                * dayCount.accruedShare(current.periodStart(), settlement, current.paymentDate(), f);

        double[] periods = new double[remaining.size()];
        double[] amounts = new double[remaining.size()];
        for (int i = 0; i < periods.length; i++) {
            periods[i] = (1 - elapsed) + i;
            amounts[i] = remaining.get(i).total().doubleValue();
        }
        return new Valuation(periods, amounts, f, accrued);
    }

    double dirty(double annualYield) {
        double base = 1.0 + annualYield / frequency;
        // Payments are exactly one period apart, so one pow call is enough; then multiply.
        double factor = StrictMath.pow(base, -periods[0]);
        double step = 1.0 / base;
        double sum = 0;
        for (double amount : amounts) {
            sum += amount * factor;
            factor *= step;
        }
        return sum;
    }

    /** Rate of change of the dirty price as the yield changes. */
    double slope(double annualYield) {
        double base = 1.0 + annualYield / frequency;
        double sum = 0;
        for (int i = 0; i < periods.length; i++) {
            sum -= amounts[i] * periods[i] / frequency / StrictMath.pow(base, periods[i] + 1);
        }
        return sum;
    }

    /** Rate of change of the slope: the curve in the price-yield line. */
    double curvature(double annualYield) {
        double base = 1.0 + annualYield / frequency;
        double sum = 0;
        for (int i = 0; i < periods.length; i++) {
            sum += amounts[i] * periods[i] * (periods[i] + 1) / (frequency * frequency)
                    / StrictMath.pow(base, periods[i] + 2);
        }
        return sum;
    }

    /** Value using a separate zero rate for each payment date, compounded annually. */
    double dirtyOnCurve(ZeroCurve curve, double spread) {
        double sum = 0;
        for (int i = 0; i < periods.length; i++) {
            double years = periods[i] / frequency;
            double base = 1.0 + curve.rateAt(years) + spread;
            if (!(base > 0)) {
                throw new IllegalArgumentException("rate plus spread must be above -100%");
            }
            sum += amounts[i] / StrictMath.pow(base, years);
        }
        return sum;
    }

    boolean dependsOnYield() {
        return periods[periods.length - 1] > 0;
    }

    double lowestYield() {
        return -0.99 * frequency;
    }
}
