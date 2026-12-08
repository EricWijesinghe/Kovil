import { describe, expect, it } from "vitest";
import { checkoutErrorKey } from "./checkoutError";

describe("checkoutErrorKey", () => {
  it("shows the setup state when the server reports Toss is not configured", () => {
    expect(checkoutErrorKey({ status: 503, code: "PAYMENTS_NOT_CONFIGURED" })).toBe("order.paymentsSettingUp");
  });

  it("shows the setup state when the client has no key to open the widget", () => {
    expect(checkoutErrorKey(new Error("TOSS_CLIENT_KEY_MISSING"))).toBe("order.paymentsSettingUp");
  });

  it("keeps the native notice for in-app payment", () => {
    expect(checkoutErrorKey(new Error("NATIVE_UNSUPPORTED"))).toBe("order.nativePaymentPending");
  });

  it("falls back to the generic error for anything else", () => {
    expect(checkoutErrorKey({ status: 422, code: "CART_EMPTY" })).toBe("order.checkoutError");
    expect(checkoutErrorKey(undefined)).toBe("order.checkoutError");
    expect(checkoutErrorKey("boom")).toBe("order.checkoutError");
  });
});
