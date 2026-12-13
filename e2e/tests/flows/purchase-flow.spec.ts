import { expect, test } from "@playwright/test";
import { BROWSE_PATH, CHECKOUT_PATH, FLOW_USE, PRODUCT_PATH, SEARCH_PATH, openApp, openSignedIn } from "./flow-helpers";

// Core purchase: browse -> product -> cart -> checkout -> Toss card widget (handoff). Real customer build, API answered from fixtures/api.
// The Toss SDK script is stubbed so the spec ends at requestPayment with the server order's amount and orderId.

test.use(FLOW_USE);

const TOSS_STUB = `
  window.TossPayments = (clientKey) => ({
    payment: ({ customerKey }) => ({
      requestPayment: async (req) => {
        window.__tossRequest = { clientKey, customerKey, ...req };
      },
    }),
  });
`;

test("browse, product, cart, checkout and Toss handoff", async ({ page }) => {
  await page.route("https://js.tosspayments.com/**", (route) =>
    route.fulfill({ contentType: "application/javascript", body: TOSS_STUB }),
  );

  await openApp(page, BROWSE_PATH);
  await expect(page.getByRole("tab", { name: "Women" })).toBeVisible();

  await openApp(page, SEARCH_PATH);
  await page.getByRole("searchbox").fill("linen");
  await page.keyboard.press("Enter");
  await page.getByRole("button", { name: /Washed Linen Shirt/ }).first().click();
  await expect(page).toHaveURL(new RegExp(`${PRODUCT_PATH}$`));
  await expect(page.getByText("Washed Linen Shirt").first()).toBeVisible();
  await expect(page.getByText(/Sold by/).first()).toBeVisible();
  await page.getByRole("button", { name: "Add to cart" }).click();

  // The guest cart lives in memory; checkout signs in and reads the server cart (fixtures/api/v1/cart).
  await openSignedIn(page, CHECKOUT_PATH);
  await expect(page.getByRole("heading", { name: "Checkout" })).toBeVisible();
  await expect(page.getByText(/Sold by/).first()).toBeVisible();
  await expect(page.getByText("Shipping").first()).toBeVisible();

  const pay = page.getByRole("button", { name: /^Pay ₩[0-9,]+$/ });
  await expect(pay).toBeEnabled();
  await pay.click();

  // Korean card is preselected, so the English identity-verification guide comes before the PG window (c-kr-guide).
  await page.getByRole("button", { name: "Got it, continue" }).click();

  // Handoff: the SDK receives the server amount and order id, never a client-computed figure.
  await page.waitForFunction(() => (window as unknown as { __tossRequest?: unknown }).__tossRequest !== undefined);
  const request = await page.evaluate(() => (window as unknown as { __tossRequest: Record<string, unknown> }).__tossRequest);
  expect(request).toMatchObject({
    clientKey: "test_ck_e2e",
    orderId: "KV-E2E-0001",
    amount: { currency: "KRW", value: expect.any(Number) },
  });
});
