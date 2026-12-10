import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { act, type ReactElement, type ReactNode } from "react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import type { AdminOrderDetail, PaymentRefunds } from "../api/types";
import { cleanup, renderUi } from "../settings/__tests__/framework/harness";
import { OrderDetailPanel } from "./OrderDetailPanel";

const mockApi = vi.hoisted(() => ({ orderDetail: vi.fn(), orderPayments: vi.fn(), orders: vi.fn(), anomalies: vi.fn() }));

vi.mock("../api/instance", () => ({ api: mockApi, client: {} }));
vi.mock("@tanstack/react-router", () => ({
  Link: ({ children, to: _to, ...rest }: { children: ReactNode; to: string; className?: string }) => <a {...rest}>{children}</a>,
}));

(globalThis as { IS_REACT_ACT_ENVIRONMENT?: boolean }).IS_REACT_ACT_ENVIRONMENT = true;

const detail: AdminOrderDetail = {
  id: "ord-1",
  orderNo: "KV-1001",
  status: "CANCELLED",
  itemsKrw: 50_000,
  discountKrw: 0,
  shippingKrw: 0,
  totalKrw: 50_000,
  buyerId: "buyer-public-1",
  createdAt: "2026-12-01T00:00:00Z",
  paidAt: "2026-12-01T01:00:00Z",
  sellers: [],
  payments: [],
  history: [
    { status: "PAID", at: "2026-12-01T01:00:00Z" },
    { status: "CANCELLED", at: "2026-12-02T01:00:00Z" },
  ],
};

const payments: PaymentRefunds[] = [
  {
    paymentId: "pay-1",
    orderId: "ord-1",
    status: "CANCELED",
    overseasCard: true,
    amountKrw: 50_000,
    refundedKrw: 50_000,
    canceledAt: "2026-12-02T01:00:00Z",
    refunds: [{ refundId: "r1", amountKrw: 50_000, createdAt: "2026-12-02T01:00:00Z", approvalNo: null }],
  },
];

const withClient = (ui: ReactElement) => (
  <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>{ui}</QueryClientProvider>
);

const flush = async () => {
  for (let i = 0; i < 5; i += 1) {
    await act(() => new Promise<void>((resolve) => setTimeout(resolve, 0)));
  }
};

describe("OrderDetailPanel", () => {
  beforeEach(() => {
    mockApi.orderDetail.mockResolvedValue(detail);
    mockApi.orderPayments.mockResolvedValue(payments);
  });
  afterEach(() => cleanup());

  it("shows status history, payment and refund approval with the explanation when none is reported", async () => {
    const host = renderUi(withClient(<OrderDetailPanel orderId="ord-1" onClose={() => undefined} />));
    await flush();

    expect(mockApi.orderDetail).toHaveBeenCalledWith("ord-1");
    expect(mockApi.orderPayments).toHaveBeenCalledWith("ord-1");
    expect(host.textContent).toContain("KV-1001");
    expect(host.textContent).toContain("buyer-pu…");
    expect(host.textContent).not.toContain("buyer-public-1");
    expect(host.textContent).toContain("Paid");
    expect(host.textContent).toContain("Approval no.");
    expect(host.textContent).toContain("Canceled at");
  });

  it("calls back when closed", async () => {
    const onClose = vi.fn();
    const host = renderUi(withClient(<OrderDetailPanel orderId="ord-1" onClose={onClose} />));
    await flush();

    act(() => (host.querySelector("button") as HTMLButtonElement).click());
    expect(onClose).toHaveBeenCalledTimes(1);
  });
});
