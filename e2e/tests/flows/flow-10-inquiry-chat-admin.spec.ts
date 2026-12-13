import { expect, test, type Route } from "@playwright/test";
import { CONSOLE_URL } from "./flow-helpers";

// Flow 10 · Inquiry chat → 24 hours no reply → admin. Source: proto-flows.en.md, steps 1-7.
// Route paths and copy inside fixme bodies are placeholders: confirm them when the screen lands.

// Console calls the API on its own origin; mocked responses echo CORS headers (same as flow-13).
const cors = (route: Route, status: number, json: unknown) =>
  route.fulfill({
    status,
    json,
    headers: {
      "access-control-allow-origin": route.request().headers().origin ?? "*",
      "access-control-allow-credentials": "true",
      "access-control-allow-headers": "content-type",
      "access-control-allow-methods": "GET, POST, OPTIONS",
    },
  });

test.describe("flow 10: inquiry chat, 24h no reply, admin escalation", () => {
  test("step 1 · Product detail · Details with Ask entry point", async ({ page }) => {
    test.fixme(true, "Web product page has no Details tab or Ask-seller entry point yet");
    await page.goto("/en/products/sample-product");
    await page.getByRole("tab", { name: "Details" }).click();
    await page.getByRole("button", { name: "Ask seller" }).click();
  });

  test("step 2 · Inquiry chat room (translated), product card pinned", async ({ page }) => {
    test.fixme(true, "Buyer chat room is in apps/customer ( qna/inbox); not covered by these flows yet");
    await page.getByRole("region", { name: "Product" }).waitFor();
    await page.getByRole("button", { name: "Show original" }).first().waitFor();
  });

  test("step 3 · View original message", async ({ page }) => {
    test.fixme(true, "Buyer chat original-message toggle is in apps/customer; not covered by these flows yet");
    await page.getByRole("button", { name: "Show original" }).first().click();
    await page.getByText("Original").first().waitFor();
  });

  test("step 4 · Seller inquiry chat (reply in Korean, buyer text translated)", async ({ page }) => {
    test.fixme(true, "Seller center chat is in apps/customer ( seller tabs); not covered by these flows yet");
    await page.getByRole("textbox", { name: "Reply" }).fill("Thank you for your question");
    await page.getByRole("button", { name: "Send" }).click();
  });

  test("step 5 · Seller no response for 24 hours · top banner", async ({ page }) => {
    test.fixme(true, "No 24-hour no-reply handoff banner exists on any surface on origin/main");
    await page.getByRole("status").filter({ hasText: "Admin CS has taken over this chat" }).waitFor();
  });

  test("step 7 · Admin: help-request claim mediation · forced refund", async ({ page }) => {
    test.fixme(true, "Console has no claim mediation or forced-refund screen (Returns is read-only)");
    await page.goto("/returns");
    await page.getByRole("heading", { name: "Claim mediation" }).waitFor();
    await page.getByRole("button", { name: "Force refund" }).waitFor();
  });
});

test.describe("flow 10 · step 6: admin overdue seller chats", () => {
  test.use({ baseURL: CONSOLE_URL });

  test("step 6 · Admin: seller unresponsive chats (overdue)", async ({ page }) => {
    // Overdue seller-chat list is the console "Chat escalations" screen (/chat/escalations); the API is mocked.
    await page.route("**/v1/admin/me", (route) =>
      cors(route, 200, { id: "staff-1", displayName: "Ops", roles: ["STAFF"], mfaEnrolled: true }),
    );
    await page.route("**/v1/me/permissions", (route) =>
      cors(route, 200, { permissions: ["chat:escalation:read"] }),
    );
    await page.route("**/v1/admin/chat/escalations", (route) =>
      cors(route, 200, [
        {
          threadId: "6f1c2a9e-0000-4000-8000-000000000001",
          buyerId: 101,
          sellerId: 202,
          replyDueAt: "2026-12-08T09:00:00Z",
          delayedAt: "2026-12-08T09:00:00Z",
          lastMessageAt: "2026-12-07T09:00:00Z",
        },
      ]),
    );
    await page.addInitScript(() => localStorage.setItem("kovil.locale.v1", "en"));
    await page.goto("/chat/escalations");
    await expect(page.getByRole("heading", { name: "Chat escalations" })).toBeVisible({ timeout: 15_000 });
    // A-15 table: one row per overdue chat with the overdue time and a join-chat action.
    await expect(page.getByRole("columnheader", { name: "Overdue" })).toBeVisible();
    await expect(page.getByRole("link", { name: "Join chat" }).first()).toBeVisible();
  });
});
