import { describe, expect, it } from "vitest";
import { failReasonKey } from "./failReason";

describe("failReasonKey", () => {
  it("maps a leaving-the-window code to the canceled reason, not a declined one", () => {
    expect(failReasonKey("PAY_PROCESS_CANCELED")).toBe("payment.fail.reason.canceled");
    expect(failReasonKey("PAY_PROCESS_ABORTED")).toBe("payment.fail.reason.canceled");
  });

  it("maps limit, expiry and password codes to their reasons", () => {
    expect(failReasonKey("EXCEED_MAX_DAILY_PAYMENT_COUNT")).toBe("payment.fail.reason.limit");
    expect(failReasonKey("INVALID_CARD_EXPIRATION")).toBe("payment.fail.reason.expired");
    expect(failReasonKey("INVALID_PASSWORD")).toBe("payment.fail.reason.password");
  });

  it("falls back to the declined reason for missing or unknown codes", () => {
    expect(failReasonKey(null)).toBe("payment.fail.reason.declined");
    expect(failReasonKey(undefined)).toBe("payment.fail.reason.declined");
    expect(failReasonKey("SOME_RAW_PG_TEXT")).toBe("payment.fail.reason.declined");
  });
});
