# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: flows\c2-checkout-resume-assembly.spec.ts >> c-checkout · single seller review keeps one block and the summary total
- Location: tests\flows\c2-checkout-resume-assembly.spec.ts:15:1

# Error details

```
Error: expect(locator).toBeVisible() failed

Locator: getByRole('heading', { name: 'Checkout' })
Expected: visible
Timeout: 5000ms
Error: element(s) not found

Call log:
  - Expect "toBeVisible" getByRole('heading', { name: 'Checkout' }) with timeout 5000ms
  - waiting for getByRole('heading', { name: 'Checkout' })

```

```yaml
- text: Checkout Delivery address
- radio "Min-ji Kim, 서울특별시 강남구 테헤란로 000 00층":
  - text: Min-ji Kim
  - img
  - text: 서울특별시 강남구 테헤란로 000 00층
- button "Add new address"
- radiogroup: Coupons No coupon
- region: Subtotal ₩166,900 Shipping Free Total ₩166,900
- button "Pay now" [disabled]
```

# Test source

```ts
  1  | import { expect, test } from "@playwright/test";
  2  | import { CHECKOUT_PATH, FLOW_USE, openDemo } from "./flow-helpers";
  3  | 
  4  | // C-44 / c-checkout-multi, c-checkout: multi-seller checkout assembled from per-seller blocks.
  5  | 
  6  | test.use(FLOW_USE);
  7  | 
  8  | test("c-checkout-multi · each seller group shows its identity and its own shipping line", async ({ page }) => {
  9  |   await openDemo(page, CHECKOUT_PATH);
  10 |   await expect(page.getByText(/Sold by/).first()).toBeVisible();
  11 |   await expect(page.getByText("Shipping").first()).toBeVisible();
  12 |   await expect(page.getByRole("button", { name: "Pay now" })).toBeVisible();
  13 | });
  14 | 
  15 | test("c-checkout · single seller review keeps one block and the summary total", async ({ page }) => {
  16 |   await openDemo(page, CHECKOUT_PATH);
> 17 |   await expect(page.getByRole("heading", { name: "Checkout" })).toBeVisible();
     |                                                                 ^ Error: expect(locator).toBeVisible() failed
  18 |   await expect(page.getByText("Total").first()).toBeVisible();
  19 | });
  20 | 
```