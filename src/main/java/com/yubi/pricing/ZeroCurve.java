package com.yubi.pricing;

import java.util.List;

/**
 * Market zero rates by maturity in years. Straight-line interpolation between points,
 * flat before the first and after the last. Immutable, so safe to share between threads.
 */
public final class ZeroCurve {
    private final double[] years;
    private final double[] rates;

    /** Each row is {years, rate}, with years strictly increasing. */
    public ZeroCurve(List<double[]> points) {
        if (points.isEmpty()) {
            throw new IllegalArgumentException("curve needs at least one point");
        }
        years = new double[points.size()];
        rates = new double[points.size()];
        for (int i = 0; i < years.length; i++) {
            years[i] = points.get(i)[0];
            rates[i] = points.get(i)[1];
            if (!Double.isFinite(years[i]) || !Double.isFinite(rates[i]) || years[i] <= 0 || rates[i] <= -1) {
                throw new IllegalArgumentException("invalid curve point at row " + (i + 1));
            }
            if (i > 0 && years[i] <= years[i - 1]) {
                throw new IllegalArgumentException("curve years must be strictly increasing");
            }
        }
    }

    public double rateAt(double t) {
        if (t <= years[0]) {
            return rates[0];
        }
        for (int i = 1; i < years.length; i++) {
            if (t <= years[i]) {
                double w = (t - years[i - 1]) / (years[i] - years[i - 1]);
                return rates[i - 1] + w * (rates[i] - rates[i - 1]);
            }
        }
        return rates[rates.length - 1];
    }
}
