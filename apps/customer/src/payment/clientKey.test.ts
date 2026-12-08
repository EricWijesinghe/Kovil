import { describe, expect, it } from "vitest";
import { pickTossClientKey } from "./clientKey";

describe("pickTossClientKey", () => {
  it("prefers the runtime public config key", () => {
    expect(pickTossClientKey("test_ck_runtime", "test_ck_build", "test_ck_server")).toBe("test_ck_runtime");
  });

  it("falls back to build config when runtime is unset or blank", () => {
    expect(pickTossClientKey(undefined, "test_ck_build", undefined)).toBe("test_ck_build");
    expect(pickTossClientKey("  ", "test_ck_build", undefined)).toBe("test_ck_build");
  });

  it("uses the server checkout key last", () => {
    expect(pickTossClientKey(undefined, "", "test_ck_server")).toBe("test_ck_server");
  });

  it("refuses when no key is known", () => {
    expect(() => pickTossClientKey(undefined, "", " ")).toThrow("TOSS_CLIENT_KEY_MISSING");
  });
});
