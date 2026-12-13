import { readFileSync } from "node:fs";
import { describe, expect, it } from "vitest";

// Design rule (company design-fix DF P3, coverage c-pwa-product): no glass, blur or shadows; white content backgrounds.
const files = ["app/globals.css", "app/[locale]/(seller-mobile)/seller-mobile.css"];
const css = (f: string) => readFileSync(new URL(`../${f}`, import.meta.url), "utf8");

describe.each(files)("%s stays flat", (file) => {
  it("has no backdrop blur", () => {
    expect(css(file)).not.toMatch(/backdrop-filter/);
  });

  it("has no drop or inset shadows", () => {
    const shadows = css(file).match(/box-shadow:[^;]*;/g) ?? [];
    expect(shadows.filter((s) => !/box-shadow:\s*none;/.test(s))).toEqual([]);
  });

  it("has no blur filters, water filter or aqua backdrop", () => {
    expect(css(file)).not.toMatch(/filter:\s*(blur|drop-shadow|url\(#k-water)/);
    expect(css(file)).not.toMatch(/text-shadow/);
    expect(css(file)).not.toMatch(/\.k-aqua/);
  });
});
