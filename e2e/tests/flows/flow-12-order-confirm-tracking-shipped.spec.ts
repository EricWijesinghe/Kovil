import { test } from "@playwright/test";

// Flow 12 (proto-flows.en.md): order confirmation → tracking number → shipped.
// Prototype screens: seller center (s-*) and the buyer order detail (c-order-shipped).
// On origin/main these screens exist only in the Expo app (apps/customer: (seller) and (shop) routes).
// e2e.yml serves no Expo web build, so Playwright cannot reach them yet.

const EXPO_ONLY = "screen exists only in the Expo app (apps/customer); no web target in e2e.yml, Maestro territory";
const NO_SCREEN = "AlimTalk preview screen not on origin/main";

test.describe("flow 12: order confirmation → tracking number → shipped", () => {
  test("step 1: AlimTalk for a new order links to the order list", async () => {
    test.fixme(true, NO_SCREEN);
  });

  test("step 2: today's tasks shows ship-by count and the invoice-entry link", async () => {
    test.fixme(true, EXPO_ONLY);
  });

  test("step 3: confirming an order moves it to Preparing and blocks instant cancel", async () => {
    test.fixme(true, EXPO_ONLY);
  });

  test("step 4: tracking entry accepts courier + number and marks the order Shipped", async () => {
    test.fixme(true, EXPO_ONLY);
  });

  test("step 5: invalid tracking number is refused with the reason on the row", async () => {
    test.fixme(true, EXPO_ONLY);
  });

  test("step 6: buyer order detail shows Shipped with carrier, tracking number and Track button", async () => {
    test.fixme(true, EXPO_ONLY);
  });
});
