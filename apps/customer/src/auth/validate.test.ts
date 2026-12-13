import { describe, expect, it } from "vitest";
import { fullAge, isBirthDate, isEmail, isKrMobile, isOtpCode, isPassword, passwordsMatch, isSignupAgeAllowed, passwordRules, safeReturnTo } from "./validate";

const TODAY = new Date(2026, 11, 8); // 2026-12-08

describe("auth validators", () => {
  it("passwordsMatch needs two identical, non-empty entries", () => {
    expect(passwordsMatch("abcdefghij", "abcdefghij")).toBe(true);
    expect(passwordsMatch("abcdefghij", "abcdefghix")).toBe(false);
    expect(passwordsMatch("", "")).toBe(false);
  });

  it("accepts Korean mobile numbers with or without separators", () => {
    expect(isKrMobile("010-1234-5678")).toBe(true);
    expect(isKrMobile("01012345678")).toBe(true);
    expect(isKrMobile("02-123-4567")).toBe(false);
  });

  it("checks email shape, six-digit codes and the password rule (8+ characters, letters and numbers)", () => {
    expect(isEmail("a@b.co")).toBe(true);
    expect(isEmail("nope")).toBe(false);
    expect(isOtpCode("123456")).toBe(true);
    expect(isOtpCode("12345")).toBe(false);
    expect(isPassword("abcdef12")).toBe(true);
    expect(isPassword("abcde12")).toBe(false);
    expect(isPassword("abcdefghij")).toBe(false);
    expect(isPassword("1234567890")).toBe(false);
    expect(isPassword("비밀번호1234")).toBe(true);
    expect(passwordRules("short")).toEqual({ minLength: false, lettersAndNumbers: false });
    expect(passwordRules("longer-words")).toEqual({ minLength: true, lettersAndNumbers: false });
    expect(passwordRules("ab1")).toEqual({ minLength: false, lettersAndNumbers: true });
  });

  it("requires a real calendar date", () => {
    expect(isBirthDate("2000-02-29")).toBe(true);
    expect(isBirthDate("2001-02-29")).toBe(false);
    expect(isBirthDate("2000-1-01")).toBe(false);
  });

  it("counts full years so the birthday must have passed", () => {
    expect(fullAge("2012-12-08", TODAY)).toBe(14);
    expect(fullAge("2012-12-09", TODAY)).toBe(13);
  });

  it("blocks sign-up under 14 and rejects malformed dates", () => {
    expect(isSignupAgeAllowed("2012-12-08", TODAY)).toBe(true);
    expect(isSignupAgeAllowed("2012-12-09", TODAY)).toBe(false);
    expect(isSignupAgeAllowed("2012-13-01", TODAY)).toBe(false);
  });

  it("only follows in-app absolute return paths", () => {
    expect(safeReturnTo("/(shop)/product/1")).toBe("/(shop)/product/1");
    expect(safeReturnTo("//evil.example")).toBe("/(shop)/(tabs)/profile");
    expect(safeReturnTo("https://evil.example")).toBe("/(shop)/(tabs)/profile");
    expect(safeReturnTo(undefined)).toBe("/(shop)/(tabs)/profile");
  });
});
