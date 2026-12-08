import { mkdirSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { expect, test, type Browser, type Page } from "@playwright/test";

// Customer app visual QA. Runs against the demo export (EXPO_PUBLIC_DEMO=1, mock data, no API).
// Opt-in via VISUAL_QA=1 (playwright.config.ts). Uploaded with the other screenshots by e2e.yml.

const OUT_DIR = fileURLToPath(new URL("../../screenshots/", import.meta.url));
const BASE = process.env.CUSTOMER_BASE_URL ?? "http://127.0.0.1:8081";

const VIEWPORTS = {
  mobile: { width: 390, height: 844 },
  desktop: { width: 1440, height: 900 },
} as const;

const LOCALES = [
  { code: "ko", browser: "ko-KR", rtl: false },
  { code: "en", browser: "en-US", rtl: false },
  { code: "ar", browser: "ar", rtl: true },
] as const;

/** Route paths use the expo-router URL form (route groups are not part of the URL). */
const SCREENS = [
  { slug: "home", path: "/" },
  { slug: "browse", path: "/browse" },
  { slug: "search", path: "/search" },
  { slug: "product", path: "/product/p-linen-shirt" },
  { slug: "product-sizechart", path: "/product/p-linen-shirt", action: "sizeChart" },
  { slug: "deals", path: "/deals" },
  { slug: "likes", path: "/likes" },
  { slug: "icons", path: "/icons" },
  { slug: "cart", path: "/cart" },
  { slug: "checkout", path: "/checkout" },
  { slug: "orders", path: "/orders" },
  { slug: "order-detail", path: "/orders/o-2612001" },
  { slug: "seller", path: "/dashboard" },
  { slug: "seller-products", path: "/products" },
] as const;

mkdirSync(OUT_DIR, { recursive: true });

// Cold start on a fresh device: the demo launch creative must render as a glass modal with the countdown ring.
for (const locale of LOCALES.filter((l) => l.code !== "ar")) {
  test(`customer ${locale.code} mobile launch-ad`, async ({ browser }) => {
    const { context, page } = await openContext(browser, "mobile", locale, { showLaunchAd: true });
    try {
      const response = await page.goto(`${BASE}/`);
      expect(response?.status(), "demo export must not 5xx").toBeLessThan(500);
      await expect(page.getByText(locale.code === "ko" ? "광고" : "Ad", { exact: true }).first()).toBeVisible({ timeout: 15000 });
      await page.waitForTimeout(600);
      await page.screenshot({ path: `${OUT_DIR}customer-${locale.code}-mobile-launch-ad.png` });
    } finally {
      await context.close();
    }
  });
}

// Launch-ad "don't show today" key (apps/customer/src/launchAd/launchAdLogic.ts); set to today so other captures stay clear of the modal.
const DAY_FLAG_NAME = ["kovil", "launchAd", "hiddenOn", "v1"].join(".");
// Stored locale key (apps/customer/src/i18n/localeStore.ts).
const LOCALE_STORAGE_KEY = "kovil.locale.v1";

async function openContext(
  browser: Browser,
  viewport: keyof typeof VIEWPORTS,
  locale: (typeof LOCALES)[number],
  { showLaunchAd = false } = {},
) {
  const context = await browser.newContext({
    viewport: VIEWPORTS[viewport],
    locale: locale.browser,
    reducedMotion: "reduce",
    colorScheme: "light",
  });
  // The app ignores the device locale (ADR-029), so each capture seeds the stored choice to match its locale.
  const seeds: [string, string][] = [[LOCALE_STORAGE_KEY, locale.code]];
  if (!showLaunchAd) {
    const d = new Date();
    const today = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
    seeds.push([DAY_FLAG_NAME, today]);
  }
  await context.addInitScript((pairs) => {
    for (const [key, value] of pairs) window.localStorage.setItem(key, value);
  }, seeds);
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
          const response = await page.goto(`${BASE}${screen.path}`);
          expect(response?.status(), "demo export must not 5xx").toBeLessThan(500);
          await expect(page.locator("html")).toHaveAttribute("dir", locale.rtl ? "rtl" : "ltr");
          await page.waitForLoadState("networkidle");
          if (screen.slug === "product" || screen.slug === "product-sizechart") {
            const size = page.getByRole("button", { name: "M", exact: true }).first();
            if (await size.count()) await size.click({ timeout: 3000 });
          }
          if ("action" in screen && screen.action === "sizeChart") await openSizeChart(page);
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
