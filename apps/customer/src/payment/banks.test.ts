import { describe, expect, it } from "vitest";
import { TRANSFER_BANKS } from "./banks";

describe("TRANSFER_BANKS", () => {
  it("lists each bank once with a three-digit code", () => {
    const codes = TRANSFER_BANKS.map((b) => b.code);
    expect(new Set(codes).size).toBe(codes.length);
    expect(codes.every((c) => /^\d{3}$/.test(c))).toBe(true);
  });
});
