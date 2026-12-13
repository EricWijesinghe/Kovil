import { describe, expect, it } from "vitest";
import {
  OPEN_APP_SNOOZE_MS,
  appProductLink,
  isIosSafari,
  isMobileWeb,
  nextVisitCount,
  openAppProductId,
  shouldOfferAddToHome,
  shouldShowOpenApp,
} from "./pwaRules";

const IPHONE = "Mozilla/5.0 (iPhone; CPU iPhone OS 18_0 like Mac OS X) AppleWebKit/605.1.15 Version/18.0 Mobile/15E148 Safari/604.1";
const ANDROID = "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 Chrome/131.0 Mobile Safari/537.36";
const DESKTOP = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131.0 Safari/537.36";

describe("shouldShowOpenApp", () => {
  it("shows until closed, then hides for 7 days (prototype c-pwa-product)", () => {
    expect(shouldShowOpenApp(null, 1_000)).toBe(true);
    expect(shouldShowOpenApp("1000", 1_000 + OPEN_APP_SNOOZE_MS - 1)).toBe(false);
    expect(shouldShowOpenApp("1000", 1_000 + OPEN_APP_SNOOZE_MS)).toBe(true);
    expect(shouldShowOpenApp("garbage", 5)).toBe(true);
  });
});

describe("openAppProductId", () => {
  it("returns the product id on a product route only", () => {
    expect(openAppProductId("/product/p-42")).toBe("p-42");
    expect(openAppProductId("/product/p-42/")).toBe("p-42");
    expect(openAppProductId("/cart")).toBeNull();
    expect(openAppProductId("/product")).toBeNull();
  });
});

describe("appProductLink", () => {
  it("builds the app scheme link", () => {
    expect(appProductLink("a b")).toBe("kovil://product/a%20b");
  });
});

describe("isMobileWeb / isIosSafari", () => {
  it("detects phones", () => {
    expect(isMobileWeb(IPHONE)).toBe(true);
    expect(isMobileWeb(ANDROID)).toBe(true);
    expect(isMobileWeb(DESKTOP)).toBe(false);
  });

  it("detects iOS Safari, not Chrome on iOS", () => {
    expect(isIosSafari(IPHONE)).toBe(true);
    expect(isIosSafari(IPHONE.replace("Version/18.0", "CriOS/131.0"))).toBe(false);
    expect(isIosSafari(ANDROID)).toBe(false);
  });
});

describe("nextVisitCount", () => {
  it("counts a visit once per browser session", () => {
    expect(nextVisitCount(null, false)).toBe(1);
    expect(nextVisitCount("1", false)).toBe(2);
    expect(nextVisitCount("2", true)).toBe(2);
    expect(nextVisitCount("x", false)).toBe(1);
  });
});

describe("shouldOfferAddToHome", () => {
  const base = { mobileWeb: true, standalone: false, dismissed: false, visits: 1, firstOrderJustPlaced: false };

  it("offers from the second visit (c-pwa-a2hs)", () => {
    expect(shouldOfferAddToHome(base)).toBe(false);
    expect(shouldOfferAddToHome({ ...base, visits: 2 })).toBe(true);
  });

  it("offers right after the first order even on the first visit", () => {
    expect(shouldOfferAddToHome({ ...base, firstOrderJustPlaced: true })).toBe(true);
  });

  it("never inside the installed PWA, on desktop or after Later", () => {
    expect(shouldOfferAddToHome({ ...base, visits: 3, standalone: true })).toBe(false);
    expect(shouldOfferAddToHome({ ...base, visits: 3, mobileWeb: false })).toBe(false);
    expect(shouldOfferAddToHome({ ...base, visits: 3, dismissed: true })).toBe(false);
  });

  it("still offers after the first order when only the visit prompt was dismissed", () => {
    expect(shouldOfferAddToHome({ ...base, dismissed: true, firstOrderJustPlaced: true })).toBe(true);
  });
});
