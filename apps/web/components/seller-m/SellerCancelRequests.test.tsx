// @vitest-environment jsdom
import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";

const listSellerCancelRequests = vi.fn();
const approveSellerCancelRequest = vi.fn();
const rejectSellerCancelRequest = vi.fn();
vi.mock("@/lib/seller/mobile/api", () => ({
  listSellerCancelRequests: () => listSellerCancelRequests(),
  approveSellerCancelRequest: (...args: unknown[]) => approveSellerCancelRequest(...args),
  rejectSellerCancelRequest: (...args: unknown[]) => rejectSellerCancelRequest(...args),
}));

const { SellerCancelRequests } = await import("./SellerCancelRequests");

afterEach(() => {
  cleanup();
  vi.resetAllMocks();
});

const request = { id: "req-1", orderId: "ord-1", reasonCode: "CHANGED_MIND", requestedAt: "2026-12-09T00:00:00Z" };

describe("SellerCancelRequests", () => {
  it("approves by request id and reloads the pending list", async () => {
    listSellerCancelRequests.mockResolvedValueOnce([request]).mockResolvedValueOnce([]);
    approveSellerCancelRequest.mockResolvedValue(undefined);
    render(<SellerCancelRequests locale="en" />);

    fireEvent.click(await screen.findByRole("button", { name: "Approve and refund" }));

    await waitFor(() => expect(screen.getByText("No cancel requests.")).toBeTruthy());
    expect(approveSellerCancelRequest).toHaveBeenCalledWith("req-1");
  });

  it("rejects by request id and shows an alert when the server refuses", async () => {
    listSellerCancelRequests.mockResolvedValue([request]);
    rejectSellerCancelRequest.mockRejectedValue(new Error("409"));
    render(<SellerCancelRequests locale="en" />);

    fireEvent.click(await screen.findByRole("button", { name: "Reject request" }));

    await waitFor(() => expect(screen.getByRole("alert")).toBeTruthy());
    expect(rejectSellerCancelRequest).toHaveBeenCalledWith("req-1");
  });
});
