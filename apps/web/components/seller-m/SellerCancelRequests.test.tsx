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

const request = (shipped: boolean) => ({
  id: "req-1",
  orderId: "ord-1",
  reasonCode: "CHANGED_MIND",
  requestedAt: "2026-12-09T00:00:00Z",
  shipped,
});

describe("SellerCancelRequests", () => {
  it("before shipment offers approve only and approves by request id", async () => {
    listSellerCancelRequests.mockResolvedValueOnce([request(false)]).mockResolvedValueOnce([]);
    approveSellerCancelRequest.mockResolvedValue(undefined);
    render(<SellerCancelRequests locale="en" />);

    fireEvent.click(await screen.findByRole("button", { name: "Approve and refund" }));

    expect(screen.queryByRole("button", { name: "Reject request" })).toBeNull();
    await waitFor(() => expect(screen.getByText("No cancel requests.")).toBeTruthy());
    expect(approveSellerCancelRequest).toHaveBeenCalledWith("req-1");
  });

  it("after shipment offers reject only and requires the tracking number", async () => {
    listSellerCancelRequests.mockResolvedValue([request(true)]);
    rejectSellerCancelRequest.mockResolvedValue(undefined);
    render(<SellerCancelRequests locale="en" />);

    fireEvent.click(await screen.findByRole("button", { name: "Reject request" }));
    expect(rejectSellerCancelRequest).not.toHaveBeenCalled();
    expect(screen.queryByRole("button", { name: "Approve and refund" })).toBeNull();

    fireEvent.change(screen.getByLabelText("Tracking number"), { target: { value: " CJ123 " } });
    fireEvent.click(screen.getByRole("button", { name: "Reject request" }));

    await waitFor(() => expect(rejectSellerCancelRequest).toHaveBeenCalledWith("req-1", "CJ123"));
  });

  it("shows an alert when the server refuses the tracking number", async () => {
    listSellerCancelRequests.mockResolvedValue([request(true)]);
    rejectSellerCancelRequest.mockRejectedValue(new Error("422"));
    render(<SellerCancelRequests locale="en" />);

    fireEvent.change(await screen.findByLabelText("Tracking number"), { target: { value: "CJ000" } });
    fireEvent.click(screen.getByRole("button", { name: "Reject request" }));

    await waitFor(() => expect(screen.getByRole("alert")).toBeTruthy());
  });
});
