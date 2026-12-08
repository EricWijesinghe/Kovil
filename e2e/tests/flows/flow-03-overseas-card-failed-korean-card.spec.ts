import { expect, test } from "@playwright/test";
import {
  CHECKOUT_FAIL_PATH,
  CHECKOUT_PATH,
  CHECKOUT_SUCCESS_PATH,
  FLOW_USE,
  openDemo,
} from "./flow-helpers";

// Flow 3 · Overseas card failed → pay with Korean card (prototype flows.csv, 7 steps).
// Steps tagged fixme have no screen on origin/main yet; bodies are written so they can be enabled as screens land.

test.use(FLOW_USE);

test("step 01 · c-checkout · overseas card is selected at checkout", async ({ page }) => {
  await openDemo(page, CHECKOUT_PATH);
  await expect(page.getByRole("radio", { name: /Overseas card/ })).toBeChecked();
  await expect(page.getByText(/refund/i).first()).toBeVisible();
});

// fixme: overseas card 3DS payment window is rendered by the PG (cross-origin); no in-app screen to assert.
test.fixme("step 02 · c-pay-3ds · overseas card payment window shows KRW amount and 3DS notice", async ({ page }) => {
  await openDemo(page, CHECKOUT_PATH);
  await page.getByRole("button", { name: "Pay now" }).click();
  await expect(page.getByText("Secure payment · KRW")).toBeVisible();
});

test("step 03 · c-pay-fail · overseas card approval failed explains reason and offers alternatives", async ({ page }) => {
  await openDemo(page, CHECKOUT_FAIL_PATH);
  await expect(page.getByRole("heading", { name: "Payment didn't go through" })).toBeVisible();
  await expect(page.getByRole("button", { name: "Pay with Korean card" })).toBeVisible();
});

test("step 04 · c-checkout-kr · checkout with Korean card selected", async ({ page }) => {
  await openDemo(page, CHECKOUT_PATH);
  await page.getByRole("radio", { name: "Korean card" }).check();
  await expect(page.getByRole("radio", { name: "Korean card" })).toBeChecked();
});

// fixme: English guide before Korean identity verification (c-kr-guide) not on main.
test.fixme("step 05 · c-kr-guide · English guide for Korean payment identity verification", async ({ page }) => {
  await openDemo(page, CHECKOUT_PATH);
  await page.getByRole("radio", { name: "Korean card" }).check();
  await page.getByRole("button", { name: "Pay now" }).click();
  await expect(page.getByRole("heading", { name: "Before you pay" })).toBeVisible();
  await expect(page.getByText("The next screen is in Korean")).toBeVisible();
});

// fixme: Korean PG identity verification window is rendered by the PG (cross-origin); no in-app screen to assert.
test.fixme("step 06 · c-kr-pg · Korean PG verification window shows English help", async ({ page }) => {
  await openDemo(page, CHECKOUT_PATH);
  await page.getByRole("radio", { name: "Korean card" }).check();
  await page.getByRole("button", { name: "Pay now" }).click();
  await expect(page.getByText("English help")).toBeVisible();
});

test("step 07 · c-order-done · payment complete after Korean card", async ({ page }) => {
  await openDemo(page, CHECKOUT_SUCCESS_PATH);
  await expect(page.getByRole("heading", { name: "Order placed" })).toBeVisible();
});
