import { expect, test } from "@playwright/test";

// C-01 / C-30: a shared product link lands on the mobile-web product page with the PWA manifest, OG tags, and the referral code saved.
test.describe("share link landing", () => {
  test("exposes manifest and OG tags, and saves the referral code", async ({ page }) => {
    await page.goto("/en/products/demo-01?ref=ABCD2345");
    await expect(page.locator('link[rel="manifest"]')).toHaveCount(1);
    await expect(page.locator('meta[property="og:title"]')).toHaveAttribute("content", "Boxy Cotton Tee");
    await expect.poll(() => page.evaluate(() => window.localStorage.getItem("kovil.referral"))).toContain("ABCD2345");
  });
});

test.describe("mobile share landing", () => {
  test.use({ viewport: { width: 390, height: 844 } });

  test("shows the open-in-app banner and it can be dismissed for 7 days", async ({ page }) => {
    await page.goto("/en/products/demo-01");
    const banner = page.locator(".k-pwa-banner");
    await expect(banner.getByRole("link", { name: "Open in app" })).toHaveAttribute("href", "kovil://product/demo-01");
    await banner.getByRole("button", { name: "Close" }).click();
    await expect(banner).toHaveCount(0);
    await page.reload();
    await expect(page.locator(".k-pwa-banner")).toHaveCount(0);
  });
});
