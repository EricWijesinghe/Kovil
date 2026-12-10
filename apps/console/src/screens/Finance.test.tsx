import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { act, type ReactElement } from "react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import type { PaymentRefunds } from "../api/types";
import { cleanup, renderUi, typeInto } from "../settings/__tests__/framework/harness";
import { RefundLookupPanel } from "./RefundTable";

const mockApi = vi.hoisted(() => ({
  refundLookup: vi.fn(),
  resendCertificate: vi.fn(),
  pgCancelCheck: vi.fn(),
  weeklyStatement: vi.fn(),
  saveWeeklyStatement: vi.fn(),
  proposeWeeklyPayout: vi.fn(),
}));

vi.mock("../api/instance", () => ({ api: mockApi, client: {}, env: {} }));
vi.mock("../api/client", () => ({ createApiClient: () => ({}) }));
vi.mock("../claims/claimApi", () => ({ createClaimApi: () => ({}) }));
vi.mock("../claims/DiscretionaryApprovals", () => ({ DiscretionaryApprovals: () => null }));
vi.mock("./FinancePayments", () => ({ VirtualAccountPanel: () => null, ExceptionQueuePanel: () => null }));

(globalThis as { IS_REACT_ACT_ENVIRONMENT?: boolean }).IS_REACT_ACT_ENVIRONMENT = true;

const payment: PaymentRefunds = {
  paymentId: "pay-1",
  orderId: "ord-1",
  status: "CANCELED",
  overseasCard: true,
  amountKrw: 50_000,
  refundedKrw: 20_000,
  canceledAt: "2026-12-01T01:00:00Z",
  refunds: [{ refundId: "r1", amountKrw: 20_000, createdAt: "2026-12-01T01:00:00Z", approvalNo: null }],
};

const withClient = (ui: ReactElement) => (
  <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>{ui}</QueryClientProvider>
);

const flush = async () => {
  for (let i = 0; i < 5; i += 1) {
    await act(() => new Promise<void>((resolve) => setTimeout(resolve, 0)));
  }
};

describe("RefundLookupPanel", () => {
  beforeEach(() => {
    Object.values(mockApi).forEach((fn) => fn.mockReset());
  });
  afterEach(() => cleanup());

  it("shows the missing approval number explanation, the cancel time and resends the certificate", async () => {
    mockApi.refundLookup.mockResolvedValue([payment]);
    mockApi.resendCertificate.mockResolvedValue(undefined);
    const host = renderUi(withClient(<RefundLookupPanel />));

    typeInto(host.querySelector("input") as HTMLInputElement, "ord-1");
    act(() => (host.querySelector("button") as HTMLButtonElement).click());
    await flush();

    expect(mockApi.refundLookup).toHaveBeenCalledWith("ord-1", true);
    expect(host.textContent).toContain("Not reported by the PG yet");
    expect(host.textContent).toContain("Canceled at");

    const resend = [...host.querySelectorAll("button")].find((b) => b.textContent?.includes("Resend cancellation certificate"));
    act(() => resend?.click());
    await flush();

    expect(mockApi.resendCertificate).toHaveBeenCalledWith("pay-1");
    expect(host.textContent).toContain("Cancellation certificate queued for the buyer.");
  });
});
