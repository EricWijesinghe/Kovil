import { expect, test, type Page } from "@playwright/test";

// Seller claim review (S-27, S-28) on the customer demo export (EXPO_PUBLIC_DEMO=1).
// The seller screens live in apps/customer, not apps/web, so this runs in the opt-in visual project (VISUAL_QA=1).
const BASE = process.env.CUSTOMER_BASE_URL ?? "http://127.0.0.1:8081";

async function openSellerReturns(page: Page) {
  await page.goto(`${BASE}/dashboard`);
  await page.getByRole("button", { name: "Return requests" }).click();
}

test.describe("seller claim review", () => {
  test("rejecting without a reason shows an error and keeps the claim open", async ({ page }) => {
    await openSellerReturns(page);
    await expect(page.getByRole("heading", { name: "Return requests" })).toBeVisible();
    await page.getByRole("button", { name: "Reject" }).click();
    await expect(page.getByText("Enter a reason", { exact: true })).toBeVisible();
    await expect(page.getByRole("button", { name: "Approve" })).toBeVisible();
  });

  test("seller approves a claim and sees the awaiting-return message", async ({ page }) => {
    await openSellerReturns(page);
    await expect(page.getByText("Claim summary")).toBeVisible();
    await expect(page.getByText("Size mismatch")).toBeVisible();
    await page.getByRole("button", { name: "Approve" }).click();
    await expect(page.getByText("Approved. Waiting for the buyer to ship the item back.")).toBeVisible();
    await expect(page.getByRole("button", { name: "Approve" })).toHaveCount(0);
    await expect(page.getByText("Prototype:")).toHaveCount(0);
  });
});
