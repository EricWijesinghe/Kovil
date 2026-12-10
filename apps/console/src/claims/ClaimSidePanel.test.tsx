import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { beforeAll, describe, expect, it, afterEach } from "vitest";
import { cleanup, renderUi } from "../settings/__tests__/framework/harness";
import type { ClaimApi, ReturnClaim } from "./claimApi";
import { ClaimSidePanel } from "./ClaimSidePanel";

const BASE: ReturnClaim = {
  id: "99999999-8888-7777-6666-555555555555",
  orderId: "20261130-0221",
  sellerOrderId: "s",
  kind: "RETURN",
  reasonCode: "DEFECTIVE",
  qty: 1,
  status: "REJECTED",
  refundAmountKrw: 58920,
  requestedAt: "2026-12-01T01:00:00Z",
  sellerId: 20,
  rejectReason: "wear",
  helpRequestedAt: null,
  helpEscalationDueAt: null,
};

beforeAll(() => {
  (globalThis as { IS_REACT_ACT_ENVIRONMENT?: boolean }).IS_REACT_ACT_ENVIRONMENT = true;
});
afterEach(() => cleanup());

const renderPanel = (claim: ReturnClaim) =>
  renderUi(
    <QueryClientProvider client={new QueryClient()}>
      <ClaimSidePanel api={{} as ClaimApi} claim={claim} />
    </QueryClientProvider>,
  );

const buttonWith = (host: HTMLElement, cls: string) =>
  [...host.querySelectorAll("button")].find((b) => b.className.includes(cls)) as HTMLButtonElement;

describe("ClaimSidePanel", () => {
  it("enables the discretionary refund button only when the claim has a refund amount", () => {
    expect(buttonWith(renderPanel(BASE), "bg-danger").disabled).toBe(false);
    cleanup();
    expect(buttonWith(renderPanel({ ...BASE, refundAmountKrw: null }), "bg-danger").disabled).toBe(true);
  });

  it("keeps the ask-seller action disabled until its endpoint exists", () => {
    expect(buttonWith(renderPanel(BASE), "border-[#cccccc]").disabled).toBe(true);
  });
});
