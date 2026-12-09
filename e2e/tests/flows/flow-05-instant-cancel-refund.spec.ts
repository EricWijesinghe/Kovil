import { expect, test } from "@playwright/test";
import { FLOW_USE, fixme, openDemo } from "./flow-helpers";

// Flow 5 (docs/design flows.csv, "Instant cancel and overseas card refund notice"). Prototype screens c-orders, c-order-paid,
// c-cancel-sheet, c-cancel-done, c-refund-missing. Copy is the English prototype / en.json copy.

test.use(FLOW_USE);

test.describe("Flow 5: instant cancel and overseas card refund notice", () => {
  // fixme: not on main: getByRole('button', { name: /O-2612001/i }) missing in demo export
  test.fixme("step 1 order history lists the buyer's orders", async ({ page }) => {
    await openDemo(page, "/orders");
    await expect(page.getByRole("button", { name: /O-2612001/i })).toBeVisible();
    await expect(page.getByRole("button", { name: /O-2612002/i })).toBeVisible();
  });

  test.fixme(
    "step 1 status filter chips: All · Paid · Preparing · Shipped · Delivered · Cancelled",
    fixme("/orders resolves to the seller orders screen in the demo export, not the buyer order list"),
    async ({ page }) => {
      await openDemo(page, "/orders");
      for (const chip of ["All", "Paid", "Preparing", "Shipped", "Delivered", "Cancelled"]) {
        await expect(page.getByRole("button", { name: chip, exact: true })).toBeVisible();
      }
    },
  );

  test("step 2 order detail · Paid shows Cancel order before the seller confirms", async ({ page }) => {
    // o-2612002 is PAID with its seller still PREPARING, so the instant cancel is open (o-2612001 has shipped).
    await openDemo(page, "/orders/o-2612002");
    await expect(page.getByRole("button", { name: "Cancel order", exact: true })).toBeVisible();
  });

  test("step 3 instant cancel confirmation sheet shows the refund amount and reason picker", async ({ page }) => {
    await openDemo(page, "/orders/o-2612002");
    await page.getByRole("button", { name: "Cancel order", exact: true }).click();
    await expect(page.getByText(/Refund to your card/)).toBeVisible();
    await expect(page.getByText("Changed my mind", { exact: true })).toBeVisible();
  });

  test.fixme(
    "step 4 cancel complete shows overseas card refund notice (3–10 business days, approval number)",
    fixme("no post-cancel refund notice screen; cancel API is not served by the demo export"),
    async ({ page }) => {
      await openDemo(page, "/orders/o-2612001");
      await expect(page.getByText(/3.{1,2}10 business days/)).toBeVisible();
    },
  );

  test.fixme(
    "step 5 refund not showing: approval number and cancellation certificate, Request help from Kovil after 10 business days",
    fixme("third-stage refund notice and Request help from Kovil button are not built"),
    async ({ page }) => {
      await openDemo(page, "/orders/o-2612001");
      await expect(page.getByRole("button", { name: "Request help from Kovil" })).toBeVisible();
    },
  );
});
