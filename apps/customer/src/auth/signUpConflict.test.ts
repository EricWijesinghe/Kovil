import { describe, expect, it } from "vitest";
import { takenMethod } from "./signUpConflict";

describe("takenMethod", () => {
  it("maps the Kakao-only conflict to kakao", () => {
    expect(takenMethod("EMAIL_TAKEN_KAKAO")).toBe("kakao");
  });
  it("maps the password conflict to password", () => {
    expect(takenMethod("EMAIL_TAKEN")).toBe("password");
  });
  it("ignores other errors", () => {
    expect(takenMethod("CODE_INVALID")).toBeNull();
    expect(takenMethod(undefined)).toBeNull();
  });
});
