import { test } from "@playwright/test";

// Flow 11 · Seller onboarding → product registration → immediate exposure. Source: proto-flows.en.md, steps 1-13.
// Seller screens live in the Expo app apps/customer (seller tabs, products/wizard); not covered by these flows yet.
// Route paths and copy inside fixme bodies are placeholders: confirm them when the screen lands.

const SELLER_REASON = "Seller center is in apps/customer (/(seller)); not covered by these flows yet";

test.describe("flow 11: seller onboarding, product registration, immediate exposure", () => {
  test("step 1 · Seller application form", async ({ page }) => {
    test.fixme(true, SELLER_REASON);
    await page.goto("/seller/apply");
    await page.getByLabel("Business name").fill("Sample Seller");
    await page.getByLabel("Upload documents").setInputFiles([]);
    await page.getByRole("button", { name: "Submit application" }).click();
  });

  test("step 2 · Rejected for missing documents → reapply", async ({ page }) => {
    test.fixme(true, SELLER_REASON);
    await page.getByRole("alert").filter({ hasText: "Missing documents" }).waitFor();
    await page.getByRole("button", { name: "Reapply" }).click();
  });

  test("step 3 · Application complete · Under review", async ({ page }) => {
    test.fixme(true, SELLER_REASON);
    await page.getByRole("heading", { name: "Under review" }).waitFor();
  });

  test("step 4 · Approved · first login after agreeing to seller terms", async ({ page }) => {
    test.fixme(true, SELLER_REASON);
    await page.getByRole("checkbox", { name: "I agree to the seller terms and fee notice" }).check();
    await page.getByRole("button", { name: "Continue" }).click();
  });

  test("step 5 · Today's tasks (home screen)", async ({ page }) => {
    test.fixme(true, SELLER_REASON);
    await page.getByRole("heading", { name: "Today's tasks" }).waitFor();
  });

  test("step 6 · Product registration 1 · Basic info (Korean only)", async ({ page }) => {
    test.fixme(true, SELLER_REASON);
    await page.getByRole("button", { name: "Register product" }).click();
    await page.getByLabel("Product name").fill("샘플 원피스");
  });

  test("step 7 · Product registration 2 · Korean size conversion preview", async ({ page }) => {
    test.fixme(true, SELLER_REASON);
    await page.getByRole("checkbox", { name: "95" }).check();
    await page.getByRole("region", { name: "Size conversion preview" }).waitFor();
  });

  test("step 8 · Product registration 3 · Measurements required (error state)", async ({ page }) => {
    test.fixme(true, SELLER_REASON);
    await page.getByRole("button", { name: "Next" }).click();
    await page.getByText("Measurement is required").waitFor();
  });

  test("step 9 · Product registration 4 · Image original / translation side by side", async ({ page }) => {
    test.fixme(true, SELLER_REASON);
    await page.getByRole("region", { name: "Original" }).waitFor();
    await page.getByRole("region", { name: "Translation" }).waitFor();
  });

  test("step 10 · Product registration 5 · Translation preview, edit product name", async ({ page }) => {
    test.fixme(true, SELLER_REASON);
    await page.getByRole("textbox", { name: "Product name (English)" }).fill("Sample dress");
  });

  test("step 11 · Product registration 6 · Display info", async ({ page }) => {
    test.fixme(true, SELLER_REASON);
    await page.getByRole("combobox", { name: "Style" }).selectOption({ index: 1 });
    await page.getByRole("button", { name: "Next" }).click();
  });

  test("step 12 · Registration result (auto-check passed)", async ({ page }) => {
    test.fixme(true, SELLER_REASON);
    await page.getByRole("status").filter({ hasText: "Published" }).waitFor();
  });

  test("step 13 · Product detail · Details (immediately visible)", async ({ page }) => {
    test.fixme(true, "Web product page has no Details tab yet; newly published product not reachable in Playwright");
    await page.goto("/en/products/sample-product");
    await page.getByRole("tab", { name: "Details" }).click();
  });
});
