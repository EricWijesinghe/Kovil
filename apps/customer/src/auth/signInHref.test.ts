import { describe, expect, it } from "vitest";
import { authHref, signInHref } from "./signInHref";
import { safeReturnTo } from "./validate";

describe("signInHref", () => {
  it("carries the guest's screen as an encoded returnTo", () => {
    const href = signInHref("/community/post/42");
    expect(href).toBe("/(auth)/sign-in?returnTo=%2Fcommunity%2Fpost%2F42");
  });

  it("encodes query strings so they stay inside the returnTo value", () => {
    expect(signInHref("/cart?step=2&x=1")).toContain("returnTo=%2Fcart%3Fstep%3D2%26x%3D1");
  });

  it("returns to the same path once decoded, and never to an external URL", () => {
    const decoded = decodeURIComponent(signInHref("/cart").split("returnTo=")[1] ?? "");
    expect(safeReturnTo(decoded)).toBe("/cart");
    expect(safeReturnTo(decodeURIComponent(signInHref("https://evil.example").split("returnTo=")[1] ?? ""))).toBe(
      "/(shop)/(tabs)/profile",
    );
  });
});

describe("authHref", () => {
  it("keeps returnTo when switching between sign-in and sign-up", () => {
    expect(authHref("sign-up", "/cart")).toBe("/(auth)/sign-up?returnTo=%2Fcart");
    expect(authHref("sign-in")).toBe("/(auth)/sign-in");
  });
});
