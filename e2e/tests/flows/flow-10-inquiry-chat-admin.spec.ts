import { test } from "@playwright/test";

// Flow 10 · Inquiry chat → 24 hours no reply → admin. Source: proto-flows.en.md, steps 1-7.
// Route paths and copy inside fixme bodies are placeholders: confirm them when the screen lands.

test.describe("flow 10: inquiry chat, 24h no reply, admin escalation", () => {
  test("step 1 · Product detail · Details with Ask entry point", async ({ page }) => {
    test.fixme(true, "Web product page has no Details tab or Ask-seller entry point yet");
    await page.goto("/en/products/sample-product");
    await page.getByRole("tab", { name: "Details" }).click();
    await page.getByRole("button", { name: "Ask seller" }).click();
  });

  test("step 2 · Inquiry chat room (translated), product card pinned", async ({ page }) => {
    test.fixme(true, "Buyer chat room is in apps/customer ( qna/inbox); not in demo export yet");
    await page.getByRole("region", { name: "Product" }).waitFor();
    await page.getByRole("button", { name: "Show original" }).first().waitFor();
  });

  test("step 3 · View original message", async ({ page }) => {
    test.fixme(true, "Buyer chat original-message toggle is in apps/customer; not in demo export yet");
    await page.getByRole("button", { name: "Show original" }).first().click();
    await page.getByText("Original").first().waitFor();
  });

  test("step 4 · Seller inquiry chat (reply in Korean, buyer text translated)", async ({ page }) => {
    test.fixme(true, "Seller center chat is in apps/customer ( seller tabs); not in demo export yet");
    await page.getByRole("textbox", { name: "Reply" }).fill("Thank you for your question");
    await page.getByRole("button", { name: "Send" }).click();
  });

  test("step 5 · Seller no response for 24 hours · top banner", async ({ page }) => {
    test.fixme(true, "No 24-hour no-reply handoff banner exists on any surface on origin/main");
    await page.getByRole("status").filter({ hasText: "Admin CS has taken over this chat" }).waitFor();
  });

  test("step 6 · Admin: seller unresponsive chats (overdue)", async ({ page }) => {
    test.fixme(true, "Console has no overdue seller-chat list; /support is the buyer ticket SLA queue");
    await page.goto("/support");
    await page.getByRole("heading", { name: "Seller unresponsive chats" }).waitFor();
    await page.getByRole("button", { name: "Join chat" }).first().waitFor();
  });

  test("step 7 · Admin: help-request claim mediation · forced refund", async ({ page }) => {
    test.fixme(true, "Console has no claim mediation or forced-refund screen (Returns is read-only)");
    await page.goto("/returns");
    await page.getByRole("heading", { name: "Claim mediation" }).waitFor();
    await page.getByRole("button", { name: "Force refund" }).waitFor();
  });
});
