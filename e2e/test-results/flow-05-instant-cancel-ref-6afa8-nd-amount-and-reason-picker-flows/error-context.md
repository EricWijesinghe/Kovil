# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: flows\flow-05-instant-cancel-refund.spec.ts >> Flow 5: instant cancel and overseas card refund notice >> step 3 instant cancel confirmation sheet shows the refund amount and reason picker
- Location: tests\flows\flow-05-instant-cancel-refund.spec.ts:34:3

# Error details

```
Error: expect(locator).toBeVisible() failed

Locator: getByText(/Refund to your card/)
Expected: visible
Timeout: 5000ms
Error: element(s) not found

Call log:
  - Expect "toBeVisible" getByText(/Refund to your card/) with timeout 5000ms
  - waiting for getByText(/Refund to your card/)

```

```yaml
- text: "O-2612002 Paid The seller is packing your order. Cancelling now needs the seller's approval. Preparing Double-Breasted Wool Coat · M / Black × 1 · ₩189,000 Not shipped yet Total: ₩189,000"
- button "Cancel order"
- button "claim.entryLabel"
- button "New ticket"
- button "Transaction statement"
- text: Delivery tracking Could not load tracking.
- button "Try again"
- dialog:
  - button "Close"
  - text: c2.cancel.title
  - button "c2.cancel.reason.CHANGE_OF_MIND"
  - button "c2.cancel.reason.WRONG_OPTION"
  - button "c2.cancel.reason.FOUND_BETTER_PRICE"
  - button "c2.cancel.reason.OTHER"
  - text: c2.cancel.refundLine
  - button "c2.cancel.keep"
  - button "Cancel order"
```

# Test source

```ts
  1  | import { expect, test } from "@playwright/test";
  2  | import { FLOW_USE, fixme, openDemo } from "./flow-helpers";
  3  | 
  4  | // Flow 5 (docs/design flows.csv, "Instant cancel and overseas card refund notice"). Prototype screens c-orders, c-order-paid,
  5  | // c-cancel-sheet, c-cancel-done, c-refund-missing. Copy is the English prototype / en.json copy.
  6  | 
  7  | test.use(FLOW_USE);
  8  | 
  9  | test.describe("Flow 5: instant cancel and overseas card refund notice", () => {
  10 |   // fixme: not on main: getByRole('button', { name: /O-2612001/i }) missing in demo export
  11 |   test.fixme("step 1 order history lists the buyer's orders", async ({ page }) => {
  12 |     await openDemo(page, "/orders");
  13 |     await expect(page.getByRole("button", { name: /O-2612001/i })).toBeVisible();
  14 |     await expect(page.getByRole("button", { name: /O-2612002/i })).toBeVisible();
  15 |   });
  16 | 
  17 |   test.fixme(
  18 |     "step 1 status filter chips: All · Paid · Preparing · Shipped · Delivered · Cancelled",
  19 |     fixme("orders list has no status filter chips on origin/main"),
  20 |     async ({ page }) => {
  21 |       await openDemo(page, "/orders");
  22 |       for (const chip of ["All", "Paid", "Preparing", "Shipped", "Delivered", "Cancelled"]) {
  23 |         await expect(page.getByRole("button", { name: chip, exact: true })).toBeVisible();
  24 |       }
  25 |     },
  26 |   );
  27 | 
  28 |   test("step 2 order detail · Paid shows Cancel order before the seller confirms", async ({ page }) => {
  29 |     // o-2612002 is PAID with its seller still PREPARING, so the instant cancel is open (o-2612001 has shipped).
  30 |     await openDemo(page, "/orders/o-2612002");
  31 |     await expect(page.getByRole("button", { name: "Cancel order", exact: true })).toBeVisible();
  32 |   });
  33 | 
  34 |   test("step 3 instant cancel confirmation sheet shows the refund amount and reason picker", async ({ page }) => {
  35 |     await openDemo(page, "/orders/o-2612002");
  36 |     await page.getByRole("button", { name: "Cancel order", exact: true }).click();
> 37 |     await expect(page.getByText(/Refund to your card/)).toBeVisible();
     |                                                         ^ Error: expect(locator).toBeVisible() failed
  38 |     await expect(page.getByText("Changed my mind", { exact: true })).toBeVisible();
  39 |   });
  40 | 
  41 |   test.fixme(
  42 |     "step 4 cancel complete shows overseas card refund notice (3–10 business days, approval number)",
  43 |     fixme("no post-cancel refund notice screen; cancel API is not served by the demo export"),
  44 |     async ({ page }) => {
  45 |       await openDemo(page, "/orders/o-2612001");
  46 |       await expect(page.getByText(/3.{1,2}10 business days/)).toBeVisible();
  47 |     },
  48 |   );
  49 | 
  50 |   test.fixme(
  51 |     "step 5 refund not showing: approval number and cancellation certificate, Request help from Kovil after 10 business days",
  52 |     fixme("third-stage refund notice and Request help from Kovil button are not built"),
  53 |     async ({ page }) => {
  54 |       await openDemo(page, "/orders/o-2612001");
  55 |       await expect(page.getByRole("button", { name: "Request help from Kovil" })).toBeVisible();
  56 |     },
  57 |   );
  58 | });
  59 | 
```