# Yubi Bond Pricing Engine

An auditable, deterministic bond-pricing REST service for Yubi Engineering Campus Challenge **Problem 1: High-Precision Bond Pricing Engine**. It calculates dirty and clean prices, accrued interest, Macaulay and modified duration, and convexity from an explicit settlement date, coupon frequency, and day-count convention.

## Run

With Docker and Docker Compose installed:

```shell
docker compose up --build
```

This builds and starts the API, then sends a sample pricing request and prints the JSON response. The API listens on `http://localhost:8080`. To run the tests locally, install JDK 21 and Maven 3.9.9, then run `mvn test`.

## Example

```shell
curl -X POST http://localhost:8080/api/v1/bonds/price \
  -H "Content-Type: application/json" \
  -d '{
    "faceValue": 1000,
    "annualCouponRate": 0.05,
    "annualYield": 0.05,
    "issueDate": "2025-01-01",
    "settlementDate": "2025-01-01",
    "maturityDate": "2027-01-01",
    "couponFrequency": 1,
    "dayCountConvention": "ACT_365F"
  }'
```

Rates are decimal fractions (`0.05` means 5%). The response contains monetary values in the same units as `faceValue`. Supported day counts are `ACT_365F`, `ACT_ACT_ISDA`, and `THIRTY_360_US`; coupon frequencies are 1, 2, 4, and 12 payments per year.

## Pricing model

For each future cash flow \(CF_i\), the engine computes

\[
PV_i = \frac{CF_i}{(1+y/f)^{f\,\tau_i}}
\]

where \(y\) is the annual nominal yield, \(f\) is coupon frequency, and \(\tau_i\) is the selected year fraction from settlement to payment. Dirty price is the sum of present values; clean price is dirty price less accrued interest. Coupon amounts and accrued interest use the selected day-count convention. Monetary arithmetic uses `BigDecimal`; `StrictMath.pow` handles fractional-period discounting consistently.

## Project layout

- `src/main/java`: Spring Boot API, input validation, pricing service, and day-count implementation.
- `src/test/java`: unit, edge-case, and HTTP integration tests.
- `SUBMISSION.md`: challenge write-up, candidate fields to complete, and AI assistance audit.
- `Dockerfile` and `compose.yaml`: reproducible container build and one-command run.

## Scope and assumptions

This is a deterministic fixed-rate bullet-bond model, not a market-data feed, trade recommendation, or production trading system. It assumes annual nominal yield compounded at coupon frequency, unadjusted calendar coupon dates, no holidays, no embedded options, and redemption at par. Price elasticity of demand and complex business-day calendars are intentionally out of scope. See `SUBMISSION.md` for limits and possible extensions.
