import { mkdirSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { expect, test } from "@playwright/test";
import { CUSTOMER_URL, openSignedIn, sessionAs } from "../flows/flow-helpers";

// Seller center responsive screenshots (s-today, s-orders, s-products) on the customer web export, signed in as a seller.
// Phone (390px) and desktop (1280px) widths. Opt-in via VISUAL_QA=1 (playwright.config.ts).
// Output goes to e2e/screenshots/ next to customer.spec.ts output.

test.use({ baseURL: CUSTOMER_URL });

const OUT_DIR = fileURLToPath(new URL("../../screenshots/", import.meta.url));

const VIEWPORTS = {
  phone: { width: 390, height: 844 },
  desktop: { width: 1280, height: 800 },
} as const;

const SELLER_SCREENS = [
  { slug: "s-today", path: "/seller/dashboard" },
  { slug: "s-orders", path: "/seller/orders" },
  { slug: "s-products", path: "/seller/products" },
] as const;

mkdirSync(OUT_DIR, { recursive: true });

for (const [viewportName, size] of Object.entries(VIEWPORTS)) {
  for (const screen of SELLER_SCREENS) {
    test(`${screen.slug} ${viewportName} (${size.width}px) renders and screenshots`, async ({ page }) => {
      await page.setViewportSize(size);
      await openSignedIn(page, screen.path, sessionAs(["CUSTOMER", "SELLER"]));
      await page.waitForLoadState("networkidle");
      // Fail on horizontal overflow: a seller table or card that spills past the viewport is a layout bug.
      const overflow = await page.evaluate(
        () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
      );
      expect(overflow, `${screen.slug} must not overflow horizontally at ${size.width}px`).toBeLessThanOrEqual(0);
      await page.screenshot({ path: `${OUT_DIR}${screen.slug}-${viewportName}.png`, fullPage: true });
    });
  }
}
