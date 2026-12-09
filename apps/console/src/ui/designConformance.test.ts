import { readFileSync } from "node:fs";
import { resolve } from "node:path";
import { describe, expect, it } from "vitest";
import { CONSOLE_DEFAULT_LOCALE } from "../i18n";

// Owner rules: white surfaces everywhere, pink (#FF3E8A) only for discount/coupon/selection/pay.
const read = (rel: string) => readFileSync(resolve(__dirname, rel), "utf8");
const PINK_BRAND_CLASS = /text-brand|bg-brand|--color-brand/;

describe("admin console design conformance", () => {
  const css = read("../index.css");

  it("keeps the admin sidebar white with ink text", () => {
    expect(css).toMatch(/--color-console-side: #ffffff;/);
    expect(css).toMatch(/--color-console-side-text: #111111;/);
  });

  it("uses black, not pink, for the active nav item", () => {
    expect(css).toMatch(/--color-console-side-active: #111111;/);
    expect(read("Shell.tsx")).not.toMatch(PINK_BRAND_CLASS);
  });

  it("keeps the wordmark and focus ring off the pink brand token", () => {
    expect(read("KovilWordmark.tsx")).not.toMatch(PINK_BRAND_CLASS);
    expect(css).toMatch(/:focus-visible \{\s*outline: 2px solid var\(--color-ink\);/);
  });

  it("opens the staff console in English", () => {
    expect(CONSOLE_DEFAULT_LOCALE).toBe("en");
  });
});
