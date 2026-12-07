import { test, type Browser, type Locator, type Page } from "@playwright/test";
import { closeRecording, openRecording, VIEWPORTS, type ViewportName } from "./recording";
import { dragSheetDown, pause, scrollSlowly, tapSlowly } from "./motion";

// Transition clips for README and the Pages gallery. Records against the demo builds (no API):
// customer demo export (CUSTOMER_BASE_URL), console demo build (CONSOLE_BASE_URL), web (WEB_BASE_URL).
// Run by .github/workflows/clips.yml via playwright.clips.config.ts; never part of the main e2e run.

const CUSTOMER_URL = process.env.CUSTOMER_BASE_URL ?? "http://127.0.0.1:8081";
const CONSOLE_URL = process.env.CONSOLE_BASE_URL ?? "http://127.0.0.1:4173";
const WEB_URL = process.env.WEB_BASE_URL ?? "http://127.0.0.1:3000";
const SHEET_DISMISS_PX = 420;
const SEARCH_TEXT = "linen";
const SEARCH_TYPE_DELAY_MS = 140;
const TOAST_WAIT_MS = 1800;
const NAV_TIMEOUT_MS = 30_000;

const VIEWPORT_NAMES = Object.keys(VIEWPORTS) as ViewportName[];

async function settle(page: Page): Promise<void> {
  await page.waitForLoadState("networkidle", { timeout: NAV_TIMEOUT_MS });
  await pause(page, 900);
}

/** Taps a navigation link when it exists in this layout, otherwise loads the route directly. */
async function navigate(page: Page, link: Locator, fallbackPath: string, base: string): Promise<void> {
  if (await link.count()) await tapSlowly(page, link);
  else await page.goto(`${base}${fallbackPath}`);
  await settle(page);
}

for (const viewport of VIEWPORT_NAMES) {
  test(`customer-shop-sheet ${viewport}`, async ({ browser }: { browser: Browser }) => {
    const name = "customer-shop-sheet";
    const recorded = await openRecording(browser, name, viewport);
    const { page } = recorded;
    try {
      await page.goto(CUSTOMER_URL);
      await settle(page);
      await tapSlowly(page, page.locator('a[href*="/product/"]'));
      await settle(page);
      await tapSlowly(page, page.getByRole("button", { name: /size chart/i }));
      await pause(page, 900);
      await dragSheetDown(page, SHEET_DISMISS_PX);
      await pause(page, 700);
      await tapSlowly(page, page.getByRole("button", { name: /^add to cart$/i }));
      await pause(page, TOAST_WAIT_MS);
      await navigate(page, page.getByRole("link", { name: /^cart$/i }), "/cart", CUSTOMER_URL);
      await pause(page, 900);
    } finally {
      await closeRecording(recorded, name, viewport);
    }
  });

  test(`customer-tabs-search ${viewport}`, async ({ browser }: { browser: Browser }) => {
    const name = "customer-tabs-search";
    const recorded = await openRecording(browser, name, viewport);
    const { page } = recorded;
    try {
      await page.goto(CUSTOMER_URL);
      await settle(page);
      await navigate(page, page.getByRole("link", { name: /^browse$/i }), "/browse", CUSTOMER_URL);
      await navigate(page, page.getByRole("link", { name: /^account$/i }), "/profile", CUSTOMER_URL);
      await navigate(page, page.getByRole("link", { name: /^home$/i }), "/", CUSTOMER_URL);
      await navigate(page, page.getByRole("link", { name: /^search$/i }), "/search", CUSTOMER_URL);
      const field = page.getByLabel(/^search$/i).first();
      await tapSlowly(page, field);
      await field.pressSequentially(SEARCH_TEXT, { delay: SEARCH_TYPE_DELAY_MS });
      await pause(page, 900);
      const filter = page.getByRole("button", { name: /free shipping|sort|filter/i });
      if (await filter.count()) await tapSlowly(page, filter);
      await pause(page, 1200);
    } finally {
      await closeRecording(recorded, name, viewport);
    }
  });

  test(`web-home-scroll ${viewport}`, async ({ browser }: { browser: Browser }) => {
    const name = "web-home-scroll";
    const recorded = await openRecording(browser, name, viewport);
    const { page } = recorded;
    try {
      await page.goto(`${WEB_URL}/en`);
      await settle(page);
      await scrollSlowly(page, 8);
      await pause(page, 800);
      await navigate(page, page.locator('a[href*="/products/demo-01"]'), "/en/products/demo-01", WEB_URL);
      await pause(page, 1000);
      await page.goBack();
      await settle(page);
      await pause(page, 800);
    } finally {
      await closeRecording(recorded, name, viewport);
    }
  });

  test(`console-review-approve ${viewport}`, async ({ browser }: { browser: Browser }) => {
    const name = "console-review-approve";
    const recorded = await openRecording(browser, name, viewport);
    const { page } = recorded;
    try {
      await page.goto(`${CONSOLE_URL}/?demo=ADMIN`);
      await settle(page);
      await navigate(page, page.getByRole("link", { name: /^review$/i }), "/review?demo=ADMIN", CONSOLE_URL);
      const approve = page.getByRole("button", { name: /^approve$/i }).first();
      await tapSlowly(page, approve);
      await pause(page, TOAST_WAIT_MS);
    } finally {
      await closeRecording(recorded, name, viewport);
    }
  });
}
