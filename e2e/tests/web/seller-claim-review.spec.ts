import { expect, test } from "@playwright/test";

test.describe("seller claim review", () => {
  test("rejecting without a reason shows an error and keeps the claim open", async ({ page }) => {
    await page.goto("/en/returns");
    await expect(page.getByRole("heading", { name: "Return requests" })).toBeVisible();
    await page.getByRole("button", { name: "Reject" }).click();
    await expect(page.getByText("Enter a reason to continue.")).toBeVisible();
    await expect(page.getByRole("button", { name: "Approve" })).toBeVisible();
  });

  test("seller approves a claim and sees the awaiting-return message", async ({ page }) => {
    await page.goto("/en/returns");
    await expect(page.getByText("Claim summary")).toBeVisible();
    await expect(page.getByText("Size mismatch")).toBeVisible();
    await page.getByRole("button", { name: "Approve" }).click();
    await expect(page.getByText("Approved. Waiting for the buyer to ship the item back.")).toBeVisible();
    await expect(page.getByRole("button", { name: "Approve" })).toHaveCount(0);
    await expect(page.getByText("Prototype:")).toHaveCount(0);
  });
});
