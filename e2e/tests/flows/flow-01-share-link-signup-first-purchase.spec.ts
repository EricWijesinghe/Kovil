import { expect, test } from "@playwright/test";
import {
  CHECKOUT_PATH,
  CHECKOUT_SUCCESS_PATH,
  FLOW_USE,
  PRODUCT_PATH,
  SIGN_UP_PATH,
  openApp,
  openSignedIn,
} from "./flow-helpers";

// Flow 1 · Arrive via link, sign up, first purchase (prototype flows.csv, 17 steps).
// Steps tagged fixme have no screen on origin/main yet; bodies are written so they can be enabled as screens land.

test.use(FLOW_USE);

// fixme: "Open in app" bar (PWA install banner) has no component on main.
test.fixme("step 01 · c-pwa-product · shared link opens product in mobile web with Open in app bar", async ({ page }) => {
  await openApp(page, PRODUCT_PATH);
  const bar = page.getByRole("region", { name: "Open in app" });
  await expect(bar).toBeVisible();
  await bar.getByRole("button", { name: "Close" }).click();
  await expect(bar).toBeHidden();
  await page.reload();
  await expect(bar).toBeHidden();
});

// fixme: guest login bottom sheet (c-login-sheet) does not exist on main; guests hit /sign-in directly.
test.fixme("step 02 · c-login-sheet · guest tapping Buy now gets a login sheet", async ({ page }) => {
  await openApp(page, PRODUCT_PATH);
  // Buy now opens the option sheet (c-option); its own Buy now asks a guest to log in.
  await page.getByRole("button", { name: "Buy now" }).click();
  await page.getByRole("button", { name: "Buy now" }).last().click();
  const sheet = page.getByRole("dialog", { name: "Log in to continue" });
  await expect(sheet).toBeVisible();
  await expect(sheet.getByRole("button", { name: "Continue with email" })).toBeVisible();
});

// fixme: not on main: getByRole('heading', { name: 'Sign up with email' }) missing in the customer build
test.fixme("step 03 · c-email-signup · email, then two password fields with live rule checks", async ({ page }) => {
  await openApp(page, SIGN_UP_PATH);
  await expect(page.getByRole("heading", { name: "Sign up with email" })).toBeVisible();
  await page.getByLabel("Email").fill("mia.tran@gmail.com");
  const password = page.getByLabel("Password", { exact: true });
  await password.fill("test-only-password");
  await expect(page.getByLabel("Confirm password")).toBeVisible();
  await expect(page.getByText("8+ characters")).toBeVisible();
});

test("step 04 · c-email-inbox · verification email notice with resend timer", async ({ page }) => {
  await openApp(page, "/verify-email");
  await expect(page.getByRole("heading", { name: "Verify email" })).toBeVisible();
  await expect(page.getByText("Check your inbox")).toBeVisible();
  await expect(page.getByRole("button", { name: /Resend in 0:\d\d/ })).toBeDisabled();
});

test("step 05 · c-terms · agree-to-all toggle with required and optional items", async ({ page }) => {
  await openApp(page, "/terms");
  await expect(page.getByRole("heading", { name: "Agreements" })).toBeVisible();
  const all = page.getByRole("checkbox", { name: "Agree to all" });
  await all.check();
  await expect(page.getByRole("checkbox", { name: "[Required] Terms of use" })).toBeChecked();
  await expect(page.getByRole("checkbox", { name: "[Optional] Marketing email" })).toBeChecked();
});

test("step 06 · c-quiz-1 · style survey 1 picks styles in a 2-column grid with Skip", async ({ page }) => {
  await openApp(page, "/style-quiz/style");
  await expect(page.getByRole("heading", { name: "Pick styles you like" })).toBeVisible();
  await expect(page.getByText("Choose 2 or more.")).toBeVisible();
  await page.getByRole("checkbox", { name: "Minimal" }).click();
  await expect(page.getByRole("button", { name: "Skip" })).toBeVisible();
});

test("step 07 · c-quiz-2 · style survey 2 picks category", async ({ page }) => {
  await openApp(page, "/style-quiz/category");
  await expect(page.getByRole("heading", { name: "What do you shop for?" })).toBeVisible();
  await expect(page.getByRole("button", { name: "Skip" })).toBeVisible();
});

