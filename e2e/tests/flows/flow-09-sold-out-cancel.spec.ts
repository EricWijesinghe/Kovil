import { test } from "@playwright/test";

// Flow 9 · Sold-out cancel → immediate refund (seller → buyer). Source: proto-flows.en.md, steps 1-4.
// Steps are fixme where not in demo export on main (seller center and the consumer
// order screens live in the Expo app apps/customer, which only Maestro drives).
// Route paths and copy inside fixme bodies are placeholders: confirm them when the screen lands.

test.describe("flow 9: sold-out cancel and immediate refund", () => {
  test("step 1 · Seller center order list · Order confirmation", async ({ page }) => {
    test.fixme(true, "Seller center is in Expo apps/customer (seller tabs); not in demo export yet");
    await page.goto("/seller/orders");
    await page.getByRole("heading", { name: "Orders" }).waitFor();
    await page.getByRole("row").filter({ hasText: "Confirm order" }).first().getByRole("button", { name: "Confirm order" }).click();
  });

  test("step 2 · Seller sold-out cancel", async ({ page }) => {
    test.fixme(true, "Seller sold-out panel lives in Expo apps/customer (Maestro only); no web target");
    await page.getByRole("button", { name: "Sold-out cancel" }).click();
    await page.getByRole("button", { name: "Out of stock" }).click();
    await page.getByRole("button", { name: "Cancel as sold out" }).click();
    await page.getByText("recorded in your sold-out rate").waitFor();
  });

  test("step 3 · Notification inbox", async ({ page }) => {
    test.fixme(true, "Inbox is Expo apps/customer/(shop)/inbox.tsx only; no web or console target");
    await page.goto("/en/notifications");
    await page.getByRole("heading", { name: "Notifications" }).waitFor();
  });

  test("step 4 · Sold-out cancel · Immediate refund (buyer order detail)", async ({ page }) => {
    test.fixme(true, "Expo orders/[id].tsx has no sold-out cancel or immediate refund card");
    await page.goto("/en/orders");
    await page.getByRole("link", { name: /Order/ }).first().click();
    await page.getByText("Sold-out cancel").waitFor();
    await page.getByText("Refunded immediately").waitFor();
    await page.getByRole("link", { name: "Similar products" }).waitFor();
  });
});
