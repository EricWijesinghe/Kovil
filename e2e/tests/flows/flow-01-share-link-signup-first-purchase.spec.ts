import { expect, test } from "@playwright/test";
import {
  CHECKOUT_PATH,
  CHECKOUT_SUCCESS_PATH,
  FLOW_USE,
  PRODUCT_PATH,
  SIGN_UP_PATH,
  openDemo,
} from "./flow-helpers";

// Flow 1 · Arrive via link, sign up, first purchase (prototype flows.csv, 17 steps).
// Steps tagged fixme have no screen on origin/main yet; bodies are written so they can be enabled as screens land.

test.use(FLOW_USE);

// fixme: "Open in app" bar (PWA install banner) has no component on main.
test.fixme("step 01 · c-pwa-product · shared link opens product in mobile web with Open in app bar", async ({ page }) => {
  await openDemo(page, PRODUCT_PATH);
  const bar = page.getByRole("region", { name: "Open in app" });
  await expect(bar).toBeVisible();
  await bar.getByRole("button", { name: "Close" }).click();
  await expect(bar).toBeHidden();
  await page.reload();
  await expect(bar).toBeHidden();
});

// fixme: guest login bottom sheet (c-login-sheet) does not exist on main; guests hit /sign-in directly.
test.fixme("step 02 · c-login-sheet · guest tapping Buy now gets a login sheet", async ({ page }) => {
  await openDemo(page, PRODUCT_PATH);
  await page.getByRole("button", { name: "Buy now" }).click();
  const sheet = page.getByRole("dialog", { name: "Log in to continue" });
  await expect(sheet).toBeVisible();
  await expect(sheet.getByRole("button", { name: "Continue with email" })).toBeVisible();
});

// fixme: not on main: getByRole('heading', { name: 'Sign up with email' }) missing in demo export
test.fixme("step 03 · c-email-signup · email, then two password fields with live rule checks", async ({ page }) => {
  await openDemo(page, SIGN_UP_PATH);
  await expect(page.getByRole("heading", { name: "Sign up with email" })).toBeVisible();
  await page.getByLabel("Email").fill("mia.tran@gmail.com");
  const password = page.getByLabel("Password", { exact: true });
  await password.fill("demo-only-password");
  await expect(page.getByLabel("Confirm password")).toBeVisible();
  await expect(page.getByText("8+ characters")).toBeVisible();
});

// fixme: verification-email notice screen (Check your inbox) not on main.
test.fixme("step 04 · c-email-inbox · verification email notice with resend timer", async ({ page }) => {
  await openDemo(page, "/verify-email");
  await expect(page.getByRole("heading", { name: "Verify email" })).toBeVisible();
  await expect(page.getByText("Check your inbox")).toBeVisible();
  await expect(page.getByRole("button", { name: /Resend in 0:\d\d/ })).toBeDisabled();
});

// fixme: terms agreement screen (Agreements) not on main.
test.fixme("step 05 · c-terms · agree-to-all toggle with required and optional items", async ({ page }) => {
  await openDemo(page, "/terms");
  await expect(page.getByRole("heading", { name: "Agreements" })).toBeVisible();
  const all = page.getByRole("checkbox", { name: "Agree to all" });
  await all.check();
  await expect(page.getByRole("checkbox", { name: "[Required] Terms of use" })).toBeChecked();
  await expect(page.getByRole("checkbox", { name: "[Optional] Marketing email" })).toBeChecked();
});

// fixme: style survey (quiz) screens do not exist on main.
test.fixme("step 06 · c-quiz-1 · style survey 1 picks styles in a 2-column grid with Skip", async ({ page }) => {
  await openDemo(page, "/survey?step=1");
  await expect(page.getByRole("heading", { name: "Pick styles you like" })).toBeVisible();
  await expect(page.getByText("Choose 2 or more.")).toBeVisible();
  await page.getByRole("button", { name: "Minimal" }).click();
  await expect(page.getByRole("button", { name: "Skip" })).toBeVisible();
});

// fixme: style survey step 2 (category) not on main.
test.fixme("step 07 · c-quiz-2 · style survey 2 picks category", async ({ page }) => {
  await openDemo(page, "/survey?step=2");
  await expect(page.getByRole("heading", { name: "Category" })).toBeVisible();
  await expect(page.getByRole("button", { name: "Skip" })).toBeVisible();
});

