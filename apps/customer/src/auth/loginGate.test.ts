import { describe, expect, it } from "vitest";
import { signInHref, signUpHref } from "./loginGate";

describe("login gate routes", () => {
  it("returns bare sign-in when no return target is given", () => {
    expect(signInHref()).toBe("/(auth)/sign-in");
    expect(signUpHref()).toBe("/(auth)/sign-up");
  });

  it("carries the return target as a param on both auth routes", () => {
    expect(signInHref("/product/42")).toEqual({ pathname: "/(auth)/sign-in", params: { returnTo: "/product/42" } });
    expect(signUpHref("/community/post/7")).toEqual({ pathname: "/(auth)/sign-up", params: { returnTo: "/community/post/7" } });
  });
});
