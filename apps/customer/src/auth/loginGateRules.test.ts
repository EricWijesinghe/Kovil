import { describe, expect, it } from "vitest";
import { gateTarget, kakaoAuthorizeUrl, kakaoReturnTo, maskEmail } from "./loginGateRules";

describe("gateTarget", () => {
  it("proceeds when a session token exists", () => {
    expect(gateTarget("tok", "/cart")).toEqual({ kind: "proceed" });
  });

  it("prompts guests and keeps a safe returnTo", () => {
    expect(gateTarget(undefined, "/(shop)/product/7")).toEqual({ kind: "prompt", returnTo: "/(shop)/product/7" });
  });

  it("drops external or protocol-relative returnTo values", () => {
    expect(gateTarget(undefined, "https://evil.example")).toEqual({ kind: "prompt", returnTo: undefined });
    expect(gateTarget(undefined, "//evil.example")).toEqual({ kind: "prompt", returnTo: undefined });
  });
});

describe("kakaoAuthorizeUrl", () => {
  it("carries returnTo in the OAuth state so the callback lands back on the guest's screen", () => {
    const url = kakaoAuthorizeUrl("cid", "kovil://auth/kakao", "/cart?x=1");
    expect(url.startsWith("https://kauth.kakao.com/oauth/authorize?")).toBe(true);
    const q = new URLSearchParams(url.split("?")[1]);
    expect(q.get("client_id")).toBe("cid");
    expect(q.get("redirect_uri")).toBe("kovil://auth/kakao");
    expect(q.get("response_type")).toBe("code");
    expect(q.get("state")).toBe("/cart?x=1");
  });

  it("omits state when there is nothing to return to", () => {
    expect(kakaoAuthorizeUrl("cid", "kovil://auth/kakao")).not.toContain("state=");
  });
});

describe("kakaoReturnTo", () => {
  it("returns a safe path from the state or the profile fallback", () => {
    expect(kakaoReturnTo("/cart")).toBe("/cart");
    expect(kakaoReturnTo("https://evil.example")).toBe("/(shop)/(tabs)/profile");
    expect(kakaoReturnTo(undefined)).toBe("/(shop)/(tabs)/profile");
  });
});

describe("maskEmail", () => {
  it("keeps the first six local characters and the domain (prototype mia.tr••@gmail.com)", () => {
    expect(maskEmail("mia.tran@gmail.com")).toBe("mia.tr••@gmail.com");
  });

  it("always hides at least two characters of a short local part", () => {
    expect(maskEmail("ab@x.io")).toBe("••@x.io");
    expect(maskEmail("abcd@x.io")).toBe("ab••@x.io");
  });

  it("returns the input trimmed when it is not an email", () => {
    expect(maskEmail("  nope ")).toBe("nope");
  });
});
