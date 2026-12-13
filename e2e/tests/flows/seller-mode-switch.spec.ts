import { expect, test, type Page } from "@playwright/test";
import { fixture, mockApi, type ApiOverrides } from "../fixtures/api";
import { FLOW_USE, openSignedIn, sessionAs } from "./flow-helpers";

// One app for customers and sellers: anyone is a customer; a seller (SELLER role after an approved application)
// switches to seller mode from My. Seller mode is Korean by default with its own language switch, the customer app
// stays English, and the seller can go back to shopping at any time. API answered from fixtures/api.

test.use(FLOW_USE);

const SELLER = sessionAs(["CUSTOMER", "SELLER"]);
const CUSTOMER = sessionAs(["CUSTOMER"]);

const header = (page: Page, name: string) => page.getByRole("heading", { name, exact: true });

test("seller switches to Korean seller mode, changes its language, and goes back to English shopping", async ({ page }) => {
  await openSignedIn(page, "/profile", SELLER);
  await page.getByRole("button", { name: "Seller mode", exact: true }).click();

  await expect(page).toHaveURL((url) => url.pathname === "/seller");
  await expect(header(page, "오늘 할 일")).toBeVisible();
  // Headline: new 7 + tracking missing 5 + chats 4 + claims 2 + cancel requests 1 + deleted products 1
  // (ship-due overlaps the first two).
  await expect(page.getByText("20건", { exact: true })).toBeVisible();
  await expect(page.getByRole("link", { name: "신규 주문 7" })).toBeVisible();
  await expect(page.getByRole("link", { name: "답장 대기 4" })).toBeVisible();

  await page.getByRole("button", { name: /English/ }).click();
  await expect(header(page, "Today's to-dos")).toBeVisible();
  await expect(page.getByRole("link", { name: "New orders 7" })).toBeVisible();

  await page.getByRole("button", { name: "Shop as a customer", exact: true }).click();
  await expect(page).toHaveURL((url) => url.pathname === "/profile");
  // The customer app kept its own language.
  await expect(page.getByRole("button", { name: "Sign out", exact: true })).toBeVisible();

  // Seller mode remembers its language.
  await page.getByRole("button", { name: "Seller mode", exact: true }).click();
  await expect(header(page, "Today's to-dos")).toBeVisible();
});

test("a number card opens the list where the work is done", async ({ page }) => {
  await openSignedIn(page, "/profile", SELLER);
  await page.getByRole("button", { name: "Seller mode", exact: true }).click();
  await page.getByRole("link", { name: "취소 요청 1" }).click();
  await expect(page).toHaveURL((url) => url.pathname === "/seller/orders/cancel-requests");
});

test("the red deleted-products card opens the product list on its Deleted tab", async ({ page }) => {
  await openSignedIn(page, "/profile", SELLER);
  await page.getByRole("button", { name: "Seller mode", exact: true }).click();
  await page.getByRole("link", { name: "삭제된 상품 1" }).click();
  await expect(page).toHaveURL((url) => url.pathname === "/seller/products" && url.searchParams.get("tab") === "DELETED");
  await expect(page.getByLabel("삭제됨", { exact: true })).toHaveAttribute("aria-selected", "true");
});

test("a newly approved seller agrees to the seller terms before seller mode opens", async ({ page }) => {
  const pending: ApiOverrides = { ...SELLER, "GET /v1/seller/terms/consent": { body: { termsVersion: "2026-12-01", accepted: false } } };
  await openSignedIn(page, "/profile", pending);
  await page.getByRole("button", { name: "Seller mode", exact: true }).click();

  await expect(header(page, "입점이 승인됐어요")).toBeVisible();
  const start = page.getByRole("button", { name: "동의하고 시작하기", exact: true });
  await expect(start).toBeDisabled();
  for (const row of ["[필수] 판매자 이용약관", "[필수] 개인정보 처리 위탁 동의"]) {
    await page.getByRole("checkbox", { name: row }).click();
  }
  await page.getByRole("checkbox", { name: /^\[필수\] 수수료 고지/ }).click();
  await expect(start).toBeEnabled();

  await mockApi(page, SELLER); // after consent the server reports the terms as accepted
  const consent = page.waitForRequest((r) => r.method() === "POST" && r.url().endsWith("/v1/seller/terms/consent"));
  await start.click();
  expect((await consent).postDataJSON()).toEqual({ termsVersion: "2026-12-01", requiredAccepted: true });
  await expect(header(page, "오늘 할 일")).toBeVisible();
});

test("a customer sees Become a seller, not seller mode, and opens the application", async ({ page }) => {
  // A customer's seller-mode screens must not call seller APIs (the server would answer 403 anyway).
  const sellerCalls: string[] = [];
  page.on("request", (r) => {
    const path = new URL(r.url()).pathname;
    if (path.startsWith("/v1/seller/")) sellerCalls.push(`${r.method()} ${path}`);
  });
  await openSignedIn(page, "/profile", CUSTOMER);
  await expect(page.getByRole("button", { name: "Seller mode", exact: true })).toHaveCount(0);
  await page.getByRole("button", { name: "Become a seller", exact: true }).click();

  await expect(page).toHaveURL((url) => url.pathname === "/seller/onboarding/status");
  await expect(header(page, "코빌 입점 신청")).toBeVisible();
  await page.waitForLoadState("networkidle");
  expect(sellerCalls).toEqual([]);
});

test("once the application is approved, the session is re-issued with the SELLER role and seller mode opens", async ({ page }) => {
  const approved = fixture("POST /v1/auth/password/sign-in");
  const body = approved.body as { me: { roles: string[] } };
  body.me.roles = ["CUSTOMER", "SELLER"];
  await openSignedIn(page, "/profile", {
    ...CUSTOMER,
    "GET /v1/seller-applications/me": {
      body: { id: "ap-1", status: "APPROVED", reviewNote: null, submittedAt: "2026-12-08T15:20:00+09:00", updatedAt: "2026-12-09T10:00:00+09:00" },
    },
    "POST /v1/auth/refresh": approved,
  });
  const refreshed = page.waitForRequest((r) => r.method() === "POST" && r.url().endsWith("/v1/auth/refresh"));
  await page.getByRole("button", { name: "Become a seller", exact: true }).click();
  await refreshed;
  await expect(page).toHaveURL((url) => url.pathname === "/seller");
  await expect(header(page, "오늘 할 일")).toBeVisible();
});
