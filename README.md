# Yield — Yubi Bond Pricing Engine by Asmit 23brs1027

An auditable, deterministic bond-pricing calculator for Yubi Engineering Campus Challenge **Problem 1: High-Precision Bond Pricing Engine**. Enter bond terms in the web page to calculate dirty and clean prices, accrued interest, Macaulay and modified duration, and convexity.

## Run

With Docker Desktop running and Docker Compose installed:

```shell
docker compose up --build
```

Open `http://localhost:8080` for the calculator. Compose also sends a sample API request and prints its JSON response. The image build runs the automated test suite before packaging.
**Live demo:** <https://yubi-bond-pricing-engine.onrender.com>

### Run without Docker

Install JDK 21 and Maven 3.9.9, then run:

```shell
mvn spring-boot:run
```

Open `http://localhost:8080`. Alternatively, build with `mvn package` and run `java -jar target/bond-pricing-engine-0.1.0.jar`.

### Deploy a shareable website

1. Sign in to [Render](https://render.com/) with GitHub.
2. Select **New + → Blueprint** and choose `Asmitcod/yubi-bond-pricing-engine`.
3. Confirm creation of the `yubi-bond-pricing-engine` web service. Render reads `render.yaml` and builds the included Dockerfile; no environment variables are required.
4. Open the Render URL it provides. The calculator and pricing API are served together. The free instance may take a minute to wake up after being idle.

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

The calculator also exposes a separate constant-elasticity scenario at `POST /api/v1/bonds/demand-sensitivity`:

```json
{
  "basePrice": 1000,
  "priceChangePercent": 1,
  "priceElasticity": -1.2
}
```

It applies \(Q_1/Q_0=(P_1/P_0)^\epsilon\) and returns the price after the specified shock and the implied percentage change in demand. The elasticity is an explicit user assumption, not a market estimate or trading signal.

## Pricing model

For each future cash flow \(CF_i\), the engine computes

\[
PV_i = \frac{CF_i}{(1+y/f)^{f\,\tau_i}}
\]

where \(y\) is the annual nominal yield, \(f\) is coupon frequency, and \(\tau_i\) is the selected year fraction from settlement to payment. Dirty price is the sum of present values; clean price is dirty price less accrued interest. Regular coupon amounts are face value × coupon rate ÷ frequency; the selected day-count convention applies to stub coupons, accrued interest, and discount periods. Monetary arithmetic uses `BigDecimal`; `StrictMath.pow` handles fractional-period discounting consistently.

## Project layout

- `src/main/java`: Spring Boot API, input validation, pricing service, and day-count implementation.
- `src/main/resources/static`: responsive bond calculator served from the app homepage.
- `tests/`: unit, edge-case, and HTTP integration tests, run by Maven.
- `SUBMISSION.md`: challenge write-up and AI assistance audit.
- `Dockerfile`, `compose.yaml`, and `render.yaml`: container build, local run, and Render deployment configuration.

## Tests

Install JDK 21 and Maven 3.9.9, then run `mvn test`.
GitHub Actions also runs `mvn verify` for pushes to `main` and pull requests.

## Benchmark

Start the app, then run this JDK 21 source-file command from the repository root:

```shell
java scripts/benchmark.java http://localhost:8080
```

It warms up with 200 pricing requests, then measures 1,000 sequential API requests and reports observed throughput and p50/p95/p99 latency. Results include HTTP client and local network overhead and are specific to the machine running the test.

## Scope and assumptions

This is a deterministic fixed-rate bullet-bond model, not a market-data feed, trade recommendation, or production trading system. The demand calculation is a scenario from the user-supplied constant-elasticity assumption, not a calibrated demand model or market-clearing price. The pricing engine assumes annual nominal yield compounded at coupon frequency, unadjusted calendar coupon dates, no holidays, no embedded options, and redemption at par. See `SUBMISSION.md` for limits and possible extensions.
