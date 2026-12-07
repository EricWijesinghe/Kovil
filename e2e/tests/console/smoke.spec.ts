import { expect, test } from "@playwright/test";

test.describe("console smoke", () => {
  test("root loads without server errors or uncaught exceptions", async ({ page }) => {
    const errors: string[] = [];
    page.on("pageerror", (err) => errors.push(err.message));
    const response = await page.goto("/");
    expect(response?.status(), "root must not 5xx").toBeLessThan(500);
    await expect(page.locator("#root, body").first()).toBeVisible();
    expect(errors).toEqual([]);
  });

  test("unknown route renders app shell, not a raw server error", async ({ page }) => {
    const response = await page.goto("/__no_such_route__");
    expect(response?.status()).toBeLessThan(500);
  });
});
