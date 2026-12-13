import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { act } from "react";
import { afterEach, beforeAll, describe, expect, it, vi } from "vitest";
import { cleanup, renderUi } from "../settings/__tests__/framework/harness";
import type { ClaimApi, ReturnClaim } from "./claimApi";
import { ForceRefundDialog } from "./ForceRefundDialog";

const CLAIM: ReturnClaim = {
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
  helpRequestedAt: "2026-12-02T01:00:00Z",
  helpEscalationDueAt: null,
  photoCount: null,
  buyerNameMasked: null,
};

const requestMock = vi.fn();
const api = { requestDiscretionary: requestMock } as unknown as ClaimApi;

beforeAll(() => {
  (globalThis as { IS_REACT_ACT_ENVIRONMENT?: boolean }).IS_REACT_ACT_ENVIRONMENT = true;
});
afterEach(() => {
  cleanup();
  requestMock.mockReset();
});

// ReasonModal portals to document.body, so the dialog is queried on the document, not the render host.
const typeReason = (text: string) => {
  const area = document.querySelector("textarea") as HTMLTextAreaElement;
  const setValue = Object.getOwnPropertyDescriptor(HTMLTextAreaElement.prototype, "value")?.set;
  setValue?.call(area, text);
  area.dispatchEvent(new Event("input", { bubbles: true }));
};

describe("ForceRefundDialog", () => {
  it("sends the claim refund amount with the typed reason and reports done", async () => {
    requestMock.mockResolvedValue({});
    const onDone = vi.fn();
    const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    renderUi(
      <QueryClientProvider client={client}>
        <ForceRefundDialog api={api} claim={CLAIM} amountKrw={58920} onClose={vi.fn()} onDone={onDone} />
      </QueryClientProvider>,
    );
    await act(async () => {
      typeReason("  photos reviewed  ");
    });
    await act(async () => {
      document.querySelector("form")?.dispatchEvent(new Event("submit", { bubbles: true, cancelable: true }));
    });

    expect(requestMock).toHaveBeenCalledWith(CLAIM.id, { amountKrw: 58920, reason: "photos reviewed" });
    expect(onDone).toHaveBeenCalledTimes(1);
  });
});