// fixme: style survey step 3 (usual size) not on main.
test.fixme("step 08 · c-quiz-3 · style survey 3 picks usual size", async ({ page }) => {
  await openDemo(page, "/survey?step=3");
  await expect(page.getByRole("heading", { name: "Usual size" })).toBeVisible();
  await expect(page.getByRole("button", { name: "Skip" })).toBeVisible();
});

// fixme: style survey step 4 (budget) not on main.
test.fixme("step 09 · c-quiz-4 · style survey 4 picks budget", async ({ page }) => {
  await openDemo(page, "/survey?step=4");
  await expect(page.getByRole("heading", { name: "Budget" })).toBeVisible();
  await expect(page.getByRole("button", { name: "Skip" })).toBeVisible();
});

// fixme: survey completion screen with first-purchase coupon not on main.
test.fixme("step 10 · c-quiz-done · survey complete shows first-purchase coupon", async ({ page }) => {
  await openDemo(page, "/survey/done");
  await expect(page.getByRole("heading", { name: "Your feed is ready" })).toBeVisible();
  await expect(page.getByText("WELCOME")).toBeVisible();
  await expect(page.getByRole("button", { name: "Start shopping" })).toBeVisible();
});

// fixme: post-signup return to the original product and guest-cart merge toast not on main.
test.fixme("step 11 · c-home-back · after signup returns to product and shows cart merge toast", async ({ page }) => {
  await openDemo(page, PRODUCT_PATH);
  await expect(page.getByRole("heading", { name: /Linen shirt/i })).toBeVisible();
  await expect(page.getByRole("status").getByText("2 items from before are in your cart.")).toBeVisible();
});

// fixme: not on main: getByRole('dialog').getByRole('group', { name: 'Color' }) missing in demo export
test.fixme("step 12 · c-option · add to cart opens option selection sheet with sold-out colours disabled", async ({ page }) => {
  await openDemo(page, PRODUCT_PATH);
  await page.getByRole("button", { name: "Add to cart" }).click();
  const sheet = page.getByRole("dialog");
  await expect(sheet.getByRole("group", { name: "Color" })).toBeVisible();
  await expect(sheet.getByRole("button", { name: /Ivory.*Sold out/ })).toBeDisabled();
});

// fixme: not on main: getByRole('radio', { name: /Overseas card/ }) missing in demo export
test.fixme("step 13 · c-checkout · overseas card is selected first with KRW charge notice", async ({ page }) => {
  await openDemo(page, CHECKOUT_PATH);
  await expect(page.getByRole("radio", { name: /Overseas card/ })).toBeChecked();
  await expect(page.getByText("No Korean ID needed")).toBeVisible();
});

// fixme: overseas card 3DS payment window is rendered by the PG (cross-origin); no in-app screen to assert.
test.fixme("step 14 · c-pay-3ds · overseas card payment window shows 3DS notice above the PG form", async ({ page }) => {
  await openDemo(page, CHECKOUT_PATH);
  await page.getByRole("button", { name: "Pay now" }).click();
  await expect(page.getByText("3DS verification")).toBeVisible();
});

// fixme: not on main: getByRole('heading', { name: 'Order placed' }) missing in demo export
test.fixme("step 15 · c-order-done · payment complete shows amount and ship-by date", async ({ page }) => {
  await openDemo(page, CHECKOUT_SUCCESS_PATH);
  await expect(page.getByRole("heading", { name: "Order placed" })).toBeVisible();
  await expect(page.getByText(/Ships by/)).toBeVisible();
  await expect(page.getByText(/Receipt sent to/)).toBeVisible();
});

// fixme: notification permission request right after first order is not wired on main.
test.fixme("step 16 · c-push-permission · order alerts primer then system permission prompt", async ({ page }) => {
  await openDemo(page, CHECKOUT_SUCCESS_PATH);
  await page.getByRole("button", { name: "Turn on order alerts" }).click();
  await expect(page.getByRole("dialog", { name: /Would Like to Send You Notifications/ })).toBeVisible();
});

// fixme: mobile-web add-to-home-screen guidance sheet not on main.
test.fixme("step 17 · c-pwa-a2hs · mobile web shows add-to-home-screen guidance after first order", async ({ page }) => {
  await openDemo(page, CHECKOUT_SUCCESS_PATH);
  await expect(page.getByRole("dialog", { name: "Add Kovil to Home Screen" })).toBeVisible();
});
