import { describe, expect, it } from "vitest";
import { en } from "./en";
import { ko } from "./ko";
import { format, groupDigits, translate, translateCode } from "./translate";

describe("translate", () => {
  it("defaults to Korean copy and fills variables", () => {
    expect(translate("ko", "dash.asOf", { time: "15:40" })).toBe("15:40 기준");
    expect(translate("en", "c.count", { n: 3 })).toBe("3");
  });

  it("keeps unknown placeholders visible", () => {
    expect(format("{a} {b}", { a: 1 })).toBe("1 {b}");
  });

  it("has the same keys and placeholders in both locales", () => {
    expect(Object.keys(en).sort()).toEqual(Object.keys(ko).sort());
    const vars = (s: string) => [...s.matchAll(/\{(\w+)\}/g)].map((m) => m[1]).sort();
    for (const key of Object.keys(ko) as (keyof typeof ko)[])
      expect(vars(en[key]), key).toEqual(vars(ko[key]));
  });

  it("falls back to the raw code for unknown statuses", () => {
    expect(translateCode("ko", "seller.status.", "APPROVED")).toBe("승인");
    expect(translateCode("ko", "seller.status.", "NEW_STATE")).toBe("NEW_STATE");
  });

  it("groups digits", () => {
    expect(groupDigits(48210400)).toBe("48,210,400");
    expect(groupDigits(0)).toBe("0");
  });
});
