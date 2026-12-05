# Submission Header: Problem 1 — High-Precision Bond Pricing Engine

Candidate Name: ASMIT BISHT

Institution & Roll Identifier: VIT CHENNAI | 23BRS1027

GitHub Repository Link: https://github.com/Asmitcod/yubi-bond-pricing-engine

Target Commit Hash: Final frozen commit SHA is provided to the coordinator with this write-up.

## 1. Problem Definition

Build a deterministic engine that values fixed-rate bullet bonds using explicit settlement, coupon, maturity, frequency, yield, and day-count inputs. The result must distinguish clean price, dirty price, and accrued interest and behave predictably on irregular date intervals.

## 2. Solution Approach with usecase

The caller submits a validated bond and settlement scenario to a versioned REST endpoint. The service constructs maturity-anchored coupon dates, calculates each coupon and principal cash flow, discounts future cash flows, and returns price and interest-rate risk measures. Explicit conventions are preferred to implicit defaults: the caller chooses one of three supported day counts and a supported coupon frequency. A separate demand-sensitivity endpoint models the effect of a specified price shock and user-supplied price elasticity.

The implementation targets a clear, testable pricing core rather than a broad trading platform. `BigDecimal` is used for financial inputs, cash flows, and monetary aggregation; fractional-period discounting uses Java `StrictMath.pow`. Regular coupon cash flows are face value × coupon rate ÷ frequency; day counts govern stubs, accrued interest, and discount periods.

## 3. User Interface Design

The responsive calculator lets users enter bond terms and immediately see clean price, dirty price, accrued interest, duration, and convexity. Its optional demand scenario applies the constant-elasticity curve \(Q_1/Q_0=(P_1/P_0)^\epsilon\). The APIs are `POST /api/v1/bonds/price` and `POST /api/v1/bonds/demand-sensitivity`.

## 4. System Architecture & Technical Approach

Spring Boot separates HTTP validation and error responses from pricing, demand sensitivity, and day-count services. For future cash flow \(CF_i\), the service uses \(PV_i=CF_i/(1+y/f)^{f\tau_i}\), where \(y\) is annual nominal yield, \(f\) is coupon frequency, and \(\tau_i\) is the selected settlement-to-payment year fraction. Dirty price is \(\sum PV_i\); clean price is dirty price less accrued interest. The response also reports Macaulay duration, modified duration, and convexity. For the optional demand scenario, \(Q_1/Q_0=(P_1/P_0)^\epsilon\); the user supplies elasticity \(\epsilon\), and the tool does not infer a market demand curve.

Coupon dates are calculated as multiples of the period length backward from maturity, avoiding month-end drift from repeated date subtraction. The container build pins Java and Maven image versions; the Maven project pins its Spring Boot parent and compiler plugin.

## 5. Invariants, Concurrency, and Edge Conditions

- Settlement must fall on or after issue and strictly before maturity.
- Face value must be positive; coupon rate nonnegative; yield must keep the per-period discount base positive.
- Only frequencies 1, 2, 4, and 12 and explicitly supported day counts are accepted.
- Coupon-date generation is anchored to maturity; accrued interest uses the previous coupon boundary.
- The automated suite covers API behavior, par pricing, fixed leap-year coupons, day-count edge cases, accrued interest, demand elasticity, and invalid input.

The pricing operation is stateless and has no shared mutable pricing data, so requests can be processed concurrently without cross-request state.

## 6. Empirical Benchmarks & Performance Metrics

On 2026-12-06, `scripts/benchmark.java` measured 1,000 sequential pricing requests after 200 warm-ups: **461.55 requests/s**, with **1.780 ms p50**, **4.625 ms p95**, and **5.925 ms p99** end-to-end loopback latency. Environment: Windows 11, OpenJDK Temurin 21.0.12.1, 13th Gen Intel Core i5-13500H (6 cores). The workload priced a five-year semi-annual bond (5% coupon, 4.5% yield, ACT/365F). These single-run local results include HTTP client and loopback overhead; rerun using the documented benchmark command to reproduce on another host.

## 7. Trade-Off Analysis & Scalability Limits

The engine favors explicit conventions and auditability over support for every market convention. At 10× traffic, the stateless API can be replicated behind a load balancer; CPU profiling and request-latency percentiles should guide further optimization. Holiday calendars, floating rates, embedded options, live market-data curves, and calibrated market demand require separately specified models before production use. The elasticity feature is a transparent user-defined scenario, not an empirical market forecast.

## 8. AI Assistance Audit Log

AI assistance: GitHub Copilot was used to inspect the assignment and job description, implement the application, and help develop tests. An early pricing implementation incorrectly derived a regular coupon amount from the elapsed calendar-day fraction, which can overstate an annual coupon in a leap year. A leap-year test exposed the issue; the implementation was corrected to pay the contractual coupon per period, reserving day-count accrual for stub periods and accrued interest. The maturity-anchored coupon-date schedule avoids accumulating short-month drift.
