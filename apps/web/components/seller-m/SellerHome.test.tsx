// @vitest-environment jsdom
import { cleanup, render, screen, waitFor, within } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import type { SellerOrder } from "@/lib/seller/mobile/api";
import { SellerHome } from "./SellerHome";

const api = vi.hoisted(() => ({
  listAllSellerOrders: vi.fn(),
  listSellerThreads: vi.fn(),
  countSellerReturns: vi.fn(),
  listAllSellerProducts: vi.fn(),
  listSellerCancelRequests: vi.fn(() => Promise.resolve([])),
}));
vi.mock("@/lib/seller/mobile/api", () => api);

const soon = new Date(Date.now() + 3 * 60 * 60 * 1000).toISOString();

const order = (id: string, status: SellerOrder["status"]): SellerOrder => ({
  id,
  orderNo: `KV-${id}`,
  status,
  subtotalKrw: 1000,
  items: [{ id: `${id}-1`, productTitle: `Shirt ${id}`, size: "M", color: "Navy", qty: 1, lineTotalKrw: 1000 }],
  shipment: null,
  paidAt: new Date().toISOString(),
  shipDeadlineAt: soon,
});

afterEach(() => {
  cleanup();
  vi.clearAllMocks();
});

describe("SellerHome", () => {
  it("shows a status region while loading", () => {
    api.listAllSellerOrders.mockReturnValue(new Promise(() => {}));
    api.listSellerThreads.mockReturnValue(new Promise(() => {}));
    api.countSellerReturns.mockReturnValue(new Promise(() => {}));
    api.listAllSellerProducts.mockReturnValue(new Promise(() => {}));

    render(<SellerHome locale="en" />);

    expect(screen.getByRole("status").textContent).toBe("Loading today's tasks…");
  });

  it("renders the seven number cards with real counts and prototype links", async () => {
    api.listAllSellerOrders.mockResolvedValue([order("a", "PAID"), order("b", "PREPARING")]);
    api.listSellerThreads.mockResolvedValue([{ id: "t1", unreadCount: 3 }]);
    api.countSellerReturns.mockResolvedValue(1);
    api.listAllSellerProducts.mockResolvedValue([
      { id: "p1", title: "Gone", status: "TAKEN_DOWN" },
      { id: "p2", title: "Live", status: "LIVE" },
    ]);

    render(<SellerHome locale="en" />);

    await waitFor(() => expect(screen.getByRole("list", { name: "Today's tasks" })).toBeTruthy());
    expect(within(screen.getByRole("list", { name: "Today's tasks" })).getAllByRole("listitem")).toHaveLength(7);
    expect(screen.getByRole("link", { name: "New orders: 1" }).getAttribute("href")).toBe("/en/seller/orders?tab=new");
    expect(screen.getByRole("link", { name: "Shipping deadline soon: 2" }).getAttribute("href")).toBe(
      "/en/seller/orders?tab=preparing",
    );
    expect(screen.getByRole("link", { name: "Chats awaiting reply: 1" }).getAttribute("href")).toBe("/en/chat");
    expect(screen.getByLabelText("Claims: 1")).toBeTruthy();
    expect(screen.getByRole("link", { name: "Cancellation requests: 0" }).getAttribute("href")).toBe("/en/seller/orders");
    expect(screen.getByLabelText("Deleted products: 1")).toBeTruthy();
  });

  it("lists nearing-deadline orders and warning alerts", async () => {
    api.listAllSellerOrders.mockResolvedValue([order("a", "PAID")]);
    api.listSellerThreads.mockResolvedValue([]);
    api.countSellerReturns.mockResolvedValue(0);
    api.listAllSellerProducts.mockResolvedValue([{ id: "p1", title: "Gone", status: "TAKEN_DOWN" }]);

    render(<SellerHome locale="en" />);

    await waitFor(() => expect(screen.getByText("Alerts")).toBeTruthy());
    expect(screen.getByText("1 product(s) deleted by admin")).toBeTruthy();
    expect(screen.getByText("1 order(s) due to ship within 24 hours")).toBeTruthy();
    expect(screen.getAllByText("Shirt a").length).toBeGreaterThan(0);
  });

  it("offers a retry when loading fails", async () => {
    api.listAllSellerOrders.mockRejectedValue(new Error("HTTP 500"));
    api.listSellerThreads.mockResolvedValue([]);
    api.countSellerReturns.mockResolvedValue(0);
    api.listAllSellerProducts.mockResolvedValue([]);

    render(<SellerHome locale="en" />);

    await waitFor(() => expect(screen.getByRole("alert").textContent).toContain("Could not load"));
    expect(screen.getByRole("button", { name: "Retry" })).toBeTruthy();
  });
});
