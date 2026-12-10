import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { beforeAll, describe, expect, it, afterEach } from "vitest";
import { cleanup, renderUi } from "../settings/__tests__/framework/harness";
import type { ClaimApi, ReturnClaim } from "./claimApi";
import { t } from "../i18n/useT";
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
  photoCount: 2,
  buyerNameMasked: "홍**",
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

  it("asks the seller for an opinion through the audited endpoint", async () => {
    const calls: string[] = [];
    const api = { askSellerOpinion: async (id: string) => void calls.push(id) } as unknown as ClaimApi;
    const host = renderUi(
      <QueryClientProvider client={new QueryClient()}>
        <ClaimSidePanel api={api} claim={BASE} />
      </QueryClientProvider>,
    );
    const ask = [...host.querySelectorAll("button")].find((b) => b.textContent === t("claim.judge.askSeller")) as HTMLButtonElement;
    expect(ask.disabled).toBe(false);
    ask.click();
    await new Promise((r) => setTimeout(r, 0));
    expect(calls).toEqual([BASE.id]);
  });

  it("shows the masked buyer and photo count from the claim", () => {
    const host = renderPanel(BASE);
    expect(host.textContent).toContain("홍**");
    expect(host.textContent).toContain("2");
  });
});
