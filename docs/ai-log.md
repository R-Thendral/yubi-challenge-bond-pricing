# AI audit notes

- Tool: Claude (AI assistant), used to generate the code.
- Flaw (step 1): 30/360 accrued interest was computed as coupon * days / daysInPeriod.
  On a month-end period (31 Aug 2027 to 29 Feb 2028) the period counts 179 days, so accrued
  at 30 Nov was 2.011173 instead of 100 * 8% * 90/360 = 2.000000. All step 1 tests passed.
- Diagnosis: under 30/360 the accrual divisor is 360 per year, not the counted period length.
- Fix: DayCount now returns the accrued share itself. Regression test in DayCountTest.
- Flaw (step 2): the random test generator allowed issue day 28. For 28 Feb of a leap year with a
  maturity of 28 Feb in a common year, the month-end rule gives an irregular first period, which the
  engine rejects. Fix: generator limited to days 1-27; month-end cases have their own tests.
