import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import type { ReactNode } from "react";
import { act } from "react";
import { afterEach, beforeAll, describe, expect, it, vi } from "vitest";
import { cleanup, renderUi } from "../settings/__tests__/framework/harness";

vi.mock("../api/instance", () => ({ env: { apiBase: "https://api.test" }, api: {} }));

const listMock = vi.fn();
const helpMock = vi.fn();

vi.mock("./chatEscalationApi", () => ({
  createChatEscalationApi: () => ({ list: listMock }),
}));
vi.mock("../claims/claimApi", () => ({
  createClaimApi: () => ({ helpClaims: helpMock }),
}));
vi.mock("../ui/Gate", () => ({
  Gate: ({ children }: { children: () => ReactNode }) => <>{children()}</>,
}));
vi.mock("@tanstack/react-router", () => ({
  Link: ({ to, params, children, className }: { to: string; params?: Record<string, string>; children: ReactNode; className?: string }) => (
    <a href={to.replace("$threadId", params?.threadId ?? "").replace("$id", params?.id ?? "")} className={className}>
      {children}
    </a>
  ),
}));

const { ChatEscalationScreen } = await import("./ChatEscalationScreen");

const ESCALATION = {
  threadId: "11111111-2222-3333-4444-555555555555",
  buyerId: 10,
  sellerId: 20,
  replyDueAt: null,
  delayedAt: "2026-12-08T01:00:00Z",
  lastMessageAt: null,
  sellerPublicId: "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee",
};
const CLAIM = {
  id: "99999999-8888-7777-6666-555555555555",
  orderId: "20261130-0221",
  sellerOrderId: "s",
  kind: "RETURN",
  reasonCode: "DEFECTIVE",
  qty: 1,
  status: "REJECTED",
  refundAmountKrw: null,
  requestedAt: "2026-12-01T01:00:00Z",
  sellerId: 20,
  rejectReason: "wear",
  helpRequestedAt: "2026-12-02T01:00:00Z",
  helpEscalationDueAt: null,
};

beforeAll(() => {
  (globalThis as { IS_REACT_ACT_ENVIRONMENT?: boolean }).IS_REACT_ACT_ENVIRONMENT = true;
});
afterEach(() => {
  cleanup();
  listMock.mockReset();
  helpMock.mockReset();
});

const renderScreen = async () => {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  const host = renderUi(
    <QueryClientProvider client={client}>
      <ChatEscalationScreen />
    </QueryClientProvider>,
  );
  for (let i = 0; i < 3; i += 1) {
    await act(async () => {
      await new Promise((resolve) => setTimeout(resolve, 10));
    });
  }
  return host;
};

const tabButton = (host: HTMLElement, label: string) =>
  [...host.querySelectorAll("button")].find((b) => b.textContent?.startsWith(label)) as HTMLButtonElement; // tab text carries a live count

describe("ChatEscalationScreen", () => {
  it("lists overdue threads with join and seller-call links, not raw ids only", async () => {
    listMock.mockResolvedValue([ESCALATION]);
    helpMock.mockResolvedValue([]);

    const host = await renderScreen();

    const join = host.querySelector(`a[href="/chat/escalations/${ESCALATION.threadId}"]`);
    expect(join?.textContent).toBe("Join chat");
    const seller = host.querySelector(`a[href="/sellers/${ESCALATION.sellerPublicId}"]`);
    expect(seller?.textContent).toBe("Call seller");
  });

  it("switches to the help-request tab and links each claim to mediation", async () => {
    listMock.mockResolvedValue([]);
    helpMock.mockResolvedValue([CLAIM]);

    const host = await renderScreen();
    await act(async () => {
      tabButton(host, "Help requests")?.click();
    });

    expect(host.querySelector(`a[href="/claims/${CLAIM.id}"]`)?.textContent).toBe("Mediate claim");
    expect(host.textContent).not.toContain("Thread ");
  });

  it("shows the empty state for the overdue tab when nothing is escalated", async () => {
    listMock.mockResolvedValue([]);
    helpMock.mockResolvedValue([]);

    const host = await renderScreen();

    expect(host.textContent).toContain("No escalated chats right now.");
  });
});
