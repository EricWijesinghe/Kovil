import { describe, expect, it } from "vitest";
import { buildShareUrl } from "./shareUrl";

describe("buildShareUrl (C-30)", () => {
  it("builds the canonical product URL without a referral code", () => {
    expect(buildShareUrl({ webOrigin: "https://kovil.style", locale: "en", productId: "demo-01" })).toBe(
      "https://kovil.style/en/products/demo-01",
    );
  });

  it("appends the referral code as ?ref=", () => {
    expect(
      buildShareUrl({ webOrigin: "https://kovil.style", locale: "en", productId: "demo-01", referralCode: "ABCD2345" }),
    ).toBe("https://kovil.style/en/products/demo-01?ref=ABCD2345");
  });

  it("strips trailing slashes from the origin and encodes path and query parts", () => {
    expect(
      buildShareUrl({ webOrigin: "https://kovil.style//", locale: "zh-Hans", productId: "a/b", referralCode: "X&Y" }),
    ).toBe("https://kovil.style/zh-Hans/products/a%2Fb?ref=X%26Y");
  });
});
