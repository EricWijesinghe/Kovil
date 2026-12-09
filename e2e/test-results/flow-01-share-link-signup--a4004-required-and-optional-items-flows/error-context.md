# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: flows\flow-01-share-link-signup-first-purchase.spec.ts >> step 05 · c-terms · agree-to-all toggle with required and optional items
- Location: tests\flows\flow-01-share-link-signup-first-purchase.spec.ts:54:1

# Error details

```
Error: locator.check: Clicking the checkbox did not change its state
Call log:
  - waiting for getByRole('checkbox', { name: 'Agree to all' })
    - locator resolved to <div tabindex="0" role="checkbox" aria-label="Agree to all" class="css-g5y9jx r-1loqt21 r-1otgn73">…</div>
  - attempting click action
    - waiting for element to be visible, enabled and stable
    - element is visible, enabled and stable
    - scrolling into view if needed
    - done scrolling
    - performing click action
    - click action done
    - waiting for scheduled navigations to finish
    - navigations have finished

```

# Page snapshot

```yaml
- generic [ref=e15]:
  - heading "Agreements" [level=1] [ref=e16]
  - checkbox "Agree to all" [active] [ref=e17] [cursor=pointer]:
    - generic [ref=e18]: 
  - generic [ref=e20]:
    - checkbox "[Required] Terms of use" [ref=e21] [cursor=pointer]:
      - generic [ref=e22]: 
    - checkbox "[Required] Privacy policy" [ref=e24] [cursor=pointer]:
      - generic [ref=e25]: 
    - checkbox "[Optional] Marketing email" [ref=e27] [cursor=pointer]:
      - generic [ref=e28]: 
  - generic [ref=e30]: Agree to the required items to continue.
  - button "Continue" [ref=e31] [cursor=pointer]
```

# Test source

