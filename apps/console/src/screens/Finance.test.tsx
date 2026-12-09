import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { act } from "react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import type { PaymentRefunds, SellerWeeklyStatement } from "../api/types";
import { cleanup, renderUi } from "../settings/__tests__/framework/harness";
import { RefundRow, StatementRow } from "./Finance";

const refundHelpCheck = vi.fn();

vi.mock("../api/instance", () => ({
  api: { refundHelpCheck: (id: string) => refundHelpCheck(id) },
  env: {},
  client: {},
}));

beforeEach(() => {
  (globalThis as { IS_REACT_ACT_ENVIRONMENT?: boolean }).IS_REACT_ACT_ENVIRONMENT = true;
  vi.useFakeTimers({ toFake: ["Date"] });
  vi.setSystemTime(new Date("2026-12-07T12:00:00+09:00"));
  refundHelpCheck.mockReset();
});
afterEach(() => {
  cleanup();
  vi.useRealTimers();
});

const withClient = (ui: React.ReactElement) => (
  <QueryClientProvider client={new QueryClient({ defaultOptions: { mutations: { retry: false } } })}>{ui}</QueryClientProvider>
);

const payment = (overrides: Partial<PaymentRefunds> = {}): PaymentRefunds => ({
  paymentId: "pay-1",
  orderId: "ord-1",
  status: "CANCELED",
  overseasCard: true,
  amountKrw: 50_000,
  refundedKrw: 50_000,
  canceledAt: "2026-11-23T01:00:00Z",
  refunds: [{ refundId: "r1", amountKrw: 50_000, createdAt: "2026-11-23T01:00:00Z", approvalNo: null }],
  ...overrides,
});

const statement = (overrides: Partial<SellerWeeklyStatement> = {}): SellerWeeklyStatement => ({
  id: "st-1",
  sellerId: "00000000-0000-0000-0000-000000000abc",
  weekStart: "2026-12-07",
  weekEnd: "2026-12-14",
  paymentKrw: 10_000,
  salesCommissionKrw: 1_000,
  paymentCommissionKrw: 300,
  couponPointKrw: 500,
  payableKrw: 9_200,
  payoutId: null,
  ...overrides,
});

describe("RefundRow", () => {
  it("shows the pending approval number and the cancel time, and keeps help closed before 10 business days", () => {
    const host = renderUi(withClient(<RefundRow payment={payment({ canceledAt: "2026-12-05T01:00:00Z" })} onResend={vi.fn()} />));

    expect(host.textContent).toContain("Pending PG");
    expect(host.textContent).toContain("Cancelled at");
    const help = [...host.querySelectorAll("button")].find((b) => b.textContent === "Request help from Kovil");
    expect(help?.disabled).toBe(true);
  });

  it("opens help after 10 business days and shows the PG answer", async () => {
    refundHelpCheck.mockResolvedValue({ paymentId: "pay-1", businessDaysElapsed: 10, pgStatus: "CANCELED", pgCanceled: true });
    const host = renderUi(withClient(<RefundRow payment={payment()} onResend={vi.fn()} />));
    const help = [...host.querySelectorAll("button")].find((b) => b.textContent === "Request help from Kovil") as HTMLButtonElement;
    expect(help.disabled).toBe(false);

    await act(async () => {
      help.click();
      await new Promise((resolve) => setTimeout(resolve, 0));
    });

    expect(refundHelpCheck).toHaveBeenCalledWith("pay-1");
    expect(host.textContent).toContain("The PG shows this cancellation (CANCELED).");
  });

  it("resends the certificate through the handler", async () => {
    const onResend = vi.fn();
    const host = renderUi(withClient(<RefundRow payment={payment()} onResend={onResend} />));
    const resend = [...host.querySelectorAll("button")].find((b) => b.textContent === "Resend cancellation certificate") as HTMLButtonElement;

    await act(async () => {
      resend.click();
    });

    expect(onResend).toHaveBeenCalledTimes(1);
  });
});

describe("StatementRow", () => {
  it("shows the formula split and pays an unpaid statement once", async () => {
    const onPay = vi.fn();
    const host = renderUi(withClient(<StatementRow statement={statement()} onPay={onPay} paying={false} />));

    expect(host.textContent).toContain("Sales commission: −₩1,000");
    expect(host.textContent).toContain("Coupon/point cover: +₩500");
    const pay = [...host.querySelectorAll("button")].find((b) => b.textContent === "Request payout") as HTMLButtonElement;
    await act(async () => {
      pay.click();
    });
    expect(onPay).toHaveBeenCalledTimes(1);
  });

  it("disables payout for a statement that already has one and flags a broken formula", () => {
    const host = renderUi(withClient(<StatementRow statement={statement({ payoutId: "po-1", payableKrw: 1 })} onPay={vi.fn()} paying={false} />));

    const pay = [...host.querySelectorAll("button")].find((b) => b.textContent === "Request payout") as HTMLButtonElement;
    expect(pay.disabled).toBe(true);
    expect(host.textContent).toContain("Formula mismatch");
  });
});