test("step 08 · c-quiz-3 · style survey 3 picks usual size", async ({ page }) => {
  await openApp(page, "/style-quiz/size");
  await expect(page.getByRole("heading", { name: "Your usual size" })).toBeVisible();
  await expect(page.getByRole("button", { name: "Skip" })).toBeVisible();
});

test("step 09 · c-quiz-4 · style survey 4 picks budget", async ({ page }) => {
  await openApp(page, "/style-quiz/budget");
  await expect(page.getByRole("heading", { name: "Budget per item" })).toBeVisible();
  await expect(page.getByRole("button", { name: "Skip" })).toBeVisible();
});

test("step 10 · c-quiz-done · survey complete shows first-purchase coupon", async ({ page }) => {
  await openApp(page, "/style-quiz/done?issued=1");
  await expect(page.getByRole("heading", { name: "Your feed is ready" })).toBeVisible();
  await expect(page.getByText("WELCOME", { exact: true })).toBeVisible();
  await expect(page.getByRole("button", { name: "Start shopping" })).toBeVisible();
});

// fixme: post-signup return to the original product and guest-cart merge toast not on main.
test.fixme("step 11 · c-home-back · after signup returns to product and shows cart merge toast", async ({ page }) => {
  await openApp(page, PRODUCT_PATH);
  await expect(page.getByRole("heading", { name: /Linen shirt/i })).toBeVisible();
  await expect(page.getByRole("status").getByText("2 items from before are in your cart.")).toBeVisible();
});

// fixme: not on main: getByRole('dialog').getByRole('group', { name: 'Color' }) missing in the customer build
test.fixme("step 12 · c-option · add to cart opens option selection sheet with sold-out colours disabled", async ({ page }) => {
  await openApp(page, PRODUCT_PATH);
  await page.getByRole("button", { name: "Add to cart" }).click();
  const sheet = page.getByRole("dialog");
  await expect(sheet.getByRole("group", { name: "Color" })).toBeVisible();
  await expect(sheet.getByRole("button", { name: /Ivory.*Sold out/ })).toBeDisabled();
});

// fixme: not on main: getByRole('radio', { name: /Overseas card/ }) missing in the customer build
test.fixme("step 13 · c-checkout · overseas card is selected first with KRW charge notice", async ({ page }) => {
  await openSignedIn(page, CHECKOUT_PATH);
  await expect(page.getByRole("radio", { name: /Overseas card/ })).toBeChecked();
  await expect(page.getByText("No Korean ID needed")).toBeVisible();
});

// fixme: overseas card 3DS payment window is rendered by the PG (cross-origin); no in-app screen to assert.
test.fixme("step 14 · c-pay-3ds · overseas card payment window shows 3DS notice above the PG form", async ({ page }) => {
  await openSignedIn(page, CHECKOUT_PATH);
  await page.getByRole("button", { name: /^Pay ₩[0-9,]+$/ }).click();
  await expect(page.getByText("3DS verification")).toBeVisible();
});

// fixme: not on main: getByRole('heading', { name: 'Order placed' }) missing in the customer build
test.fixme("step 15 · c-order-done · payment complete shows amount and ship-by date", async ({ page }) => {
  await openSignedIn(page, CHECKOUT_SUCCESS_PATH);
  await expect(page.getByRole("heading", { name: "Order placed" })).toBeVisible();
  await expect(page.getByText(/Ships by/)).toBeVisible();
  await expect(page.getByText(/Receipt sent to/)).toBeVisible();
});

// fixme: notification permission request right after first order is not wired on main.
test.fixme("step 16 · c-push-permission · order alerts primer then system permission prompt", async ({ page }) => {
  await openSignedIn(page, CHECKOUT_SUCCESS_PATH);
  await page.getByRole("button", { name: "Turn on order alerts" }).click();
  await expect(page.getByRole("dialog", { name: /Would Like to Send You Notifications/ })).toBeVisible();
});

// fixme: mobile-web add-to-home-screen guidance sheet not on main.
test.fixme("step 17 · c-pwa-a2hs · mobile web shows add-to-home-screen guidance after first order", async ({ page }) => {
  await openSignedIn(page, CHECKOUT_SUCCESS_PATH);
  await expect(page.getByRole("dialog", { name: "Add Kovil to Home Screen" })).toBeVisible();
});
