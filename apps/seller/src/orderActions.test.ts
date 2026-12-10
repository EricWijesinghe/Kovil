import { describe, expect, it } from "vitest";
import { SellerApiError } from "./apiError";
import { CLIENT_ERROR_CODE, errorCode, failedIds, runPerOrder } from "./orderActions";

describe("errorCode", () => {
  it("passes through the server problem code", () => {
    expect(errorCode(new SellerApiError(409, "ORDER_STATE_CONFLICT"))).toBe("ORDER_STATE_CONFLICT");
  });

  it("reports anything else as a client error code", () => {
    expect(errorCode(new TypeError("fetch failed"))).toBe(CLIENT_ERROR_CODE);
  });
});

describe("runPerOrder", () => {
  it("keeps going after one order fails and reports each outcome", async () => {
    const results = await runPerOrder(["a", "b", "c"], async (id) => {
      if (id === "b") throw new SellerApiError(409, "ORDER_STATE_CONFLICT");
    });

    expect(results).toEqual([
      { id: "a", ok: true },
      { id: "b", ok: false, code: "ORDER_STATE_CONFLICT" },
      { id: "c", ok: true },
    ]);
    expect(failedIds(results)).toEqual(["b"]);
  });
});
