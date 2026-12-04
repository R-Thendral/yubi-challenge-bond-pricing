package com.yubi.pricing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class RiskTest {
    private final Pricer pricer = new Pricer(new Thirty360());
    private final LocalDate issue = LocalDate.of(2026, 1, 1);

    private Bond bond(String coupon, int years) {
        return new Bond(new BigDecimal("100"), new BigDecimal(coupon), 1, issue, issue.plusYears(years));
    }

    @Test
    void zeroCouponDurationEqualsTimeToMaturity() {
        assertEquals(5.0, pricer.risk(bond("0", 5), issue, 0.08).macaulayDuration(), 1e-12);
    }

    @Test
    void formulasAgreeWithSmallYieldBumps() {
        Valuation v = Valuation.of(bond("0.10", 10), LocalDate.of(2026, 5, 17), new Thirty360());
        double h = 1e-4;
        for (double y : new double[] {-0.01, 0.0, 0.08, 0.25}) {
            double up = v.dirty(y + h);
            double down = v.dirty(y - h);
            assertEquals((up - down) / (2 * h), v.slope(y), Math.abs(v.slope(y)) * 1e-5);
            assertEquals((up - 2 * v.dirty(y) + down) / (h * h), v.curvature(y), v.curvature(y) * 1e-4);
        }
    }

    @Test
    void longerBondsAreMoreSensitive() {
        double previous = 0;
        for (int years = 1; years <= 30; years++) {
            double duration = pricer.risk(bond("0.08", years), issue, 0.08).modifiedDuration();
            assertTrue(duration > previous);
            previous = duration;
        }
    }

    @Test
    void flatCurveMatchesPricingAtThatYield() {
        ZeroCurve flat = new ZeroCurve(List.of(new double[] {1, 0.07}));
        Bond b = bond("0.10", 4);
        assertEquals(pricer.price(b, issue, 0.08), pricer.priceOnCurve(b, issue, flat, 0.01));
    }

    @Test
    void curveInterpolatesAndStaysFlatOutside() {
        ZeroCurve curve = new ZeroCurve(List.of(new double[] {1, 0.06}, new double[] {3, 0.10}));
        assertEquals(0.08, curve.rateAt(2), 1e-12);
        assertEquals(0.06, curve.rateAt(0.1), 1e-12);
        assertEquals(0.10, curve.rateAt(30), 1e-12);
    }

    @Test
    void rejectsBadCurves() {
        assertThrows(IllegalArgumentException.class, () -> new ZeroCurve(List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new ZeroCurve(List.of(new double[] {2, 0.07}, new double[] {1, 0.07})));
    }
}
