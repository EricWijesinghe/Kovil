import { expect, test, type Page } from "@playwright/test";
import { fixture, mockApi } from "../fixtures/api";
import { FLOW_USE, openSignedIn, sellerLanguage, sessionAs } from "../flows/flow-helpers";

// Seller claim review (S-27, S-28) on the customer web export, signed in as a seller; the claim comes from
// fixtures/api/v1/seller/returns. Seller screens live in apps/customer, so this runs in the visual project (VISUAL_QA=1).
test.use(FLOW_USE);

// Seller copy below is English; seller mode is Korean by default.
test.beforeEach(({ page }) => sellerLanguage(page, "en"));

const SELLER = sessionAs(["CUSTOMER", "SELLER"]);

async function openSellerReturns(page: Page) {
  await openSignedIn(page, "/seller/dashboard", SELLER);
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
    // The screen reloads the claims after a decision: serve the approved claim from then on.
    const approved = fixture("GET /v1/seller/returns");
    approved.body = (approved.body as { status: string }[]).map((claim) => ({ ...claim, status: "APPROVED" }));
    await mockApi(page, { ...SELLER, "GET /v1/seller/returns": approved });
    await page.getByRole("button", { name: "Approve" }).click();
    await expect(page.getByText("Approved. Waiting for the buyer to ship the item back.")).toBeVisible();
    await expect(page.getByRole("button", { name: "Approve" })).toHaveCount(0);
    await expect(page.getByText("Prototype:")).toHaveCount(0);
  });
});
