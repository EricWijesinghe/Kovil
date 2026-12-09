import { expect, test } from "@playwright/test";
import { PRODUCT_PATH, openApp } from "./flow-helpers";

// C-23 / C-24: Details shows the translated text by default; the Translated chip switches to the Korean original.
// Runs on the customer web export with API fixtures, opt-in with the flows project (FLOWS_E2E).

const TRANSLATED = "An easy-fit piece in soft fabric.";
const ORIGINAL = "부드러운 소재의 편한 핏 상품입니다.";

test("Details toggles between translated text and the Korean original", async ({ page }) => {
  await openApp(page, PRODUCT_PATH);

  await expect(page.getByText(TRANSLATED)).toBeVisible();
  await page.getByRole("button", { name: "Translated · See original" }).click();

  await expect(page.getByText(ORIGINAL)).toBeVisible();
  await expect(page.getByText(TRANSLATED)).toHaveCount(0);

  await page.getByRole("button", { name: "Original · See English" }).click();
  await expect(page.getByText(TRANSLATED)).toBeVisible();
});
