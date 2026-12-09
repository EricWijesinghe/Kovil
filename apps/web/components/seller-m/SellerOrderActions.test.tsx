// @vitest-environment jsdom
import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import type { SellerOrder } from "@/lib/seller/mobile/api";

const soldOutSellerOrder = vi.fn();
const rejectSellerCancelRequest = vi.fn();
vi.mock("@/lib/seller/mobile/api", () => ({
  soldOutSellerOrder: (...args: unknown[]) => soldOutSellerOrder(...args),
  approveSellerCancelRequest: vi.fn(),
  rejectSellerCancelRequest: (...args: unknown[]) => rejectSellerCancelRequest(...args),
}));

const { SellerOrderActions } = await import("./SellerOrderActions");

afterEach(() => {
  cleanup();
  soldOutSellerOrder.mockReset();
  rejectSellerCancelRequest.mockReset();
});

const order = (over: Partial<SellerOrder>): SellerOrder => ({
  id: "ord-1",
  status: "PAID",
  subtotalKrw: 1000,
  items: [],
  shipment: null,
  cancelRequest: null,
  ...over,
});

describe("SellerOrderActions", () => {
  it("sends the picked sold-out reason and reports the updated order", async () => {
    const updated = order({ status: "CANCELLED" });
    soldOutSellerOrder.mockResolvedValue(updated);
    const onChanged = vi.fn();
    render(<SellerOrderActions locale="en" order={order({})} onChanged={onChanged} />);

    fireEvent.change(screen.getByLabelText("Cancel as sold out"), { target: { value: "DEFECT_FOUND" } });
    fireEvent.click(screen.getByRole("button", { name: "Cancel as sold out" }));

    await waitFor(() => expect(onChanged).toHaveBeenCalledWith(updated));
    expect(soldOutSellerOrder).toHaveBeenCalledWith("ord-1", "DEFECT_FOUND");
  });

  it("does not call reject until the typed tracking number matches the record", () => {
    const shipped = order({
      status: "SHIPPED",
      cancelRequest: "PENDING",
      shipment: { carrierCode: "cj", trackingNo: "689312045521", shippedAt: "2026-12-09T00:00:00Z" },
    });
    render(<SellerOrderActions locale="en" order={shipped} onChanged={vi.fn()} />);

    fireEvent.change(screen.getByLabelText("Tracking number"), { target: { value: "000" } });
    fireEvent.click(screen.getByRole("button", { name: "Reject request" }));

    expect(rejectSellerCancelRequest).not.toHaveBeenCalled();
    expect(screen.getByRole("alert").textContent).toContain("must match");
  });
});
