# Bond Pricing Engine (work in progress)

Run (needs Java 21 and Maven): `make run`
Run in Docker: `make docker`

## Flow
Bond (term sheet) -> Schedule (cash flows) -> Valuation (+ DayCount) -> Pricer or YieldSolver

## Current limits
Fixed coupons, bullet repayment, regular first coupon, no holiday calendar.
Day counts: 30/360 Bond Basis, Actual/365 Fixed, Actual/Actual ICMA (no end-of-February 30/360 variants).
