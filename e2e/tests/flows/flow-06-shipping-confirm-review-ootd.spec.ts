import { expect, test } from "@playwright/test";
import { FLOW_USE, ORDER_PATH, PRODUCT_ID, fixme, openSignedIn, orderAt } from "./flow-helpers";

// Flow 6 (flows.csv, "Shipping → purchase confirmation → review and OOTD points"). Prototype screens c-order-shipped,
// c-tracking, c-order-delivered, c-confirm-sheet, c-review-write, c-review-done, c-write-ootd, c-tag-picker, c-post-done, c-points.

test.use(FLOW_USE);

test.describe("Flow 6: shipping, purchase confirmation, review and OOTD points", () => {
  test("step 1 shipped order shows the carrier tracking number", async ({ page }) => {
    await openSignedIn(page, ORDER_PATH);
    // The order shipment and the shipments list may both show it.
    await expect(page.getByText("6100-0000-0000").first()).toBeVisible();
  });

  test("step 2 shipment tracking section opens from the shipped order", async ({ page }) => {
    await openSignedIn(page, ORDER_PATH);
    await expect(page.getByText("Delivery tracking", { exact: true })).toBeVisible();
  });

  test("step 3 delivered order offers Confirm purchase", async ({ page }) => {
    await openSignedIn(page, ORDER_PATH, orderAt("DELIVERED"));
    await expect(page.getByRole("button", { name: "Confirm purchase", exact: true })).toBeVisible();
  });

  // fixme: not on main: getByText('Confirm purchase?', { exact: true }) missing in the customer build
  test.fixme("step 4 confirm sheet warns that exchange and returns become hard after confirming", async ({ page }) => {
    await openSignedIn(page, ORDER_PATH, orderAt("DELIVERED"));
    await page.getByRole("button", { name: "Confirm purchase", exact: true }).click();
    await expect(page.getByText("Confirm purchase?", { exact: true })).toBeVisible();
    await expect(page.getByText("Confirm that you received this order.")).toBeVisible();
    // Dismiss without confirming; the purchase-confirmation call is not part of this step.
    await page.keyboard.press("Escape");
  });

  // fixme: not on main: getByText('Write a review', { exact: true }).first() missing in the customer build
  test.fixme("step 5 write review form with rating, fit and body fields", async ({ page }) => {
    await openSignedIn(page, `/review/${PRODUCT_ID}`);
    await expect(page.getByText("Write a review", { exact: true }).first()).toBeVisible();
    await expect(page.getByText("Your rating", { exact: true })).toBeVisible();
    await expect(page.getByText("How did it fit?", { exact: true })).toBeVisible();
    await expect(page.getByRole("button", { name: "Submit review", exact: true })).toBeVisible();
  });

  test.fixme(
    "step 6 review posted with points prompt for OOTD (1,000P)",
    fixme("post-submit review state and OOTD prompt are not built"),
    async ({ page }) => {
      await openSignedIn(page, `/review/${PRODUCT_ID}`);
      await expect(page.getByText(/1,000P/)).toBeVisible();
    },
  );

  test.fixme(
    "step 7 write OOTD with 1,000P shown at top",
    fixme("no OOTD / community route in apps/customer (prototype c-write-ootd)"),
    () => {
      // Prototype: c-write-ootd shows "Earn 1,000P" at the top.
    },
  );

  test.fixme(
    "step 8 choose product tags: confirmed-purchase products first",
    fixme("no OOTD tag picker exists (prototype c-tag-picker)"),
    () => {
      // Prototype: c-tag-picker lists confirmed-purchase products first; others tag via search only.
    },
  );

  test.fixme(
    "step 9 OOTD posted · +1,000P toast",
    fixme("OOTD posting is not built; depends on steps 7-8"),
    () => {
      // Prototype: c-post-done publishes after the banned-word check and shows a +1,000P toast.
    },
  );

  // fixme: not on main: getByText('Points', { exact: true }).first() missing in the customer build
  test.fixme("step 10 points page shows balance, expiring points and recent activity", async ({ page }) => {
    await openSignedIn(page, "/points");
    await expect(page.getByText("Points", { exact: true }).first()).toBeVisible();
    await expect(page.getByText("Available points", { exact: true })).toBeVisible();
    await expect(page.getByText("Recent activity", { exact: true })).toBeVisible();
  });
});
