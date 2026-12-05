const form = document.querySelector("#pricing-form");
const errorMessage = document.querySelector("#error-message");
const calculateButton = form.querySelector('button[type="submit"]');
const calculateButtonLabel = calculateButton.querySelector("span");

const example = {
  faceValue: "1000",
  annualCouponRate: "5",
  annualYield: "4.5",
  issueDate: "2024-01-01",
  settlementDate: "2025-01-01",
  maturityDate: "2030-01-01",
  couponFrequency: "2",
  dayCountConvention: "ACT_365F",
  priceChangePercent: "1",
  priceElasticity: "-1.2",
};

const currency = new Intl.NumberFormat("en-US", {
  style: "currency",
  currency: "INR",
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
});
const decimal = new Intl.NumberFormat("en-US", {
  minimumFractionDigits: 2,
  maximumFractionDigits: 4,
});
let lastDirtyPrice = null;

function showError(message) {
  errorMessage.textContent = message;
  errorMessage.hidden = false;
  document.querySelector("#result-content").hidden = true;
}

function showResult(result, faceValue) {
  document.querySelector("#result-content").hidden = false;
  errorMessage.hidden = true;
  document.querySelector("#clean-price").textContent = currency.format(result.cleanPrice);
  document.querySelector("#dirty-price").textContent = currency.format(result.dirtyPrice);
  document.querySelector("#accrued-interest").textContent = currency.format(result.accruedInterest);
  document.querySelector("#face-value-caption").textContent = currency.format(faceValue);
  document.querySelector("#macaulay-duration").textContent = decimal.format(result.macaulayDurationYears);
  document.querySelector("#modified-duration").textContent = decimal.format(result.modifiedDurationYears);
  document.querySelector("#convexity").textContent = decimal.format(result.convexityYearsSquared);
  document.querySelector("#result-badge").innerHTML = '<span class="live-dot"></span> Calculated';
}

async function updateDemandScenario(basePrice) {
  const demandError = document.querySelector("#demand-error");
  demandError.hidden = true;
  document.querySelector("#shocked-price").textContent = "Calculating…";
  document.querySelector("#demand-change").textContent = "Calculating…";

  const request = {
    basePrice,
    priceChangePercent: Number(form.elements.namedItem("priceChangePercent").value),
    priceElasticity: Number(form.elements.namedItem("priceElasticity").value),
  };

  try {
    const response = await fetch("/api/v1/bonds/demand-sensitivity", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(request),
    });
    const result = await response.json();

    if (!response.ok) {
      throw new Error(result.detail || result.message || "Check the demand scenario inputs.");
    }

    document.querySelector("#shocked-price").textContent = currency.format(result.shockedPrice);
    const sign = result.estimatedDemandChangePercent > 0 ? "+" : "";
    document.querySelector("#demand-change").textContent =
      `${sign}${decimal.format(result.estimatedDemandChangePercent)}%`;
    document.querySelector("#demand-caption").textContent =
      `Assumed elasticity ${decimal.format(result.priceElasticity)}; scenario only, not a demand forecast.`;
  } catch (error) {
    document.querySelector("#shocked-price").textContent = "—";
    document.querySelector("#demand-change").textContent = "—";
    demandError.textContent = error instanceof Error ? error.message : "Could not calculate demand sensitivity.";
    demandError.hidden = false;
  }
}

async function priceBond() {
  errorMessage.hidden = true;
  document.querySelector("#result-content").hidden = false;
  calculateButton.disabled = true;
  calculateButtonLabel.textContent = "Calculating…";

  const values = Object.fromEntries(new FormData(form));
  const { priceChangePercent, priceElasticity, ...bondValues } = values;
  const request = {
    ...bondValues,
    faceValue: Number(bondValues.faceValue),
    annualCouponRate: Number(bondValues.annualCouponRate) / 100,
    annualYield: Number(bondValues.annualYield) / 100,
    couponFrequency: Number(bondValues.couponFrequency),
  };

  try {
    const response = await fetch("/api/v1/bonds/price", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(request),
    });
    const result = await response.json();

    if (!response.ok) {
      throw new Error(result.detail || result.message || "Check the bond dates, yield and coupon frequency.");
    }

    showResult(result, request.faceValue);
    lastDirtyPrice = result.dirtyPrice;
    await updateDemandScenario(lastDirtyPrice);
  } catch (error) {
    showError(error instanceof Error ? error.message : "Something went wrong. Please try again.");
  } finally {
    calculateButton.disabled = false;
    calculateButtonLabel.textContent = "Calculate bond price";
  }
}

form.addEventListener("submit", (event) => {
  event.preventDefault();
  if (form.reportValidity()) {
    priceBond();
  }
});

document.querySelector("#reset-button").addEventListener("click", () => {
  for (const [name, value] of Object.entries(example)) {
    form.elements.namedItem(name).value = value;
  }
  priceBond();
});

for (const name of ["priceChangePercent", "priceElasticity"]) {
  form.elements.namedItem(name).addEventListener("change", () => {
    if (lastDirtyPrice !== null) {
      updateDemandScenario(lastDirtyPrice);
    }
  });
}

priceBond();
