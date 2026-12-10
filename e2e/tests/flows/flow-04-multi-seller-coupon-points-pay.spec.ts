import { expect, test } from "@playwright/test";
import {
  CART_PATH,
  CHECKOUT_PATH,
  CHECKOUT_SUCCESS_PATH,
  FLOW_USE,
  openSignedIn,
} from "./flow-helpers";

// Flow 4 · Multi-seller cart → coupon and points → pay (prototype flows.csv, 11 steps).
// Steps tagged fixme have no screen on origin/main yet; bodies are written so they can be enabled as screens land.

test.use(FLOW_USE);

// fixme: not on main: getByRole('checkbox', { name: /Select all/ }) missing in the customer build
test.fixme("step 01 · c-cart · cart groups items by seller with select-all", async ({ page }) => {
  await openSignedIn(page, CART_PATH);
  await expect(page.getByRole("checkbox", { name: /Select all/ })).toBeVisible();
  await expect(page.getByRole("button", { name: "Delete selected" })).toBeVisible();
  await expect(page.getByRole("heading", { name: "MIXXO" })).toBeVisible();
  await expect(page.getByRole("heading", { name: "dear.min" })).toBeVisible();
});

// fixme: cart option change sheet (Change option) not on main.
test.fixme("step 02 · c-cart-option · cart option change sheet disables sold-out options", async ({ page }) => {
  await openSignedIn(page, CART_PATH);
  await page.getByRole("button", { name: "Change option" }).first().click();
  const sheet = page.getByRole("dialog", { name: "Change option" });
  await expect(sheet.getByRole("button", { name: /Gray.*Sold out/ })).toBeDisabled();
});

// fixme: not on main: getByRole('heading', { name: 'Checkout' }) missing in the customer build
test.fixme("step 03 · c-checkout-multi · checkout pays several sellers at once with per-seller shipping", async ({ page }) => {
  await openSignedIn(page, CHECKOUT_PATH);
  await expect(page.getByRole("heading", { name: "Checkout" })).toBeVisible();
  await expect(page.getByText("Shipping").first()).toBeVisible();
  await expect(page.getByRole("button", { name: /^Pay ₩[0-9,]+$/ })).toBeVisible();
});

// fixme: not on main: getByRole('button', { name: 'Change address' }) missing in the customer build
test.fixme("step 04 · c-address-list · shipping address list marks default address", async ({ page }) => {
  await openSignedIn(page, CHECKOUT_PATH);
  await page.getByRole("button", { name: "Change address" }).click();
  await expect(page.getByRole("heading", { name: "Addresses" })).toBeVisible();
  await expect(page.getByText("Default").first()).toBeVisible();
});

// fixme: not on main: getByRole('button', { name: 'Change address' }) missing in the customer build
test.fixme("step 05 · c-address-search · address search accepts English or Korean terms", async ({ page }) => {
  await openSignedIn(page, CHECKOUT_PATH);
  await page.getByRole("button", { name: "Change address" }).click();
  await page.getByRole("button", { name: "Add new address" }).click();
  await expect(page.getByRole("searchbox", { name: /Search address/ })).toBeVisible();
});

// fixme: not on main: getByRole('button', { name: 'Change address' }) missing in the customer build
test.fixme("step 06 · c-address-form · recipient and detail address show inline errors when empty", async ({ page }) => {
  await openSignedIn(page, CHECKOUT_PATH);
  await page.getByRole("button", { name: "Change address" }).click();
  await page.getByRole("button", { name: "Add new address" }).click();
  await page.getByRole("button", { name: "Save address" }).click();
  await expect(page.getByRole("alert").first()).toBeVisible();
});

// fixme: not on main: getByRole('button', { name: 'Coupons' }) missing in the customer build
test.fixme("step 07 · c-coupon-sheet · coupon sheet preselects the largest usable coupon", async ({ page }) => {
  await openSignedIn(page, CHECKOUT_PATH);
  await page.getByRole("button", { name: "Coupons" }).click();
  const sheet = page.getByRole("dialog", { name: "Coupons" });
  await expect(sheet.getByRole("radio", { name: /20% off/ })).toBeChecked();
  await expect(sheet.getByRole("radio", { name: /expired|not applicable/i }).first()).toBeDisabled();
});

// fixme: not on main: getByRole('textbox', { name: 'Points' }) missing in the customer build
test.fixme("step 08 · c-checkout-points · points input shows an error when over the balance", async ({ page }) => {
  await openSignedIn(page, CHECKOUT_PATH);
  await page.getByRole("textbox", { name: "Points" }).fill("999999");
  await page.getByRole("button", { name: "Apply points" }).click();
  await expect(page.getByRole("alert")).toBeVisible();
});

// fixme: not on main: getByRole('textbox', { name: 'Points' }) missing in the customer build
test.fixme("step 09 · c-checkout-pts-applied · points applied reduce the final amount", async ({ page }) => {
  await openSignedIn(page, CHECKOUT_PATH);
  await page.getByRole("textbox", { name: "Points" }).fill("1000");
  await page.getByRole("button", { name: "Apply points" }).click();
  await expect(page.getByText("Points applied")).toBeVisible();
  await expect(page.getByRole("button", { name: /^Pay ₩[0-9,]+$/ })).toBeVisible();
});

// fixme: overseas card 3DS payment window is rendered by the PG (cross-origin); no in-app screen to assert.
test.fixme("step 10 · c-pay-3ds · overseas card payment window shows 3DS notice", async ({ page }) => {
  await openSignedIn(page, CHECKOUT_PATH);
  await page.getByRole("button", { name: /^Pay ₩[0-9,]+$/ }).click();
  await expect(page.getByText("3DS verification")).toBeVisible();
});

// fixme: not on main: getByRole('heading', { name: 'Order placed' }) missing in the customer build
test.fixme("step 11 · c-order-done · payment complete for multi-seller order", async ({ page }) => {
  await openSignedIn(page, CHECKOUT_SUCCESS_PATH);
  await expect(page.getByRole("heading", { name: "Order placed" })).toBeVisible();
});
