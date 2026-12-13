import { describe, expect, it } from "vitest";
import { TRANSFER_BANKS, isTransferBank } from "./banks";

describe("TRANSFER_BANKS", () => {
  it("lists the prototype banks in order, each once", () => {
    expect(TRANSFER_BANKS.map((b) => b.label)).toEqual(["KB", "Shinhan", "Woori", "Hana", "NH", "Kakao", "Toss", "IBK"]);
    const codes = TRANSFER_BANKS.map((b) => b.code);
    expect(new Set(codes).size).toBe(codes.length);
  });

  it("recognises only listed bank codes", () => {
    expect(isTransferBank("KOOKMIN")).toBe(true);
    expect(isTransferBank("NOPE")).toBe(false);
    expect(isTransferBank(null)).toBe(false);
  });
});
