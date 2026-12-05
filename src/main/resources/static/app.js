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

async function priceBond() {
  errorMessage.hidden = true;
  document.querySelector("#result-content").hidden = false;
  calculateButton.disabled = true;
  calculateButtonLabel.textContent = "Calculating…";

  const values = Object.fromEntries(new FormData(form));
  const request = {
    ...values,
    faceValue: Number(values.faceValue),
    annualCouponRate: Number(values.annualCouponRate) / 100,
    annualYield: Number(values.annualYield) / 100,
    couponFrequency: Number(values.couponFrequency),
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

priceBond();
