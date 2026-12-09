import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { act } from "react";
import { createRoot, type Root } from "react-dom/client";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import type { SellerKycDetail } from "../api/ops";

const mocks = vi.hoisted(() => ({
  sellerKyc: vi.fn(),
  sellerSanctions: vi.fn(),
  issueSellerSanction: vi.fn(),
  exposureBlock: vi.fn(),
  revealSellerContact: vi.fn(),
}));

vi.mock("@tanstack/react-router", () => ({
  useParams: () => ({ id: "s-14" }),
  Link: ({ children, className }: { children: React.ReactNode; className?: string }) => <a className={className}>{children}</a>,
}));
vi.mock("../api/ops", () => ({ opsApi: mocks }));
vi.mock("../api/permissions", () => ({ hasPermission: () => true }));
vi.mock("../auth/usePermissions", () => ({ usePermissions: () => ({ data: undefined }) }));
vi.mock("../ui/Gate", () => ({ Gate: ({ children }: { children: () => React.ReactNode }) => children() }));
vi.mock("../userLookup/RevealPanel", () => ({ RevealPanel: () => <p>reveal-panel</p> }));

import { SellerDetailScreen } from "./SellerDetail";

(globalThis as { IS_REACT_ACT_ENVIRONMENT?: boolean }).IS_REACT_ACT_ENVIRONMENT = true;

const SELLER: SellerKycDetail = {
  id: "s-14",
  shopName: "Haneul Textile",
  kyc: { level: "L1", bizRegNoMasked: "***-**-**482", salesRegNo: null, documents: [] },
  history: [],
  userPublicId: "00000000-0000-4000-8000-000000000061",
  quality: { orders: 40, soldOutCancels: 3, soldOutRatePercent: 7.5 },
  penalties: [{ kind: "SOLD_OUT_WARNING", reason: null, createdAt: "2026-12-01T00:00:00Z", expiresAt: null }],
};

const flush = async () => {
  for (let i = 0; i < 5; i++) await act(async () => { await new Promise((r) => setTimeout(r, 0)); });
};

const typeInto = (el: HTMLTextAreaElement, value: string) => {
  const setter = Object.getOwnPropertyDescriptor(HTMLTextAreaElement.prototype, "value")!.set!;
  act(() => {
    setter.call(el, value);
    el.dispatchEvent(new Event("input", { bubbles: true }));
  });
};

const buttonWith = (host: HTMLElement, label: string) =>
  [...host.querySelectorAll("button")].find((b) => b.textContent?.trim() === label) as HTMLButtonElement;

describe("SellerDetailScreen", () => {
  let host: HTMLDivElement;
  let root: Root;

  beforeEach(() => {
    vi.clearAllMocks();
    mocks.sellerKyc.mockResolvedValue(SELLER);
    mocks.sellerSanctions.mockResolvedValue([]);
    mocks.exposureBlock.mockResolvedValue(undefined);
    mocks.issueSellerSanction.mockResolvedValue({});
    host = document.createElement("div");
    document.body.appendChild(host);
    root = createRoot(host);
  });

  afterEach(() => {
    act(() => root.unmount());
    host.remove();
  });

  const mount = async () => {
    const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    act(() => root.render(<QueryClientProvider client={client}><SellerDetailScreen /></QueryClientProvider>));
    await flush();
  };

  it("shows quality, warning history and the over-limit alert", async () => {
    await mount();
    expect(host.textContent).toContain("Haneul Textile");
    expect(host.textContent).toContain("7.5%");
    expect(host.textContent).toContain("Sold-out warning");
    expect(host.querySelector("[role=alert]")?.textContent).toContain("5%");
  });

  it("renders the contact reveal panel and the empty sanction history", async () => {
    await mount();
    expect(host.textContent).toContain("reveal-panel");
    expect(host.textContent).toContain("No sanctions on this account.");
  });

  it("asks for a reason in a confirm step before exposure block is sent", async () => {
    await mount();
    act(() => buttonWith(host, "Apply exposure limit").click());
    expect(mocks.exposureBlock).not.toHaveBeenCalled();
    const dialog = host.querySelector("[role=dialog]") as HTMLFormElement;
    expect(dialog).not.toBeNull();
    typeInto(dialog.querySelector("textarea")!, "repeated sold-out");
    await act(async () => { dialog.requestSubmit(); });
    await flush();
    expect(mocks.exposureBlock).toHaveBeenCalledWith("s-14", "repeated sold-out");
  });

  it("sends a sanction only after the red confirm with a reason", async () => {
    await mount();
    act(() => buttonWith(host, "Confirm sanction").click());
    expect(mocks.issueSellerSanction).not.toHaveBeenCalled();
    const dialog = host.querySelector("[role=dialog]") as HTMLFormElement;
    typeInto(dialog.querySelector("textarea")!, "fake listings");
    await act(async () => { dialog.requestSubmit(); });
    await flush();
    expect(mocks.issueSellerSanction).toHaveBeenCalledWith({
      subjectType: "USER",
      targetPublicId: SELLER.userPublicId,
      kind: "WARN",
      reason: "fake listings",
    });
  });
});
