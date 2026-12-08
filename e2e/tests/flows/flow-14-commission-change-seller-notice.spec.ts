import { test } from "@playwright/test";

// Flow 14 (proto-flows.en.md): scheduled commission increase → seller notice.
// Admin fee screens (a-fee, a-payfee, a-fee-confirm) do not exist in the apps/console router on origin/main.
// Seller notices and settlement (s-notices, s-settle) exist only in the Expo app (apps/customer).

const FEE_SCREEN_MISSING = "fee-rate screens not in apps/console router on origin/main";
const SELLER_CENTER_ONLY = "seller-side screen exists only in the Expo app (apps/customer); no web target in e2e.yml";

test.describe("flow 14: commission increase scheduled → seller notice", () => {
  test("step 1: sales commission by category; increases only selectable 30+ days after the effective date", async () => {
    test.fixme(true, FEE_SCREEN_MISSING);
  });

  test("step 2: saving a rate change shows a notice preview and sends the seller notice and AlimTalk", async () => {
    test.fixme(true, FEE_SCREEN_MISSING);
  });

  test("step 3: payment commission by payment method; overseas card always charged separately", async () => {
    test.fixme(true, FEE_SCREEN_MISSING);
  });

  test("step 4: seller notices list the fee change with its effective date", async () => {
    test.fixme(true, SELLER_CENTER_ONLY);
  });

  test("step 5: settlement shows per-order sales and payment commission at the rate on the order date", async () => {
    test.fixme(true, SELLER_CENTER_ONLY);
  });
});
