# Bond Pricing Engine (work in progress)

Run (needs Java 21 and Maven): `make run`
Run in Docker: `make docker`

## Flow
Bond (term sheet) -> Schedule (cash flows) -> Valuation (+ DayCount) -> Pricer or YieldSolver

## Current limits
Fixed coupons, bullet repayment, regular first coupon, no holiday calendar.
Day counts: 30/360 Bond Basis, Actual/365 Fixed, Actual/Actual ICMA (no end-of-February 30/360 variants).

## Models and assumptions
- Risk: Macaulay and modified duration, convexity and DV01, from exact derivatives of the price.
- Curve: annual-compounded zero rates, linear interpolation, flat extrapolation, plus a constant spread.
- Demand: constant-elasticity (log-log) least squares. Shows association, not causation.
- Files in `src/main/resources/sample/` are synthetic.
