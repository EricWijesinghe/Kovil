# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: flows\flow-10-inquiry-chat-admin.spec.ts >> flow 10 · step 6: admin overdue seller chats >> step 6 · Admin: seller unresponsive chats (overdue)
- Location: tests\flows\flow-10-inquiry-chat-admin.spec.ts:62:3

# Error details

```
Error: page.goto: net::ERR_CONNECTION_REFUSED at http://localhost:4173/chat/escalations
Call log:
  - navigating to "http://localhost:4173/chat/escalations", waiting until "load"

```

# Test source

```ts
  1  | import { expect, test, type Route } from "@playwright/test";
  2  | import { CONSOLE_URL } from "./flow-helpers";
  3  | 
  4  | // Flow 10 · Inquiry chat → 24 hours no reply → admin. Source: proto-flows.en.md, steps 1-7.
  5  | // Route paths and copy inside fixme bodies are placeholders: confirm them when the screen lands.
  6  | 
  7  | // Console calls the API on its own origin; mocked responses echo CORS headers (same as flow-13).
  8  | const cors = (route: Route, status: number, json: unknown) =>
  9  |   route.fulfill({
  10 |     status,
  11 |     json,
  12 |     headers: {
  13 |       "access-control-allow-origin": route.request().headers().origin ?? "*",
  14 |       "access-control-allow-credentials": "true",
  15 |       "access-control-allow-headers": "content-type",
  16 |       "access-control-allow-methods": "GET, POST, OPTIONS",
  17 |     },
  18 |   });
  19 | 
  20 | test.describe("flow 10: inquiry chat, 24h no reply, admin escalation", () => {
  21 |   test("step 1 · Product detail · Details with Ask entry point", async ({ page }) => {
  22 |     test.fixme(true, "Web product page has no Details tab or Ask-seller entry point yet");
  23 |     await page.goto("/en/products/sample-product");
  24 |     await page.getByRole("tab", { name: "Details" }).click();
  25 |     await page.getByRole("button", { name: "Ask seller" }).click();
  26 |   });
  27 | 
  28 |   test("step 2 · Inquiry chat room (translated), product card pinned", async ({ page }) => {
  29 |     test.fixme(true, "Buyer chat room is in apps/customer ( qna/inbox); not in demo export yet");
  30 |     await page.getByRole("region", { name: "Product" }).waitFor();
  31 |     await page.getByRole("button", { name: "Show original" }).first().waitFor();
  32 |   });
  33 | 
  34 |   test("step 3 · View original message", async ({ page }) => {
  35 |     test.fixme(true, "Buyer chat original-message toggle is in apps/customer; not in demo export yet");
  36 |     await page.getByRole("button", { name: "Show original" }).first().click();
  37 |     await page.getByText("Original").first().waitFor();
  38 |   });
  39 | 
  40 |   test("step 4 · Seller inquiry chat (reply in Korean, buyer text translated)", async ({ page }) => {
  41 |     test.fixme(true, "Seller center chat is in apps/customer ( seller tabs); not in demo export yet");
  42 |     await page.getByRole("textbox", { name: "Reply" }).fill("Thank you for your question");
  43 |     await page.getByRole("button", { name: "Send" }).click();
  44 |   });
  45 | 
  46 |   test("step 5 · Seller no response for 24 hours · top banner", async ({ page }) => {
  47 |     test.fixme(true, "No 24-hour no-reply handoff banner exists on any surface on origin/main");
  48 |     await page.getByRole("status").filter({ hasText: "Admin CS has taken over this chat" }).waitFor();
  49 |   });
  50 | 
  51 |   test("step 7 · Admin: help-request claim mediation · forced refund", async ({ page }) => {
  52 |     test.fixme(true, "Console has no claim mediation or forced-refund screen (Returns is read-only)");
  53 |     await page.goto("/returns");
  54 |     await page.getByRole("heading", { name: "Claim mediation" }).waitFor();
  55 |     await page.getByRole("button", { name: "Force refund" }).waitFor();
  56 |   });
  57 | });
  58 | 
  59 | test.describe("flow 10 · step 6: admin overdue seller chats", () => {
  60 |   test.use({ baseURL: CONSOLE_URL });
  61 | 
  62 |   test("step 6 · Admin: seller unresponsive chats (overdue)", async ({ page }) => {
  63 |     // Overdue seller-chat list is the console "Chat escalations" screen (/chat/escalations); the API is mocked.
  64 |     await page.route("**/v1/admin/me", (route) =>
  65 |       cors(route, 200, { id: "staff-1", email: "ops@kovil.example", role: "STAFF" }),
  66 |     );
  67 |     await page.route("**/v1/me/permissions", (route) =>
  68 |       cors(route, 200, { permissions: ["chat:escalation:read"] }),
  69 |     );
  70 |     await page.route("**/v1/admin/chat/escalations", (route) =>
  71 |       cors(route, 200, [
  72 |         {
  73 |           threadId: "6f1c2a9e-0000-4000-8000-000000000001",
  74 |           buyerId: 101,
  75 |           sellerId: 202,
  76 |           replyDueAt: "2026-12-08T09:00:00Z",
  77 |           delayedAt: "2026-12-08T09:00:00Z",
  78 |           lastMessageAt: "2026-12-07T09:00:00Z",
  79 |         },
  80 |       ]),
  81 |     );
> 82 |     await page.goto("/chat/escalations");
     |                ^ Error: page.goto: net::ERR_CONNECTION_REFUSED at http://localhost:4173/chat/escalations
  83 |     await expect(page.getByRole("heading", { name: "Chat escalations" })).toBeVisible({ timeout: 15_000 });
  84 |     await expect(page.getByText("Escalated", { exact: true }).first()).toBeVisible();
  85 |   });
  86 | });
  87 | 
```