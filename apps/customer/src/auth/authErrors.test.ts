import { describe, expect, it } from "vitest";
import { isPasswordFieldError, isTakenCode, takenAction } from "./authErrors";

describe("authErrors", () => {
  it("puts wrong-password and lockout under the password field", () => {
    expect(isPasswordFieldError("INVALID_CREDENTIALS")).toBe(true);
    expect(isPasswordFieldError("ACCOUNT_LOCKED")).toBe(true);
    expect(isPasswordFieldError("EMAIL_INVALID")).toBe(false);
  });

  it("recognises the cross-method sign-up conflicts only", () => {
    expect(isTakenCode("EMAIL_TAKEN_KAKAO")).toBe(true);
    expect(isTakenCode("EMAIL_TAKEN_EMAIL_CODE")).toBe(true);
    expect(isTakenCode("EMAIL_TAKEN")).toBe(false);
  });

  it("offers the login the existing account uses", () => {
    expect(takenAction("EMAIL_TAKEN_KAKAO")).toBe("kakao");
    expect(takenAction("EMAIL_TAKEN_EMAIL_CODE")).toBe("emailCode");
  });
});
