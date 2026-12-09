import { expect, type Page, type PlaywrightTestOptions } from "@playwright/test";

// Shared by the representative-flow specs (prototype flows.md, 14 flows).
// Customer flows run against the customer app demo export (EXPO_PUBLIC_DEMO=1, mock data, no API),
// same serving convention as tests/visual/customer.spec.ts. Opt-in via FLOWS_E2E (see playwright.config.ts).
export const CUSTOMER_URL = process.env.CUSTOMER_BASE_URL ?? "http://127.0.0.1:8081";
export const CONSOLE_URL = process.env.CONSOLE_BASE_URL ?? "http://localhost:4173";

export const PRODUCT_PATH = "/product/p-linen-shirt";
export const CHECKOUT_PATH = "/checkout";
export const CHECKOUT_SUCCESS_PATH = "/checkout/success";
export const CHECKOUT_FAIL_PATH = "/checkout/fail";
export const CART_PATH = "/cart";
export const SEARCH_PATH = "/search";
export const BROWSE_PATH = "/browse";
export const SIGN_UP_PATH = "/sign-up";

/** Mobile web viewport (390 x 844, the prototype's consumer width). Light mode, English, reduced motion. */
export const FLOW_USE: PlaywrightTestOptions = {
  baseURL: CUSTOMER_URL,
  viewport: { width: 390, height: 844 },
  locale: "en-US",
  colorScheme: "light",
  reducedMotion: "reduce",
};

/** Annotation carrying the one-line reason a step is fixme'd. Use as the details arg of test.fixme. */
export const fixme = (reason: string) => ({ annotation: { type: "fixme", description: reason } });

/** Opens a demo route and asserts the demo export does not 5xx. */
export async function openDemo(page: Page, path: string): Promise<void> {
  const response = await page.goto(path);
  expect(response?.status(), `${path} must not 5xx`).toBeLessThan(500);
}
