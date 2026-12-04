# High-Precision Bond Pricing Engine

Yubi Engineering Campus Challenge, Problem 1.

## Run (one command)

    docker build -t bond-pricing . && docker run --rm bond-pricing

Without Docker (Java 21 and Maven):

    mvn -B clean package && java -jar target/bond-pricing-0.1.0.jar

`make run` does the same where `make` is available. The run shows a demo, prices a sample file and benchmarks.

## Commands

    java -jar target/bond-pricing-0.1.0.jar demo
    java -jar target/bond-pricing-0.1.0.jar batch my.csv
    java -jar target/bond-pricing-0.1.0.jar bench 200000
    mvn -B test

Batch columns: `id,face,coupon,paymentsPerYear,issue,maturity,settlement,dayCount,yield`.
Rates are decimals, dates are YYYY-MM-DD, day count is `30/360`, `ACT/365F` or `ACT/ACT-ICMA`.
Invalid rows report an error and the other rows are still priced.

## Execution flow

    CSV row -> BondFile -> Bond -> BatchPricer (thread pool)
                                     -> Pricer -> Valuation (Schedule + DayCount) -> Price
    Pricer also gives Risk and curve prices; YieldSolver inverts price to yield.
    DemandModel fits elasticity from price/quantity data.

## Models and assumptions

- Dirty price: each remaining payment discounted at the yield, compounded at the coupon frequency.
- Day counts: 30/360 Bond Basis, Actual/365 Fixed, Actual/Actual ICMA. For Actual/365F, discounting uses the actual position in the period.
- Curve: annual-compounded zero rates, linear interpolation, flat extrapolation, plus a constant spread.
- Risk: durations, convexity and DV01 from exact derivatives.
- Demand: constant-elasticity (log-log) least squares. Association, not causation.
- All files in `src/main/resources/sample/` are synthetic.

## Not supported

Floating or amortising coupons, calls, irregular first coupons, holiday calendars, end-of-February 30/360 variants.
