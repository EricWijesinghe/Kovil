import { describe, expect, it, vi } from "vitest";

vi.mock("react-native", () => ({ I18nManager: { isRTL: false, allowRTL: () => undefined, forceRTL: () => undefined }, Platform: { OS: "ios" } }));

import { BUILTIN, LOADERS } from "./index";

// Keys the order cancel, refund and checkout-done screens render. Each must resolve in en and ko.
const ORDER_COPY_KEYS = [
  "c2.cancel.title",
  "c2.cancel.reason.CHANGE_OF_MIND",
  "c2.cancel.reason.WRONG_OPTION",
  "c2.cancel.reason.FOUND_BETTER_PRICE",
  "c2.cancel.reason.OTHER",
  "c2.cancel.refundLine",
  "c2.cancel.error",
  "c2.cancel.keep",
  "c2.cancel.doneTitle",
  "c2.cancel.cancelNo",
  "c2.cancel.refundNotice",
  "c2.cancel.done",
  "order.refund.doneTitle",
  "order.refund.doneAmount",
  "order.refund.doneNote",
  "order.refund.missingLink",
  "orderDone.title",
  "orderDone.total",
  "orderDone.receiptSent",
  "orderDone.shipBy",
  "orderDone.pushTitle",
  "orderDone.pushBody",
  "orderDone.pushAllow",
  "orderDone.pushLater",
];

describe("order cancel, refund and done copy", () => {
  for (const locale of ["en", "ko"] as const) {
    it(`resolves every order copy key in ${locale}`, async () => {
      // Korean is a lazy chunk (web bundle budget), so it is loaded here rather than read from BUILTIN.
      const dict = locale === "en" ? (BUILTIN.en ?? {}) : (await LOADERS.ko!()).default;
      const missing = ORDER_COPY_KEYS.filter((key) => !dict[key]);
      expect(missing).toEqual([]);
    });
  }
});
