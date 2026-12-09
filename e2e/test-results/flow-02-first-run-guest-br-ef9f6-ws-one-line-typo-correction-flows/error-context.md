# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: flows\flow-02-first-run-guest-browse-search.spec.ts >> step 08 · c-search-results · misspelled search shows one-line typo correction
- Location: tests\flows\flow-02-first-run-guest-browse-search.spec.ts:68:1

# Error details

```
Test timeout of 30000ms exceeded.
```

```
Error: locator.fill: Test timeout of 30000ms exceeded.
Call log:
  - waiting for getByRole('searchbox')

```

# Page snapshot

```yaml
- generic [ref=e15]:
  - generic [ref=e16]:
    - textbox "Search" [active] [ref=e21]:
      - /placeholder: Search clothes, brands
    - button "Close" [ref=e22] [cursor=pointer]
  - generic [ref=e24]:
    - generic [ref=e25]: Recent
    - generic [ref=e27]: No recent searches yet
    - generic [ref=e28]: Popular in Kovil
    - button "short padding" [ref=e29] [cursor=pointer]
    - button "cardigan" [ref=e31] [cursor=pointer]
    - button "wide denim" [ref=e33] [cursor=pointer]
    - button "lip tint" [ref=e35] [cursor=pointer]
    - button "knit vest" [ref=e37] [cursor=pointer]
    - button "loafers" [ref=e39] [cursor=pointer]
    - button "sun cream" [ref=e41] [cursor=pointer]
    - button "muffler" [ref=e43] [cursor=pointer]
```

# Test source

