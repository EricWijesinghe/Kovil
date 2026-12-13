import { describe, expect, it } from "vitest";
import { FAIL_ALTERNATIVES, failReason, otherReasons } from "./failReason";

describe("failReason", () => {
  it("maps card-company refusals to the overseas-blocked reason", () => {
    expect(failReason("REJECT_CARD_COMPANY")).toBe("overseasBlocked");
  });

  it("maps limits, expiry, cancel and refusals", () => {
    expect(failReason("EXCEED_MAX_DAILY_PAYMENT_AMOUNT")).toBe("limit");
    expect(failReason("NOT_ENOUGH_BALANCE")).toBe("limit");
    expect(failReason("INVALID_CARD_EXPIRATION")).toBe("expired");
    expect(failReason("PAY_PROCESS_CANCELED")).toBe("canceled");
    expect(failReason("REJECT_ACCOUNT_PAYMENT")).toBe("declined");
  });

  it("treats any authentication code as a 3-D Secure failure", () => {
    expect(failReason("FAILED_3DS_AUTHENTICATION")).toBe("threeDs");
    expect(failReason("INVALID_AUTHORIZE_AUTH")).toBe("threeDs");
  });

  it("falls back to other for unknown or missing codes", () => {
    expect(failReason("SOMETHING_NEW")).toBe("other");
    expect(failReason(undefined)).toBe("other");
    expect(failReason("")).toBe("other");
  });
});

describe("otherReasons", () => {
  it("lists limit, 3-D Secure, expired and no-code, minus the reason already shown", () => {
    expect(otherReasons("overseasBlocked")).toEqual(["limit", "threeDs", "expired", "noCode"]);
    expect(otherReasons("limit")).toEqual(["threeDs", "expired", "noCode"]);
  });
});

describe("FAIL_ALTERNATIVES", () => {
  it("offers another card, a Korean card and bank transfer, in that order", () => {
    expect(FAIL_ALTERNATIVES).toEqual(["OVERSEAS_CARD", "KOREAN_CARD", "BANK_TRANSFER"]);
  });
});
