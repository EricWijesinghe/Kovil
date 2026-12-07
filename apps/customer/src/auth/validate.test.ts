import { describe, expect, it } from "vitest";
import { isEmail, isKrMobile, isOtpCode, isPassword } from "./validate";

describe("auth validators", () => {
  it("accepts Korean mobile numbers with or without separators", () => {
    expect(isKrMobile("010-1234-5678")).toBe(true);
    expect(isKrMobile("01012345678")).toBe(true);
    expect(isKrMobile("02-123-4567")).toBe(false);
  });

  it("checks email shape, six-digit codes and password length", () => {
    expect(isEmail("a@b.co")).toBe(true);
    expect(isEmail("nope")).toBe(false);
    expect(isOtpCode("123456")).toBe(true);
    expect(isOtpCode("12345")).toBe(false);
    expect(isPassword("abcdefgh")).toBe(true);
    expect(isPassword("short")).toBe(false);
  });
});
