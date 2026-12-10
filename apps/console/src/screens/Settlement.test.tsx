import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { act, type ReactElement } from "react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import type { WeeklyStatement } from "../api/types";
import { cleanup, renderUi } from "../settings/__tests__/framework/harness";
import { WeeklySettlementPanel } from "./Settlement";

const mockApi = vi.hoisted(() => ({
  weeklyStatement: vi.fn(),
  saveWeeklyStatement: vi.fn(),
  proposeWeeklyPayout: vi.fn(),
  weeklySellers: vi.fn(),
}));

vi.mock("../api/instance", () => ({ api: mockApi, client: {}, env: {} }));
vi.mock("../api/client", () => ({ createApiClient: () => ({}) }));
vi.mock("../claims/claimApi", () => ({ createClaimApi: () => ({}) }));

(globalThis as { IS_REACT_ACT_ENVIRONMENT?: boolean }).IS_REACT_ACT_ENVIRONMENT = true;

const statement: WeeklyStatement = {
  weekStart: "2026-12-07",
  weekEnd: "2026-12-14",
  paymentKrw: 10_000,
  refundKrw: 0,
  commissionKrw: 1_000,
  salesCommissionKrw: 700,
  paymentCommissionKrw: 300,
  couponPointKrw: 0,
  statementKrw: 9_000,
  sellerPayableKrw: 9_000,
  payoutKrw: 0,
  netPayableKrw: 9_000,
  payoutBatchId: null,
  persisted: false,
};

const withClient = (ui: ReactElement) => (
  <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>{ui}</QueryClientProvider>
);

const flush = async () => {
  for (let i = 0; i < 5; i += 1) {
    await act(() => new Promise<void>((resolve) => setTimeout(resolve, 0)));
  }
};

describe("WeeklySettlementPanel", () => {
  beforeEach(() => {
    Object.values(mockApi).forEach((fn) => fn.mockReset());
  });
  afterEach(() => cleanup());

  it("shows the week's figures with fees negative and saves the live week", async () => {
    mockApi.weeklyStatement.mockResolvedValue(statement);
    mockApi.saveWeeklyStatement.mockResolvedValue({ ...statement, persisted: true });
    const host = renderUi(withClient(<WeeklySettlementPanel />));
    await flush();

    expect(host.querySelector("tbody")?.textContent).toContain("All sellers");
    expect(host.querySelector("tbody")?.textContent).toContain("−");
    expect(host.textContent).toContain("Create statement");

    act(() => [...host.querySelectorAll("button")].find((b) => b.textContent?.includes("Create statement"))?.click());
    await flush();
    expect(mockApi.saveWeeklyStatement).toHaveBeenCalledWith("2026-12-07");
  });

  it("labels the payout button with the seller count and lists one row per seller", async () => {
    mockApi.weeklyStatement.mockResolvedValue({ ...statement, persisted: true });
    mockApi.weeklySellers.mockResolvedValue({
      weekStart: "2026-12-07",
      sellerCount: 2,
      sellers: [
        { sellerId: 20, lineCount: 3, grossKrw: 10_000, commissionKrw: 700, pgFeeKrw: 300, payableKrw: 9_000 },
        { sellerId: 21, lineCount: 1, grossKrw: 0, commissionKrw: 0, pgFeeKrw: 0, payableKrw: 0 },
      ],
    });
    const host = renderUi(withClient(<WeeklySettlementPanel />));
    await flush();

    expect(host.textContent).toContain("Pay out (2 sellers)");
    expect(host.querySelector("tbody")?.textContent).toContain("#20");
    expect(host.querySelector("tbody")?.textContent).toContain("#21");
    expect(mockApi.weeklySellers).toHaveBeenCalledWith("2026-12-07");
  });

  it("shows the empty state for a week with no ledger movement", async () => {
    mockApi.weeklyStatement.mockResolvedValue({ ...statement, paymentKrw: 0, commissionKrw: 0, statementKrw: 0, sellerPayableKrw: 0, netPayableKrw: 0 });
    const host = renderUi(withClient(<WeeklySettlementPanel />));
    await flush();

    expect(host.textContent).toContain("No confirmed orders this week.");
  });
});
