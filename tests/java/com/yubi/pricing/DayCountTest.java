package com.yubi.pricing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class DayCountTest {
    private final Bond annual = new Bond(new BigDecimal("100"), new BigDecimal("0.10"), 1,
            LocalDate.of(2026, 1, 1), LocalDate.of(2028, 1, 1));
    private final LocalDate march = LocalDate.of(2026, 3, 1);

    private BigDecimal accrued(DayCount dayCount, Bond bond, LocalDate settlement) {
        return new Pricer(dayCount).price(bond, settlement, 0.08).accrued();
    }

    @Test
    void thirty360CountsSixtyDays() {
        assertEquals(new BigDecimal("1.666667"), accrued(new Thirty360(), annual, march)); // 10 * 60/360
    }

    @Test
    void actualConventionsCountFiftyNineDays() {
        assertEquals(new BigDecimal("1.616438"), accrued(new Actual365Fixed(), annual, march)); // 10 * 59/365
        assertEquals(new BigDecimal("1.616438"), accrued(new ActualActualIcma(), annual, march));
    }

    @Test
    void conventionsDifferInALeapYear() {
        Bond leap = new Bond(new BigDecimal("100"), new BigDecimal("0.10"), 1,
                LocalDate.of(2028, 1, 1), LocalDate.of(2030, 1, 1));
        LocalDate settlement = LocalDate.of(2028, 3, 1);
        assertEquals(new BigDecimal("1.643836"), accrued(new Actual365Fixed(), leap, settlement)); // 10 * 60/365
        assertEquals(new BigDecimal("1.639344"), accrued(new ActualActualIcma(), leap, settlement)); // 10 * 60/366
    }

    /** Regression: step 1 divided by the 179 days in this period instead of using 90/360. */
    @Test
    void thirty360AccruedOnMonthEndPeriodUses360DayYear() {
        Bond bond = new Bond(new BigDecimal("100"), new BigDecimal("0.08"), 2,
                LocalDate.of(2027, 8, 31), LocalDate.of(2029, 2, 28));
        assertEquals(new BigDecimal("2.000000"), accrued(new Thirty360(), bond, LocalDate.of(2027, 11, 30)));
    }
}
