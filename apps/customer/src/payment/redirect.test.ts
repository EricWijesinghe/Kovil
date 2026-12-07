import { describe, expect, it } from "vitest";
import { parseConfirmQuery } from "./redirect";

describe("parseConfirmQuery", () => {
  it("accepts a complete Toss success redirect", () => {
    expect(parseConfirmQuery({ paymentKey: "pk_1", orderId: "o-1", amount: "25000" })).toEqual({
      paymentKey: "pk_1", orderId: "o-1", amount: 25000,
    });
  });

  it("rejects non-integer, zero and float amounts", () => {
    for (const amount of ["0", "25000.5", "-1", "1e3", ""]) {
      expect(parseConfirmQuery({ paymentKey: "pk", orderId: "o", amount })).toBeNull();
    }
  });

  it("rejects missing paymentKey or orderId", () => {
    expect(parseConfirmQuery({ orderId: "o", amount: "1000" })).toBeNull();
    expect(parseConfirmQuery({ paymentKey: "pk", amount: "1000" })).toBeNull();
  });
});
