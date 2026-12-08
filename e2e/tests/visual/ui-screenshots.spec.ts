import { mkdirSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { expect, test, type Browser, type Page } from "@playwright/test";
import AxeBuilder from "@axe-core/playwright";

// Visual QA: full-page screenshots + axe for key screens. Runs only when VISUAL_QA=1 (see playwright.config.ts).
// Uploaded by e2e.yml as the `ui-screenshots` artifact on pushes to main.

const OUT_DIR = fileURLToPath(new URL("../../screenshots/", import.meta.url));
const API_ORIGIN = process.env.API_MOCK_ORIGIN ?? "http://127.0.0.1:8080";
const WEB_URL = process.env.WEB_BASE_URL ?? "http://127.0.0.1:3000";
const CONSOLE_URL = process.env.CONSOLE_BASE_URL ?? "http://127.0.0.1:4173";
const BLOCKING = new Set(["critical", "serious"]);

const VIEWPORTS = {
  mobile: { width: 390, height: 844 },
  desktop: { width: 1440, height: 900 },
} as const;

const LOCALES = [
  { code: "ko", browser: "ko-KR", rtl: false },
  { code: "en", browser: "en-US", rtl: false },
  { code: "ar", browser: "ar", rtl: true },
  { code: "zh-Hans", browser: "zh-CN", rtl: false },
  { code: "vi", browser: "vi-VN", rtl: false },
] as const;

// Demo catalogue (apps/web/lib/demo-catalog.ts) serves these ids when no API origin is set.
const WEB_PAGES = ["", "/products", "/products/demo-01", "/sell", "/blog"];

mkdirSync(OUT_DIR, { recursive: true });

// Mock the API so screens render deterministically without a backend.
async function mockApi(page: Page): Promise<void> {
  const origin = API_ORIGIN.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
  await page.route(new RegExp(`^${origin}/`), (route) =>
    route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify({ items: [], data: [], total: 0 }),
    }),
  );
}

async function shoot(page: Page, name: string): Promise<void> {
  await page.waitForLoadState("networkidle");
  await page.screenshot({ path: `${OUT_DIR}${name}.png`, fullPage: true });
}

// The cookie bar lives in flow above <main>; it must never overlay page content.
async function expectConsentAboveContent(page: Page): Promise<void> {
  const consent = await page.locator(".k-consent").boundingBox();
  if (!consent) return;
  const main = await page.locator("main").boundingBox();
  expect(main, "main landmark").not.toBeNull();
  expect(consent.y + consent.height, "consent bar bottom must not pass into main").toBeLessThanOrEqual(main!.y + 1);
  // Hero and headings must never sit under the consent bar.
  for (const target of await page.locator(".k-hero, main h1, main h2").all()) {
    const box = await target.boundingBox();
    if (!box) continue;
    const overlaps = box.x < consent.x + consent.width && box.x + box.width > consent.x && box.y < consent.y + consent.height && box.y + box.height > consent.y;
    expect(overlaps, "consent bar must not intersect hero or headings").toBe(false);
  }
}

async function expectNoBlockingA11y(page: Page): Promise<void> {
  const results = await new AxeBuilder({ page }).withTags(["wcag2a", "wcag2aa", "wcag22aa"]).analyze();
  const blocking = results.violations.filter((v) => BLOCKING.has(v.impact ?? ""));
  expect(blocking.map((v) => `${v.id}: ${v.help}`)).toEqual([]);
}

async function openContext(browser: Browser, viewport: keyof typeof VIEWPORTS, locale: (typeof LOCALES)[number]) {
  const context = await browser.newContext({
    viewport: VIEWPORTS[viewport],
    locale: locale.browser,
    reducedMotion: "reduce",
    colorScheme: "light",
  });
  const page = await context.newPage();
  await mockApi(page);
  return { context, page };
}

for (const viewport of Object.keys(VIEWPORTS) as (keyof typeof VIEWPORTS)[]) {
  for (const locale of LOCALES) {
    test.describe(`${viewport} ${locale.code}`, () => {
      for (const path of WEB_PAGES) {
        test(`web ${locale.code}${path || "/home"} ${viewport}`, async ({ browser }) => {
          const { context, page } = await openContext(browser, viewport, locale);
          try {
            const response = await page.goto(`${WEB_URL}/${locale.code}${path}`);
            expect(response?.status(), "web must not 5xx").toBeLessThan(500);
            if (locale.rtl) {
              await expect(page.locator("html")).toHaveAttribute("dir", "rtl");
            }
            await shoot(page, `web-${locale.code}-${viewport}${path.replace(/\//g, "-") || "-home"}`);
            await expectConsentAboveContent(page);
            await expectNoBlockingA11y(page);
          } finally {
            await context.close();
          }
        });
      }

      test(`console ${locale.code} ${viewport}`, async ({ browser }) => {
        const { context, page } = await openContext(browser, viewport, locale);
        try {
          const response = await page.goto(`${CONSOLE_URL}/`);
          expect(response?.status(), "console must not 5xx").toBeLessThan(500);
          await shoot(page, `console-${locale.code}-${viewport}`);
          await expectNoBlockingA11y(page);
        } finally {
          await context.close();
        }
      });
    });
  }
}
