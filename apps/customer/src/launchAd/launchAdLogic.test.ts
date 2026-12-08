import { describe, expect, it } from "vitest";
import {
  dayKey,
  isCheckoutRoute,
  isHiddenToday,
  isSafeCreative,
  launchPath,
  secondsRemaining,
  type LaunchResponse,
} from "./launchAdLogic";

const creative: LaunchResponse = {
  adId: "6f1d2c1e-0000-4000-8000-000000000001",
  mediaKind: "IMAGE",
  mediaUrl: "https://cdn.example.com/launch.jpg",
  ctaDeepLink: "kovil://deals",
  countdownSeconds: 3,
};

describe("isCheckoutRoute", () => {
  it("blocks checkout and its children only", () => {
    expect(isCheckoutRoute("/checkout")).toBe(true);
    expect(isCheckoutRoute("/checkout/virtual-account")).toBe(true);
    expect(isCheckoutRoute("/checkoutx")).toBe(false);
    expect(isCheckoutRoute("/")).toBe(false);
  });
});

describe("opt-out for today", () => {
  it("hides only on the same local day", () => {
    const now = new Date(2026, 5, 1, 9, 0);
    expect(isHiddenToday(dayKey(now), now)).toBe(true);
    expect(isHiddenToday(dayKey(new Date(2026, 5, 2, 0, 1)), now)).toBe(false);
    expect(isHiddenToday(null, now)).toBe(false);
  });
});

describe("secondsRemaining", () => {
  it("counts down and floors at zero", () => {
    expect(secondsRemaining(0, 0, 3)).toBe(3);
    expect(secondsRemaining(0, 1_500, 3)).toBe(2);
    expect(secondsRemaining(0, 9_000, 3)).toBe(0);
  });
});

describe("isSafeCreative", () => {
  it("accepts https images with kovil deep links", () => {
    expect(isSafeCreative(creative)).toBe(true);
  });

  it("rejects http media, foreign schemes and video", () => {
    expect(isSafeCreative({ ...creative, mediaUrl: "http://cdn.example.com/a.jpg" })).toBe(false);
    expect(isSafeCreative({ ...creative, ctaDeepLink: "javascript:alert(1)" })).toBe(false);
    expect(isSafeCreative({ ...creative, mediaKind: "VIDEO" })).toBe(false);
  });
});

describe("launchPath", () => {
  it("builds the query with optional app version omitted when unknown", () => {
    const path = launchPath({
      locale: "ko",
      platform: "IOS",
      deviceId: "6f1d2c1e-0000-4000-8000-000000000002",
      installedAt: "2026-06-01T00:00:00.000Z",
    });
    expect(path.startsWith("/v1/ads/launch?")).toBe(true);
    expect(path).not.toContain("appVersion");
    expect(path).toContain("platform=IOS");
  });
});
