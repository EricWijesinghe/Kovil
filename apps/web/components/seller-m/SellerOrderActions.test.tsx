// @vitest-environment jsdom
import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import type { SellerOrder } from "@/lib/seller/mobile/api";

const soldOutSellerOrder = vi.fn();
vi.mock("@/lib/seller/mobile/api", () => ({
  soldOutSellerOrder: (...args: unknown[]) => soldOutSellerOrder(...args),
}));

const { SellerOrderActions } = await import("./SellerOrderActions");

afterEach(() => {
  cleanup();
  soldOutSellerOrder.mockReset();
});

const order = (over: Partial<SellerOrder>): SellerOrder => ({
  id: "ord-1",
  status: "PAID",
  subtotalKrw: 1000,
  items: [],
  shipment: null,
  orderNo: "KV-1",
  paidAt: null,
  shipDeadlineAt: null,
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
});
