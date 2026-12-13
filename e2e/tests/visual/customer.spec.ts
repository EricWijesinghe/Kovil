import { mkdirSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { expect, test, type Browser, type Page } from "@playwright/test";
import { CUSTOMER_URL, ORDER_PATH, PRODUCT_PATH, openApp, openSignedIn, sessionAs } from "../flows/flow-helpers";

// Customer app visual QA on the real web export; every API call is answered from fixtures/api.
// Opt-in via VISUAL_QA=1 (playwright.config.ts). Uploaded with the other screenshots by e2e.yml.

const OUT_DIR = fileURLToPath(new URL("../../screenshots/", import.meta.url));

const VIEWPORTS = {
  mobile: { width: 390, height: 844 },
  desktop: { width: 1440, height: 900 },
} as const;

const LOCALES = [
  { code: "ko", browser: "ko-KR", rtl: false },
  { code: "en", browser: "en-US", rtl: false },
  { code: "ar", browser: "ar", rtl: true },
] as const;

const SELLER = sessionAs(["CUSTOMER", "SELLER"]);

/** Route paths use the expo-router URL form (route groups are not part of the URL). `auth` signs in first. */
const SCREENS: readonly { slug: string; path: string; action?: "sizeChart"; auth?: "buyer" | "seller" }[] = [
  { slug: "home", path: "/" },
  { slug: "browse", path: "/browse" },
  { slug: "search", path: "/search" },
  { slug: "product", path: PRODUCT_PATH },
  { slug: "product-sizechart", path: PRODUCT_PATH, action: "sizeChart" },
  { slug: "deals", path: "/deals" },
  { slug: "likes", path: "/likes", auth: "buyer" },
  { slug: "cart", path: "/cart", auth: "buyer" },
  { slug: "checkout", path: "/checkout", auth: "buyer" },
  { slug: "order-detail", path: ORDER_PATH, auth: "buyer" },
  { slug: "seller", path: "/seller/dashboard", auth: "seller" },
  { slug: "seller-orders", path: "/seller/orders", auth: "seller" },
  { slug: "seller-products", path: "/seller/products", auth: "seller" },
];

mkdirSync(OUT_DIR, { recursive: true });

// Stored locale key (apps/customer/src/i18n/localeStore.ts).
const LOCALE_STORAGE_KEY = "kovil.locale.v1";

async function openContext(browser: Browser, viewport: keyof typeof VIEWPORTS, locale: (typeof LOCALES)[number]) {
  const context = await browser.newContext({
    viewport: VIEWPORTS[viewport],
    locale: locale.browser,
    reducedMotion: "reduce",
    colorScheme: "light",
    baseURL: CUSTOMER_URL,
  });
  // The app ignores the device locale (ADR-029), so each capture seeds the stored choice to match its locale.
  await context.addInitScript(([key, value]) => {
    window.localStorage.setItem(key, value);
  }, [LOCALE_STORAGE_KEY, locale.code] as const);
  return { context, page: await context.newPage() };
}

/** Tolerant interaction: opens the size chart sheet when the detail screen offers one. */
async function openSizeChart(page: Page): Promise<void> {
  const trigger = page.getByRole("button", { name: /size chart|사이즈|المقاس/i }).first();
  if (await trigger.count()) await trigger.click();
  await page.waitForTimeout(600);
}

for (const viewport of Object.keys(VIEWPORTS) as (keyof typeof VIEWPORTS)[]) {
  for (const locale of LOCALES) {
    for (const screen of SCREENS) {
      test(`customer ${locale.code} ${viewport} ${screen.slug}`, async ({ browser }) => {
        const { context, page } = await openContext(browser, viewport, locale);
        try {
          if (screen.auth) await openSignedIn(page, screen.path, screen.auth === "seller" ? SELLER : {}, locale.code);
          else await openApp(page, screen.path);
          await expect(page.locator("html")).toHaveAttribute("dir", locale.rtl ? "rtl" : "ltr");
          await page.waitForLoadState("networkidle");
          if (screen.slug === "product" || screen.slug === "product-sizechart") {
            const size = page.getByRole("button", { name: "M", exact: true }).first();
            if (await size.count()) await size.click({ timeout: 3000 });
          }
          if (screen.action === "sizeChart") await openSizeChart(page);
          // Let the route transition (Stack fade) and reduced-motion settles finish before the capture.
          await page.waitForTimeout(1200);
          await page.screenshot({ path: `${OUT_DIR}customer-${locale.code}-${viewport}-${screen.slug}.png`, fullPage: true });
          // Checked after the capture so a failing page still leaves its screenshot for review.
          const overflow = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth);
          expect(overflow, "page must not scroll horizontally").toBeLessThanOrEqual(0);
        } finally {
          await context.close();
        }
      });
    }
  }
}
