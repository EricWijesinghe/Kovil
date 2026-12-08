import { expect, test } from "@playwright/test";
import { BROWSE_PATH, FLOW_USE, PRODUCT_PATH, SEARCH_PATH, openDemo } from "./flow-helpers";

// Flow 2 · App first run → guest browsing → search (prototype flows.csv, 14 steps).
// Steps tagged fixme have no screen on origin/main yet; bodies are written so they can be enabled as screens land.

test.use(FLOW_USE);

// fixme: not on main: getByRole('img', { name: 'Kovil' }).first() missing in demo export
test.fixme("step 01 · c-splash · first launch shows the Kovil splash", async ({ page }) => {
  await openDemo(page, "/");
  await expect(page.getByRole("img", { name: "Kovil" }).first()).toBeVisible();
});

// fixme: first-run language picker sheet (Choose your language) not on main; language is only in profile settings.
test.fixme("step 02 · c-lang-first · first run offers language selection", async ({ page }) => {
  await openDemo(page, "/");
  await expect(page.getByRole("heading", { name: "Choose your language" })).toBeVisible();
  await page.getByRole("button", { name: "English" }).click();
});

// fixme: not on main: getByRole('tablist') missing in demo export
test.fixme("step 03 · c-home-guest · guest home shows feed and signup coupon band", async ({ page }) => {
  await openDemo(page, "/");
  await expect(page.getByRole("tablist")).toBeVisible();
  await expect(page.getByText(/welcome coupon|sign up/i).first()).toBeVisible();
});

// fixme: not on main: getByRole('tab', { name: 'Women' }) missing in demo export
test.fixme("step 04 · c-category · categories show vertical main tabs and subcategory grid", async ({ page }) => {
  await openDemo(page, BROWSE_PATH);
  await expect(page.getByRole("tab", { name: "Women" })).toBeVisible();
  await page.getByRole("tab", { name: "Outer" }).click();
  await expect(page.getByRole("button", { name: "Coats" })).toBeVisible();
});

// fixme: not on main: getByRole('tab', { name: 'Outer' }) missing in demo export
test.fixme("step 05 · c-category-list · category list shows sort options", async ({ page }) => {
  await openDemo(page, BROWSE_PATH);
  await page.getByRole("tab", { name: "Outer" }).click();
  await page.getByRole("button", { name: "Coats" }).click();
  await page.getByRole("button", { name: /Sort/ }).click();
  for (const option of ["Recommended", "New", "Popular", "Price"]) {
    await expect(page.getByRole("menuitem", { name: option })).toBeVisible();
  }
});

// fixme: not on main: getByRole('tab', { name: 'Outer' }) missing in demo export
test.fixme("step 06 · c-filter-sheet · filter sheet shows my size, free shipping and live result count", async ({ page }) => {
  await openDemo(page, BROWSE_PATH);
  await page.getByRole("tab", { name: "Outer" }).click();
  await page.getByRole("button", { name: "Coats" }).click();
  await page.getByRole("button", { name: /Filter/ }).click();
  const sheet = page.getByRole("dialog", { name: "Filter" });
  await expect(sheet.getByText("My size")).toBeVisible();
  await expect(sheet.getByRole("checkbox", { name: "Free shipping" })).toBeVisible();
  await expect(sheet.getByRole("button", { name: /Show \d+ items/ })).toBeVisible();
});

// fixme: not on main: getByRole('searchbox') missing in demo export
test.fixme("step 07 · c-search · search before typing shows recent chips and popular terms", async ({ page }) => {
  await openDemo(page, SEARCH_PATH);
  await expect(page.getByRole("searchbox")).toBeVisible();
  await expect(page.getByText("Recent")).toBeVisible();
  await expect(page.getByText("Popular in Kovil")).toBeVisible();
});

// fixme: typo-correction notice ("Showing results for ...") not on main.
test.fixme("step 08 · c-search-results · misspelled search shows one-line typo correction", async ({ page }) => {
  await openDemo(page, SEARCH_PATH);
  await page.getByRole("searchbox").fill("cardigen");
  await page.keyboard.press("Enter");
  await expect(page.getByText('Showing results for "cardigan"')).toBeVisible();
  await expect(page.getByRole("button", { name: /Search cardigen instead/ })).toBeVisible();
});

// fixme: not on main: getByRole('searchbox') missing in demo export
test.fixme("step 09 · c-search-empty · no results offers similar items and ask-the-community button", async ({ page }) => {
  await openDemo(page, SEARCH_PATH);
  await page.getByRole("searchbox").fill("hanbok jacket wool");
  await page.keyboard.press("Enter");
  await expect(page.getByRole("heading", { name: "No results" })).toBeVisible();
  await expect(page.getByRole("button", { name: "Ask the community" })).toBeVisible();
});

// fixme: not on main: getByRole('tab', { name: 'Details' }) missing in demo export
test.fixme("step 10 · c-product · product detail shows Details tab with translated description", async ({ page }) => {
  await openDemo(page, PRODUCT_PATH);
  await expect(page.getByRole("tab", { name: "Details" })).toHaveAttribute("aria-selected", "true");
  await expect(page.getByText(/soft wool-blend coat/i)).toBeVisible();
});

// fixme: Korean original view toggle ("See original image") not on main.
test.fixme("step 11 · c-product-original · product detail Korean original view", async ({ page }) => {
  await openDemo(page, PRODUCT_PATH);
  await page.getByRole("button", { name: "See original image" }).click();
  await expect(page.getByRole("img", { name: /original/i }).first()).toBeVisible();
});

// fixme: not on main: getByRole('tab', { name: 'Size' }) missing in demo export
test.fixme("step 12 · c-product-size · product detail size table shows US size with KR size", async ({ page }) => {
  await openDemo(page, PRODUCT_PATH);
  await page.getByRole("tab", { name: "Size" }).click();
  await expect(page.getByText("KR 55").first()).toBeVisible();
});

// fixme: not on main: getByRole('tab', { name: 'Reviews' }) missing in demo export
test.fixme("step 13 · c-product-reviews · product detail reviews tab", async ({ page }) => {
  await openDemo(page, PRODUCT_PATH);
  await page.getByRole("tab", { name: "Reviews" }).click();
  await expect(page.getByRole("tabpanel").getByText(/review/i).first()).toBeVisible();
});

// fixme: OOTD tab on product detail not on main.
test.fixme("step 14 · c-product-ootd · product detail OOTD tab", async ({ page }) => {
  await openDemo(page, PRODUCT_PATH);
  await page.getByRole("tab", { name: "OOTD" }).click();
  await expect(page.getByRole("tabpanel").getByRole("img").first()).toBeVisible();
});
