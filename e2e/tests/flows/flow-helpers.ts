import { readFileSync } from "node:fs";
import { expect, type Page, type PlaywrightTestOptions } from "@playwright/test";
import { fixture, mockApi, type ApiOverrides } from "../fixtures/api";

// Shared by the representative-flow specs (prototype flows.md, 14 flows).
// Customer flows run against the customer web export built with EXPO_PUBLIC_API_URL=API_ORIGIN; every API call
// is answered from e2e/tests/fixtures/api (see fixtures/api.ts). Opt-in via FLOWS_E2E (see playwright.config.ts).
export const CUSTOMER_URL = process.env.CUSTOMER_BASE_URL ?? "http://127.0.0.1:8081";
export const CONSOLE_URL = process.env.CONSOLE_BASE_URL ?? "http://localhost:4173";

// Product id of fixtures/api/v1/products/{id}/GET.json.
export const PRODUCT_ID = "01938a00-0000-7000-8000-000000000001";
export const PRODUCT_PATH = `/product/${PRODUCT_ID}`;
export const CHECKOUT_PATH = "/checkout";
export const CHECKOUT_SUCCESS_PATH = "/checkout/success";
export const CHECKOUT_FAIL_PATH = "/checkout/fail";
export const CART_PATH = "/cart";
export const SEARCH_PATH = "/search";
export const BROWSE_PATH = "/browse";
export const SIGN_UP_PATH = "/sign-up";
// Order id of fixtures/api/v1/orders/{id}/GET.json (seller SHIPPED with a tracking number).
export const ORDER_PATH = "/orders/01938a00-0000-7000-8000-0000000000f2";

/**
 * The order fixture with its seller at another status: PAID (not packed, instant cancel open), PREPARING
 * (packing, cancel needs the seller's approval) or DELIVERED (confirm open).
 */
export function orderAt(status: "PAID" | "PREPARING" | "DELIVERED"): ApiOverrides {
  const order = fixture("GET /v1/orders/{id}");
  const body = order.body as { sellers: { status: string; shipment: unknown }[] };
  body.sellers = body.sellers.map((seller) => ({ ...seller, status, shipment: status === "DELIVERED" ? seller.shipment : null }));
  const shipments = fixture("GET /v1/orders/{id}/shipments");
  const list = shipments.body as { status: string; deliveredAt: string | null }[];
  shipments.body =
    status !== "DELIVERED" ? [] : list.map((s) => ({ ...s, status, deliveredAt: "2026-12-05T14:00:00+09:00" }));
  return { "GET /v1/orders/{id}": order, "GET /v1/orders/{id}/shipments": shipments };
}

/** Mobile web viewport (390 x 844, the prototype's consumer width). Light mode, English, reduced motion. */
export const FLOW_USE: Partial<PlaywrightTestOptions> = {
  baseURL: CUSTOMER_URL,
  viewport: { width: 390, height: 844 },
  locale: "en-US",
  colorScheme: "light",
  reducedMotion: "reduce",
};

/** Annotation carrying the one-line reason a step is fixme'd. Use as the details arg of test.fixme. */
export const fixme = (reason: string) => ({ annotation: { type: "fixme", description: reason } });

/** Stubs the API from fixtures (plus this call's overrides), opens a route of the real app, asserts no 5xx. */
export async function openApp(page: Page, path: string, overrides?: ApiOverrides): Promise<void> {
  await mockApi(page, overrides);
  const response = await page.goto(path);
  expect(response?.status(), `${path} must not 5xx`).toBeLessThan(500);
}

/** Seller mode keeps its own language (apps/customer/src/sellerMode/modeStore.ts), Korean unless chosen. */
export const SELLER_LOCALE_KEY = "kovil.sellerLocale.v1";

/** Seeds the seller-mode language before the app loads, for specs that assert seller copy in one language. */
export async function sellerLanguage(page: Page, code: "ko" | "en"): Promise<void> {
  await page.addInitScript(([key, value]) => window.localStorage.setItem(key, value), [SELLER_LOCALE_KEY, code] as const);
}

/** Session answer for a role (fixtures/api/v1/auth/password/sign-in/POST.json is the CUSTOMER one). */
export const sessionAs = (roles: string[]): ApiOverrides => ({
  "POST /v1/auth/password/sign-in": {
    body: {
      accessToken: "test-access-token",
      refreshToken: null,
      me: { id: "01938a00-0000-7000-8000-0000000000b1", name: "Test User", locale: "en", roles },
    },
  },
});

const TURNSTILE_STUB = `window.turnstile = {
  render: (el, options) => { setTimeout(() => options.callback("e2e-turnstile-token")); return "e2e-widget"; },
  remove: () => {},
};`;

/** The app's own "Sign in" copy for a locale (packages/i18n), so signed-in captures work in every language. */
function signInLabel(locale: string): string {
  const file = new URL(`../../../packages/i18n/locales/${locale}.json`, import.meta.url);
  return (JSON.parse(readFileSync(file, "utf8")) as { auth: { signIn: string } }).auth.signIn;
}

/**
 * The customer app keeps the session in memory, so a signed-in screen is reached the real way: the sign-in
 * form with returnTo, answered by the stubbed sign-in call. Navigate inside the app afterwards (page.goto drops it).
 */
export async function openSignedIn(page: Page, path: string, overrides?: ApiOverrides, locale = "en"): Promise<void> {
  // Sign-in is bot-checked (Cloudflare Turnstile, site key from config/public): the widget script is stubbed to pass.
  await page.route("https://challenges.cloudflare.com/**", (route) =>
    route.fulfill({ contentType: "application/javascript", body: TURNSTILE_STUB }),
  );
  await openApp(page, `/sign-in?returnTo=${encodeURIComponent(path)}`, overrides);
  await page.locator('input[type="email"]').fill("buyer@example.invalid");
  await page.locator('input[type="password"]').fill("test-password-1");
  await page.getByRole("button", { name: signInLabel(locale), exact: true }).click();
  await expect(page).toHaveURL((url) => url.pathname === path.split("?")[0]);
}
