# Problem 1 — High-Precision Bond Pricing Engine

**Candidate Name:** [Full name]

**Institution & Roll Identifier:** [VIT | college roll number]

**GitHub Repository Link:** https://github.com/Asmitcod/yubi-bond-pricing-engine

**Target Commit Hash:** [Fill with the frozen commit SHA at submission]

## 1. Problem Definition

Build a deterministic engine that values fixed-rate bullet bonds using explicit settlement, coupon, maturity, frequency, yield, and day-count inputs. The result must distinguish clean price, dirty price, and accrued interest and behave predictably on irregular date intervals.

## 2. Solution Approach and Use Case

The caller submits a validated bond and settlement scenario to a versioned REST endpoint. The service constructs maturity-anchored coupon dates, calculates each coupon and principal cash flow, discounts future cash flows, and returns price and interest-rate risk measures. Explicit conventions are preferred to implicit defaults: the caller chooses one of three supported day counts and a supported coupon frequency.

The implementation targets a clear, testable pricing core rather than market-data ingestion or a broad trading platform. `BigDecimal` is used for financial inputs, cash flows, and monetary aggregation; fractional-period discounting uses Java `StrictMath.pow`. This keeps the core dependency-light and its numerical assumptions visible.

## 3. User Interface

The interface is an HTTP JSON API: `POST /api/v1/bonds/price`. A separate UI is unnecessary for this engine-focused problem; the README includes a runnable request.

## 4. System Architecture and Technical Approach

Spring Boot separates HTTP validation and error responses from the pricing service and day-count calculations. For future cash flow \(CF_i\), the service uses \(PV_i=CF_i/(1+y/f)^{f\tau_i}\), where \(y\) is annual nominal yield, \(f\) is coupon frequency, and \(\tau_i\) is the selected settlement-to-payment year fraction. Dirty price is \(\sum PV_i\); clean price is dirty price less accrued interest. The response also reports Macaulay duration, modified duration, and convexity.

Coupon dates are calculated as multiples of the period length backward from maturity, avoiding month-end drift from repeated date subtraction. The container build pins Java and Maven image versions; the Maven project pins its Spring Boot parent and compiler plugin.

## 5. Invariants, Concurrency, and Edge Conditions

- Settlement must fall on or after issue and strictly before maturity.
- Face value must be positive; coupon rate nonnegative; yield must keep the per-period discount base positive.
- Only frequencies 1, 2, 4, and 12 and explicitly supported day counts are accepted.
- Coupon-date generation is anchored to maturity; accrued interest uses the previous coupon boundary.
- Tests cover par pricing, leap-year day counts, accrued interest, and invalid input.

The pricing operation is stateless and has no shared mutable pricing data, so requests can be processed concurrently without cross-request state.

## 6. Empirical Benchmarks and Metrics

No performance benchmark is claimed yet. Correctness is checked with automated tests, including a par bond whose clean price should equal face value within a stated decimal tolerance. Benchmark results should be added only after running a documented workload and recording machine, JDK, request mix, and measurement method.

## 7. Trade-Offs and Scalability Limits

The engine favors explicit conventions and auditability over support for every market convention. At 10× traffic, the stateless API can be replicated behind a load balancer; CPU profiling and request-latency percentiles should guide further optimization. Holiday calendars, stubs beyond the issue-date first period, floating rates, embedded options, market-data curves, and demand elasticity require separately specified models before production use.

## 8. AI Assistance Audit Log

AI assistance: GitHub Copilot was used to help inspect the assignment and job description, scaffold the implementation, and review test cases. During design, an initial iterative month-subtraction schedule idea was identified as capable of drifting after short months. The schedule was changed to derive every coupon date from maturity by an integer multiple of the coupon interval, and the pricing tests exercise date and leap-year cases. The candidate should verify this account against their actual development process before submission.
