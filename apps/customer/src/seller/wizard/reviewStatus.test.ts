import { describe, expect, it, vi, beforeEach } from "vitest";
vi.mock("../../api/client", () => ({
  ApiError: class ApiError extends Error {
    constructor(
      readonly status: number,
      readonly code: string,
    ) {
      super(code);
    }
  },
}));
vi.mock("../../api/sellerMoney", () => ({ getMySellerApplication: vi.fn() }));

import { ApiError } from "../../api/client";
import { getMySellerApplication } from "../../api/sellerMoney";
import { fetchReview } from "./reviewStatus";

describe("fetchReview", () => {
  beforeEach(() => vi.mocked(getMySellerApplication).mockReset());

  it("passes an existing application through", async () => {
    vi.mocked(getMySellerApplication).mockResolvedValue({
      id: "a1",
      status: "VERIFYING",
      reviewNote: null,
      submittedAt: "2026-12-01T00:00:00Z",
      updatedAt: "2026-12-01T00:00:00Z",
    } as never);

    await expect(fetchReview("tok")).resolves.toMatchObject({ status: "VERIFYING" });
    expect(getMySellerApplication).toHaveBeenCalledWith("tok");
  });

  it("maps a 404 to NONE so the review step shows not-applied", async () => {
    vi.mocked(getMySellerApplication).mockImplementationOnce(async () => {
      throw new ApiError(404, "NOT_FOUND");
    });

    await expect(fetchReview("tok")).resolves.toEqual({ status: "NONE", reviewNote: null });
  });

  it("rethrows other failures so the review step shows its error state", async () => {
    vi.mocked(getMySellerApplication).mockImplementationOnce(async () => {
      throw new ApiError(500, "INTERNAL");
    });

    await expect(fetchReview("tok")).rejects.toBeInstanceOf(ApiError);
  });
});
