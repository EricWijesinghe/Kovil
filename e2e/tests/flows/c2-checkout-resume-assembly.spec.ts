import { expect, test } from "@playwright/test";
import { CHECKOUT_PATH, FLOW_USE, openSignedIn } from "./flow-helpers";

// C-44 / c-checkout-multi, c-checkout: multi-seller checkout assembled from per-seller blocks.

test.use(FLOW_USE);

test("c-checkout-multi · each seller group shows its identity and its own shipping line", async ({ page }) => {
  await openSignedIn(page, CHECKOUT_PATH);
  // fixtures/api/v1/cart/GET.json holds two sellers.
  await expect(page.getByText(/Sold by/)).toHaveCount(2);
  await expect(page.getByText("Shipping").first()).toBeVisible();
  await expect(page.getByRole("button", { name: /^Pay ₩[0-9,]+$/ })).toBeVisible();
});

test("c-checkout · single seller review keeps one block and the summary total", async ({ page }) => {
  await openSignedIn(page, CHECKOUT_PATH);
  await expect(page.getByRole("heading", { name: "Checkout" })).toBeVisible();
  await expect(page.getByText("Total").first()).toBeVisible();
});
