package com.yubi.pricing;

import java.util.List;

/**
 * Constant-elasticity demand: ln(quantity) = intercept + elasticity * ln(price),
 * fitted by ordinary least squares. It measures association in the data; it does not prove
 * that price caused the change in demand.
 */
public record DemandModel(double elasticity, double intercept, double standardError,
                          double rSquared, int observations) {

    /** Each row is {price, quantity}. */
    public static DemandModel fit(List<double[]> rows) {
        int n = rows.size();
        if (n < 3) {
            throw new IllegalArgumentException("need at least 3 observations");
        }
        double[] x = new double[n];
        double[] y = new double[n];
        double meanX = 0;
        double meanY = 0;
        for (int i = 0; i < n; i++) {
            double price = rows.get(i)[0];
            double quantity = rows.get(i)[1];
            if (!(price > 0 && quantity > 0) || !Double.isFinite(price) || !Double.isFinite(quantity)) {
                throw new IllegalArgumentException("price and quantity must be positive numbers");
            }
            x[i] = StrictMath.log(price);
            y[i] = StrictMath.log(quantity);
            meanX += x[i] / n;
            meanY += y[i] / n;
        }
        double sxx = 0;
        double sxy = 0;
        double syy = 0;
        for (int i = 0; i < n; i++) {
            sxx += (x[i] - meanX) * (x[i] - meanX);
            sxy += (x[i] - meanX) * (y[i] - meanY);
            syy += (y[i] - meanY) * (y[i] - meanY);
        }
        if (sxx < 1e-12) {
            throw new IllegalArgumentException("prices must vary to measure elasticity");
        }
        double slope = sxy / sxx;
        double residual = Math.max(0, syy - slope * sxy);
        double rSquared = syy == 0 ? 1 : 1 - residual / syy;
        return new DemandModel(slope, meanY - slope * meanX, Math.sqrt(residual / (n - 2) / sxx), rSquared, n);
    }

    public double quantityAt(double price) {
        if (!(price > 0)) {
            throw new IllegalArgumentException("price must be positive");
        }
        return StrictMath.exp(intercept + elasticity * StrictMath.log(price));
    }
}
