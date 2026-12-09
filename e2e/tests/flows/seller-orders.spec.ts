import { expect, test } from "@playwright/test";
import { FLOW_USE, openDemo } from "./flow-helpers";

// Seller order handling on the customer demo export (seller mode): mark preparing, then ship with tracking.
// Demo keeps seller progress in memory; the paid order is the last card in the seller list.

test.use(FLOW_USE);

test("seller marks a paid order preparing, then ships it with carrier and tracking number", async ({ page }) => {
  await openDemo(page, "/orders");
  await expect(page.getByText("Orders to ship", { exact: true })).toBeVisible();

  await page.getByRole("button", { name: "Mark preparing" }).click();
  const shipButtons = page.getByRole("button", { name: "Mark shipped" });
  await expect(shipButtons).toHaveCount(2);

  await page.getByLabel("Carrier code (e.g. cj_logistics)").last().fill("cj_logistics");
  await page.getByLabel("Tracking number").last().fill("6100-1234-5678");
  await shipButtons.last().click();
  await expect(shipButtons).toHaveCount(1);
});

test("seller shipping rejects an invalid carrier code and tracking number", async ({ page }) => {
  await openDemo(page, "/orders");
  await page.getByRole("button", { name: "Mark shipped" }).first().click();
  await expect(page.getByText("Use 2–32 lowercase letters, digits or underscores.").first()).toBeVisible();
  await expect(page.getByText("Use 4–40 letters, digits or hyphens.").first()).toBeVisible();
});
