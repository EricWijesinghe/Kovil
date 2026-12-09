# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: flows\product-translation-toggle.spec.ts >> Details toggles between translated text and the Korean original
- Location: tests\flows\product-translation-toggle.spec.ts:9:1

# Error details

```
Test timeout of 30000ms exceeded.
```

```
Error: locator.click: Test timeout of 30000ms exceeded.
Call log:
  - waiting for getByRole('button', { name: 'Translated · See original' })

```

# Page snapshot

```yaml
- generic [ref=e12]:
  - generic [ref=e16]:
    - generic [ref=e17]:
      - button "Back" [ref=e18] [cursor=pointer]:
        - generic [ref=e19]: 
      - button "Share" [ref=e22] [cursor=pointer]:
        - generic [ref=e23]: 
    - generic [ref=e26]:
      - generic [ref=e28]:
        - img "Washed Linen Shirt image 1 of 2" [ref=e31]
        - img "Washed Linen Shirt image 2 of 2" [ref=e36]
      - generic [ref=e42]: 1 / 2
    - generic [ref=e43]:
      - generic "BEST" [ref=e45]
      - generic [ref=e50]: Hanok Thread
      - generic [ref=e51]: Washed Linen Shirt
      - generic "₩39,900" [ref=e52]: ₩52,000
      - button "Coupon" [ref=e55] [cursor=pointer]:
        - generic [ref=e57]:
          - generic [ref=e58]: 
          - generic [ref=e59]: Coupon
      - generic "Seller information" [ref=e60]:
        - generic [ref=e61]: Sold by Hanok Thread
        - generic [ref=e62]: "Representative: Kim Seo-yeon · Business registration no.: 000-00-00001"
        - generic [ref=e63]: "Mail-order sales no.: 2026-서울강남-0001 · help@example.invalid"
    - generic [ref=e64]:
      - generic [ref=e65]:
        - generic [ref=e66]: Size
        - generic [ref=e67]:
          - button "S" [ref=e68] [cursor=pointer]
          - button "M · Sold out" [ref=e72] [cursor=pointer]
          - button "L" [ref=e76] [cursor=pointer]
        - generic [ref=e80]: Colour
        - button "Oat" [ref=e82] [cursor=pointer]
      - generic [ref=e86]: 4 left
      - button "Size chart" [ref=e88] [cursor=pointer]:
        - generic [ref=e90]:
          - generic [ref=e91]: 
          - generic [ref=e92]: Size chart
    - generic [ref=e93]:
      - generic [ref=e94]:
        - generic [ref=e95]: pdp.details
        - button "pdp.chip.translated" [ref=e96] [cursor=pointer]
      - generic [ref=e101]: An easy-fit piece in soft fabric.
    - generic [ref=e102]:
      - generic [ref=e103]: Reviews
      - generic [ref=e104]: No reviews yet.
      - button "Write a review" [ref=e105] [cursor=pointer]:
        - generic [ref=e107]:
          - generic [ref=e108]: 
          - generic [ref=e109]: Write a review
    - generic "Questions & answers" [ref=e110]:
      - generic [ref=e112]: No questions yet. Ask the seller anything about this product.
      - button "Ask a question" [ref=e113] [cursor=pointer]:
        - generic [ref=e115]:
          - generic [ref=e116]: 
          - generic [ref=e117]: Ask a question
    - generic [ref=e118]: "Fit: Regular"
  - generic [ref=e120]:
    - generic [ref=e121]:
      - generic "₩39,900" [ref=e122]: ₩52,000
      - generic "shop.shipEstimateA11y" [ref=e125]: Shipping ₩3,000 · Ships in 1–3 business days
    - button "Add to cart" [ref=e127] [cursor=pointer]
```

# Test source

```ts
  1  | import { expect, test } from "@playwright/test";
  2  | 
  3  | // C-23 / C-24: Details shows the translated text by default; the Translated chip switches to the Korean original.
  4  | // Runs on the customer demo export (mock data), opt-in with the flows project (FLOWS_E2E).
  5  | 
  6  | const TRANSLATED = "An easy-fit piece in soft fabric.";
  7  | const ORIGINAL = "부드러운 소재의 편한 핏 상품입니다.";
  8  | 
  9  | test("Details toggles between translated text and the Korean original", async ({ page }) => {
  10 |   await page.goto("/product/p-linen-shirt");
  11 | 
  12 |   await expect(page.getByText(TRANSLATED)).toBeVisible();
> 13 |   await page.getByRole("button", { name: "Translated · See original" }).click();
     |                                                                         ^ Error: locator.click: Test timeout of 30000ms exceeded.
  14 | 
  15 |   await expect(page.getByText(ORIGINAL)).toBeVisible();
  16 |   await expect(page.getByText(TRANSLATED)).toHaveCount(0);
  17 | 
  18 |   await page.getByRole("button", { name: "Original · See English" }).click();
  19 |   await expect(page.getByText(TRANSLATED)).toBeVisible();
  20 | });
  21 | 
```