```ts
  1   | import { expect, test } from "@playwright/test";
  2   | import { BROWSE_PATH, FLOW_USE, PRODUCT_PATH, SEARCH_PATH, openDemo } from "./flow-helpers";
  3   | 
  4   | // Flow 2 · App first run → guest browsing → search (prototype flows.csv, 14 steps).
  5   | // Steps tagged fixme have no screen on origin/main yet; bodies are written so they can be enabled as screens land.
  6   | 
  7   | test.use(FLOW_USE);
  8   | 
  9   | // fixme: not on main: getByRole('img', { name: 'Kovil' }).first() missing in demo export
  10  | test.fixme("step 01 · c-splash · first launch shows the Kovil splash", async ({ page }) => {
  11  |   await openDemo(page, "/");
  12  |   await expect(page.getByRole("img", { name: "Kovil" }).first()).toBeVisible();
  13  | });
  14  | 
  15  | // fixme: first-run language picker sheet (Choose your language) not on main; language is only in profile settings.
  16  | test.fixme("step 02 · c-lang-first · first run offers language selection", async ({ page }) => {
  17  |   await openDemo(page, "/");
  18  |   await expect(page.getByRole("heading", { name: "Choose your language" })).toBeVisible();
  19  |   await page.getByRole("button", { name: "English" }).click();
  20  | });
  21  | 
  22  | // fixme: not on main: getByRole('tablist') missing in demo export
  23  | test.fixme("step 03 · c-home-guest · guest home shows feed and signup coupon band", async ({ page }) => {
  24  |   await openDemo(page, "/");
  25  |   await expect(page.getByRole("tablist")).toBeVisible();
  26  |   await expect(page.getByText(/welcome coupon|sign up/i).first()).toBeVisible();
  27  | });
  28  | 
  29  | // fixme: not on main: getByRole('tab', { name: 'Women' }) missing in demo export
  30  | test.fixme("step 04 · c-category · categories show vertical main tabs and subcategory grid", async ({ page }) => {
  31  |   await openDemo(page, BROWSE_PATH);
  32  |   await expect(page.getByRole("tab", { name: "Women" })).toBeVisible();
  33  |   await page.getByRole("tab", { name: "Outer" }).click();
  34  |   await expect(page.getByRole("button", { name: "Coats" })).toBeVisible();
  35  | });
  36  | 
  37  | // fixme: not on main: getByRole('tab', { name: 'Outer' }) missing in demo export
  38  | test.fixme("step 05 · c-category-list · category list shows sort options", async ({ page }) => {
  39  |   await openDemo(page, BROWSE_PATH);
  40  |   await page.getByRole("tab", { name: "Outer" }).click();
  41  |   await page.getByRole("button", { name: "Coats" }).click();
  42  |   await page.getByRole("button", { name: /Sort/ }).click();
  43  |   for (const option of ["Recommended", "New", "Popular", "Price"]) {
  44  |     await expect(page.getByRole("menuitem", { name: option })).toBeVisible();
  45  |   }
  46  | });
  47  | 
  48  | // fixme: not on main: getByRole('tab', { name: 'Outer' }) missing in demo export
  49  | test.fixme("step 06 · c-filter-sheet · filter sheet shows my size, free shipping and live result count", async ({ page }) => {
  50  |   await openDemo(page, BROWSE_PATH);
  51  |   await page.getByRole("tab", { name: "Outer" }).click();
  52  |   await page.getByRole("button", { name: "Coats" }).click();
  53  |   await page.getByRole("button", { name: /Filter/ }).click();
  54  |   const sheet = page.getByRole("dialog", { name: "Filter" });
  55  |   await expect(sheet.getByText("My size")).toBeVisible();
  56  |   await expect(sheet.getByRole("checkbox", { name: "Free shipping" })).toBeVisible();
  57  |   await expect(sheet.getByRole("button", { name: /Show \d+ items/ })).toBeVisible();
  58  | });
  59  | 
  60  | // fixme: not on main: getByRole('searchbox') missing in demo export
  61  | test.fixme("step 07 · c-search · search before typing shows recent chips and popular terms", async ({ page }) => {
  62  |   await openDemo(page, SEARCH_PATH);
  63  |   await expect(page.getByRole("searchbox")).toBeVisible();
  64  |   await expect(page.getByText("Recent")).toBeVisible();
  65  |   await expect(page.getByText("Popular in Kovil")).toBeVisible();
  66  | });
  67  | 
  68  | test("step 08 · c-search-results · misspelled search shows one-line typo correction", async ({ page }) => {
  69  |   await openDemo(page, SEARCH_PATH);
> 70  |   await page.getByRole("searchbox").fill("cardigen");
      |                                     ^ Error: locator.fill: Test timeout of 30000ms exceeded.
  71  |   await page.keyboard.press("Enter");
  72  |   await expect(page.getByText('Showing results for "cardigan"')).toBeVisible();
  73  |   await expect(page.getByRole("button", { name: /Search cardigen instead/ })).toBeVisible();
  74  | });
  75  | 
  76  | // fixme: not on main: getByRole('searchbox') missing in demo export
  77  | test.fixme("step 09 · c-search-empty · no results offers similar items and ask-the-community button", async ({ page }) => {
  78  |   await openDemo(page, SEARCH_PATH);
  79  |   await page.getByRole("searchbox").fill("hanbok jacket wool");
  80  |   await page.keyboard.press("Enter");
  81  |   await expect(page.getByRole("heading", { name: "No results" })).toBeVisible();
  82  |   await expect(page.getByRole("button", { name: "Ask the community" })).toBeVisible();
  83  | });
  84  | 
  85  | // fixme: not on main: getByRole('tab', { name: 'Details' }) missing in demo export
  86  | test.fixme("step 10 · c-product · product detail shows Details tab with translated description", async ({ page }) => {
  87  |   await openDemo(page, PRODUCT_PATH);
  88  |   await expect(page.getByRole("tab", { name: "Details" })).toHaveAttribute("aria-selected", "true");
  89  |   await expect(page.getByText(/soft wool-blend coat/i)).toBeVisible();
  90  | });
  91  | 
  92  | // fixme: Korean original view toggle ("See original image") not on main.
  93  | test.fixme("step 11 · c-product-original · product detail Korean original view", async ({ page }) => {
  94  |   await openDemo(page, PRODUCT_PATH);
  95  |   await page.getByRole("button", { name: "See original image" }).click();
  96  |   await expect(page.getByRole("img", { name: /original/i }).first()).toBeVisible();
  97  | });
  98  | 
  99  | // fixme: not on main: getByRole('tab', { name: 'Size' }) missing in demo export
  100 | test.fixme("step 12 · c-product-size · product detail size table shows US size with KR size", async ({ page }) => {
  101 |   await openDemo(page, PRODUCT_PATH);
  102 |   await page.getByRole("tab", { name: "Size" }).click();
  103 |   await expect(page.getByText("KR 55").first()).toBeVisible();
  104 | });
  105 | 
  106 | // fixme: not on main: getByRole('tab', { name: 'Reviews' }) missing in demo export
  107 | test.fixme("step 13 · c-product-reviews · product detail reviews tab", async ({ page }) => {
  108 |   await openDemo(page, PRODUCT_PATH);
  109 |   await page.getByRole("tab", { name: "Reviews" }).click();
  110 |   await expect(page.getByRole("tabpanel").getByText(/review/i).first()).toBeVisible();
  111 | });
  112 | 
  113 | // fixme: OOTD tab on product detail not on main.
  114 | test.fixme("step 14 · c-product-ootd · product detail OOTD tab", async ({ page }) => {
  115 |   await openDemo(page, PRODUCT_PATH);
  116 |   await page.getByRole("tab", { name: "OOTD" }).click();
  117 |   await expect(page.getByRole("tabpanel").getByRole("img").first()).toBeVisible();
  118 | });
  119 | 
```