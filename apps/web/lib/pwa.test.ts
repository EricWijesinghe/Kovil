import { describe, expect, it } from "vitest";
import {
  REFERRAL_TTL_MS,
  appProductLink,
  decodeReferral,
  encodeReferral,
  isIosSafari,
  parseVisits,
  shouldPromptAddToHome,
  shouldShowOpenApp,
} from "./pwa";

const DAY = 24 * 60 * 60 * 1000;
const NOW = 1_800_000_000_000;

describe("open-in-app banner snooze", () => {
  it("shows when never dismissed", () => expect(shouldShowOpenApp(null, NOW)).toBe(true));
  it("hides for 7 days after dismissal", () => {
    expect(shouldShowOpenApp(String(NOW - 6 * DAY), NOW)).toBe(false);
    expect(shouldShowOpenApp(String(NOW - 7 * DAY), NOW)).toBe(true);
  });
  it("shows the banner when the stored timestamp is corrupt", () => {
    expect(shouldShowOpenApp("not-a-number", NOW)).toBe(true);
  });
});

describe("referral capture", () => {
  it("round-trips a valid code within 30 days", () => {
    const raw = encodeReferral("ABCD2345", NOW);
    expect(decodeReferral(raw, NOW + 29 * DAY)).toBe("ABCD2345");
  });
  it("expires after 30 days", () => {
    const raw = encodeReferral("ABCD2345", NOW);
    expect(decodeReferral(raw, NOW + REFERRAL_TTL_MS)).toBeNull();
  });
  it("rejects malformed codes on write and read", () => {
    expect(encodeReferral("abc", NOW)).toBeNull();
    expect(encodeReferral("ABC<script>", NOW)).toBeNull();
    expect(decodeReferral('{"code":"<x>","savedAt":1}', NOW)).toBeNull();
    expect(decodeReferral("{broken", NOW)).toBeNull();
    expect(decodeReferral(null, NOW)).toBeNull();
  });
});

describe("app link and platform detection", () => {
  it("builds the product deep link", () => expect(appProductLink("demo-01")).toBe("kovil://product/demo-01"));
  it("detects iOS Safari but not iOS Chrome", () => {
    const safari = "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0) AppleWebKit/605.1.15 Version/17.0 Mobile/15E148 Safari/604.1";
    const chrome = safari.replace("Version/17.0", "CriOS/120.0");
    expect(isIosSafari(safari)).toBe(true);
    expect(isIosSafari(chrome)).toBe(false);
    expect(isIosSafari("Mozilla/5.0 (Linux; Android 14)")).toBe(false);
  });
});

describe("add-to-home guidance", () => {
  it("parses visit counts and treats corrupt values as zero", () => {
    expect(parseVisits("3")).toBe(3);
    expect(parseVisits(null)).toBe(0);
    expect(parseVisits("-1")).toBe(0);
    expect(parseVisits("2.5")).toBe(0);
    expect(parseVisits("abc")).toBe(0);
  });
  it("prompts from the second visit only", () => {
    expect(shouldPromptAddToHome(1, false, false)).toBe(false);
    expect(shouldPromptAddToHome(2, false, false)).toBe(true);
  });
  it("never prompts after dismissal or inside the installed app", () => {
    expect(shouldPromptAddToHome(5, true, false)).toBe(false);
    expect(shouldPromptAddToHome(5, false, true)).toBe(false);
  });
});