```ts
  1   | import { expect, test } from "@playwright/test";
  2   | import {
  3   |   CHECKOUT_PATH,
  4   |   CHECKOUT_SUCCESS_PATH,
  5   |   FLOW_USE,
  6   |   PRODUCT_PATH,
  7   |   SIGN_UP_PATH,
  8   |   openDemo,
  9   | } from "./flow-helpers";
  10  | 
  11  | // Flow 1 · Arrive via link, sign up, first purchase (prototype flows.csv, 17 steps).
  12  | // Steps tagged fixme have no screen on origin/main yet; bodies are written so they can be enabled as screens land.
  13  | 
  14  | test.use(FLOW_USE);
  15  | 
  16  | // fixme: "Open in app" bar (PWA install banner) has no component on main.
  17  | test.fixme("step 01 · c-pwa-product · shared link opens product in mobile web with Open in app bar", async ({ page }) => {
  18  |   await openDemo(page, PRODUCT_PATH);
  19  |   const bar = page.getByRole("region", { name: "Open in app" });
  20  |   await expect(bar).toBeVisible();
  21  |   await bar.getByRole("button", { name: "Close" }).click();
  22  |   await expect(bar).toBeHidden();
  23  |   await page.reload();
  24  |   await expect(bar).toBeHidden();
  25  | });
  26  | 
  27  | // fixme: guest login bottom sheet (c-login-sheet) does not exist on main; guests hit /sign-in directly.
  28  | test.fixme("step 02 · c-login-sheet · guest tapping Buy now gets a login sheet", async ({ page }) => {
  29  |   await openDemo(page, PRODUCT_PATH);
  30  |   await page.getByRole("button", { name: "Buy now" }).click();
  31  |   const sheet = page.getByRole("dialog", { name: "Log in to continue" });
  32  |   await expect(sheet).toBeVisible();
  33  |   await expect(sheet.getByRole("button", { name: "Continue with email" })).toBeVisible();
  34  | });
  35  | 
  36  | // fixme: not on main: getByRole('heading', { name: 'Sign up with email' }) missing in demo export
  37  | test.fixme("step 03 · c-email-signup · email, then two password fields with live rule checks", async ({ page }) => {
  38  |   await openDemo(page, SIGN_UP_PATH);
  39  |   await expect(page.getByRole("heading", { name: "Sign up with email" })).toBeVisible();
  40  |   await page.getByLabel("Email").fill("mia.tran@gmail.com");
  41  |   const password = page.getByLabel("Password", { exact: true });
  42  |   await password.fill("demo-only-password");
  43  |   await expect(page.getByLabel("Confirm password")).toBeVisible();
  44  |   await expect(page.getByText("8+ characters")).toBeVisible();
  45  | });
  46  | 
  47  | test("step 04 · c-email-inbox · verification email notice with resend timer", async ({ page }) => {
  48  |   await openDemo(page, "/verify-email");
  49  |   await expect(page.getByRole("heading", { name: "Verify email" })).toBeVisible();
  50  |   await expect(page.getByText("Check your inbox")).toBeVisible();
  51  |   await expect(page.getByRole("button", { name: /Resend in 0:\d\d/ })).toBeDisabled();
  52  | });
  53  | 
  54  | test("step 05 · c-terms · agree-to-all toggle with required and optional items", async ({ page }) => {
  55  |   await openDemo(page, "/terms");
  56  |   await expect(page.getByRole("heading", { name: "Agreements" })).toBeVisible();
  57  |   const all = page.getByRole("checkbox", { name: "Agree to all" });
> 58  |   await all.check();
      |             ^ Error: locator.check: Clicking the checkbox did not change its state
  59  |   await expect(page.getByRole("checkbox", { name: "[Required] Terms of use" })).toBeChecked();
  60  |   await expect(page.getByRole("checkbox", { name: "[Optional] Marketing email" })).toBeChecked();
  61  | });
  62  | 
  63  | test("step 06 · c-quiz-1 · style survey 1 picks styles in a 2-column grid with Skip", async ({ page }) => {
  64  |   await openDemo(page, "/style-quiz/style");
  65  |   await expect(page.getByRole("heading", { name: "Pick styles you like" })).toBeVisible();
  66  |   await expect(page.getByText("Choose 2 or more.")).toBeVisible();
  67  |   await page.getByRole("checkbox", { name: "Minimal" }).click();
  68  |   await expect(page.getByRole("button", { name: "Skip" })).toBeVisible();
  69  | });
  70  | 
  71  | test("step 07 · c-quiz-2 · style survey 2 picks category", async ({ page }) => {
  72  |   await openDemo(page, "/style-quiz/category");
  73  |   await expect(page.getByRole("heading", { name: "What do you shop for?" })).toBeVisible();
  74  |   await expect(page.getByRole("button", { name: "Skip" })).toBeVisible();
  75  | });
  76  | 
  77  | test("step 08 · c-quiz-3 · style survey 3 picks usual size", async ({ page }) => {
  78  |   await openDemo(page, "/style-quiz/size");
  79  |   await expect(page.getByRole("heading", { name: "Your usual size" })).toBeVisible();
  80  |   await expect(page.getByRole("button", { name: "Skip" })).toBeVisible();
  81  | });
  82  | 
  83  | test("step 09 · c-quiz-4 · style survey 4 picks budget", async ({ page }) => {
  84  |   await openDemo(page, "/style-quiz/budget");
  85  |   await expect(page.getByRole("heading", { name: "Budget per item" })).toBeVisible();
  86  |   await expect(page.getByRole("button", { name: "Skip" })).toBeVisible();
  87  | });
  88  | 
  89  | test("step 10 · c-quiz-done · survey complete shows first-purchase coupon", async ({ page }) => {
  90  |   await openDemo(page, "/style-quiz/done?issued=1");
  91  |   await expect(page.getByRole("heading", { name: "Your feed is ready" })).toBeVisible();
  92  |   await expect(page.getByText("WELCOME")).toBeVisible();
  93  |   await expect(page.getByRole("button", { name: "Start shopping" })).toBeVisible();
  94  | });
  95  | 
  96  | // fixme: post-signup return to the original product and guest-cart merge toast not on main.
  97  | test.fixme("step 11 · c-home-back · after signup returns to product and shows cart merge toast", async ({ page }) => {
  98  |   await openDemo(page, PRODUCT_PATH);
  99  |   await expect(page.getByRole("heading", { name: /Linen shirt/i })).toBeVisible();
  100 |   await expect(page.getByRole("status").getByText("2 items from before are in your cart.")).toBeVisible();
  101 | });
  102 | 
  103 | // fixme: not on main: getByRole('dialog').getByRole('group', { name: 'Color' }) missing in demo export
  104 | test.fixme("step 12 · c-option · add to cart opens option selection sheet with sold-out colours disabled", async ({ page }) => {
  105 |   await openDemo(page, PRODUCT_PATH);
  106 |   await page.getByRole("button", { name: "Add to cart" }).click();
  107 |   const sheet = page.getByRole("dialog");
  108 |   await expect(sheet.getByRole("group", { name: "Color" })).toBeVisible();
  109 |   await expect(sheet.getByRole("button", { name: /Ivory.*Sold out/ })).toBeDisabled();
  110 | });
  111 | 
  112 | // fixme: not on main: getByRole('radio', { name: /Overseas card/ }) missing in demo export
  113 | test.fixme("step 13 · c-checkout · overseas card is selected first with KRW charge notice", async ({ page }) => {
  114 |   await openDemo(page, CHECKOUT_PATH);
  115 |   await expect(page.getByRole("radio", { name: /Overseas card/ })).toBeChecked();
  116 |   await expect(page.getByText("No Korean ID needed")).toBeVisible();
  117 | });
  118 | 
  119 | // fixme: overseas card 3DS payment window is rendered by the PG (cross-origin); no in-app screen to assert.
  120 | test.fixme("step 14 · c-pay-3ds · overseas card payment window shows 3DS notice above the PG form", async ({ page }) => {
  121 |   await openDemo(page, CHECKOUT_PATH);
  122 |   await page.getByRole("button", { name: "Pay now" }).click();
  123 |   await expect(page.getByText("3DS verification")).toBeVisible();
  124 | });
  125 | 
  126 | // fixme: not on main: getByRole('heading', { name: 'Order placed' }) missing in demo export
  127 | test.fixme("step 15 · c-order-done · payment complete shows amount and ship-by date", async ({ page }) => {
  128 |   await openDemo(page, CHECKOUT_SUCCESS_PATH);
  129 |   await expect(page.getByRole("heading", { name: "Order placed" })).toBeVisible();
  130 |   await expect(page.getByText(/Ships by/)).toBeVisible();
  131 |   await expect(page.getByText(/Receipt sent to/)).toBeVisible();
  132 | });
  133 | 
  134 | // fixme: notification permission request right after first order is not wired on main.
  135 | test.fixme("step 16 · c-push-permission · order alerts primer then system permission prompt", async ({ page }) => {
  136 |   await openDemo(page, CHECKOUT_SUCCESS_PATH);
  137 |   await page.getByRole("button", { name: "Turn on order alerts" }).click();
  138 |   await expect(page.getByRole("dialog", { name: /Would Like to Send You Notifications/ })).toBeVisible();
  139 | });
  140 | 
  141 | // fixme: mobile-web add-to-home-screen guidance sheet not on main.
  142 | test.fixme("step 17 · c-pwa-a2hs · mobile web shows add-to-home-screen guidance after first order", async ({ page }) => {
  143 |   await openDemo(page, CHECKOUT_SUCCESS_PATH);
  144 |   await expect(page.getByRole("dialog", { name: "Add Kovil to Home Screen" })).toBeVisible();
  145 | });
  146 | 
```