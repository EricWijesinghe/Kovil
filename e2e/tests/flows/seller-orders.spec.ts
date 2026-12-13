import { expect, test } from "@playwright/test";
import { fixture, mockApi } from "../fixtures/api";
import { FLOW_USE, openSignedIn, sellerLanguage, sessionAs } from "./flow-helpers";

// Seller order handling: mark preparing, then ship with tracking. fixtures/api/v1/seller/orders holds one
// PREPARING and one PAID order; the screen reloads the list after each action, so each step swaps in the next list.

test.use(FLOW_USE);

// Seller copy below is English; seller mode is Korean by default.
test.beforeEach(({ page }) => sellerLanguage(page, "en"));

const SELLER = sessionAs(["CUSTOMER", "SELLER"]);
type SellerOrder = { status: string; shipment: unknown };

function listWithLast(status: string, shipment: unknown = null) {
  const list = fixture("GET /v1/seller/orders");
  const body = list.body as { items: SellerOrder[] };
  body.items = body.items.map((o, i) => (i === body.items.length - 1 ? { ...o, status, shipment } : o));
  return { ...SELLER, "GET /v1/seller/orders": list };
}

test("seller marks a paid order preparing, then ships it with carrier and tracking number", async ({ page }) => {
  await openSignedIn(page, "/seller/orders", SELLER);
  await expect(page.getByText("Orders to ship", { exact: true })).toBeVisible();

  await mockApi(page, listWithLast("PREPARING"));
  const preparing = page.waitForRequest((r) => r.method() === "POST" && r.url().endsWith("/preparing"));
  await page.getByRole("button", { name: "Mark preparing" }).click();
  await preparing;
  const shipButtons = page.getByRole("button", { name: "Mark shipped" });
  await expect(shipButtons).toHaveCount(2);

  const shipment = { carrierCode: "cj_logistics", trackingNo: "6100-1234-5678" };
  await mockApi(page, listWithLast("SHIPPED", { ...shipment, shippedAt: "2026-12-10T09:00:00+09:00" }));
  await page.getByLabel("Carrier code (e.g. cj_logistics)").last().fill(shipment.carrierCode);
  await page.getByLabel("Tracking number").last().fill(shipment.trackingNo);
  const shipped = page.waitForRequest((r) => r.method() === "POST" && r.url().endsWith("/shipment"));
  await shipButtons.last().click();
  expect((await shipped).postDataJSON()).toEqual(shipment);
  await expect(shipButtons).toHaveCount(1);
});

test("seller shipping rejects an invalid carrier code and tracking number", async ({ page }) => {
  await openSignedIn(page, "/seller/orders", SELLER);
  await page.getByRole("button", { name: "Mark shipped" }).first().click();
  await expect(page.getByText("Use 2–32 lowercase letters, digits or underscores.").first()).toBeVisible();
  await expect(page.getByText("Use 4–40 letters, digits or hyphens.").first()).toBeVisible();
});
