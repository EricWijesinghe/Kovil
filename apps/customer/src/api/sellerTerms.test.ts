import { beforeEach, describe, expect, it, vi } from "vitest";

const apiRequest = vi.fn();
vi.mock("./client", () => ({ apiRequest: (...args: unknown[]) => apiRequest(...args) }));

import { agreeSellerTerms } from "./sellerTerms";

describe("agreeSellerTerms", () => {
  beforeEach(() => apiRequest.mockReset());

  it("posts only the two versions the seller was shown", () => {
    agreeSellerTerms("tok", { termsVersion: "1.0", feeNoticeVersion: "1.0" });

    expect(apiRequest).toHaveBeenCalledWith("/v1/seller/terms/agreements", {
      method: "POST",
      token: "tok",
      body: { termsVersion: "1.0", feeNoticeVersion: "1.0" },
    });
  });
});
