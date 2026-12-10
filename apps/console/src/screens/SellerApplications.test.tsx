import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { createRoot } from "react-dom/client";
import { act, type ReactElement } from "react";
import { afterEach, describe, expect, it, vi } from "vitest";
import type { KycSummary, SellerApplication } from "../api/ops";
import { ApplicationRow, KycBlock } from "./SellerApplications";

// The API modules read their base URL at import time; the components under test never call them.
vi.mock("../api/ops", () => ({ opsApi: {} }));
vi.mock("../auth/usePermissions", () => ({ usePermissions: () => ({ data: undefined }) }));
vi.mock("../auth/useSession", () => ({ useSession: () => undefined }));

(globalThis as { IS_REACT_ACT_ENVIRONMENT?: boolean }).IS_REACT_ACT_ENVIRONMENT = true;

function render(node: ReactElement): HTMLDivElement {
  const host = document.createElement("div");
  document.body.appendChild(host);
  act(() => createRoot(host).render(node));
  return host;
}

afterEach(() => {
  document.body.innerHTML = "";
});

const kyc: KycSummary = {
  level: "L0",
  bizRegNoMasked: "*******998",
  salesRegNo: null,
  documents: [
    { type: "BUSINESS_REG", status: "PENDING_REVIEW", previewUrl: "https://signed.example/biz" },
    { type: "SALES_REG", status: "NOT_PROVIDED", previewUrl: null },
    { type: "EKYC_L2", status: "NOT_STARTED", previewUrl: null },
  ],
};

const app: SellerApplication = {
  id: "018f0000-0000-7000-8000-000000000003",
  status: "REQUESTED",
  reviewNote: null,
  submittedAt: "2026-12-08T00:00:00Z",
  updatedAt: "2026-12-08T00:00:00Z",
  kyc,
} as SellerApplication;

describe("KycBlock document preview", () => {
  it("links only the uploaded business registration document", () => {
    const host = render(<KycBlock kyc={kyc} />);

    const links = host.querySelectorAll("a");
    expect(links).toHaveLength(1);
    expect(links[0]?.getAttribute("href")).toBe("https://signed.example/biz");
    expect(links[0]?.getAttribute("target")).toBe("_blank");
  });
});

describe("ApplicationRow review actions", () => {
  const withClient = (node: ReactElement) => (
    <QueryClientProvider client={new QueryClient()}>{node}</QueryClientProvider>
  );

  it("hides approve and reject without seller:kyc:review", () => {
    const host = render(withClient(<ApplicationRow app={app} canReview={false} />));

    expect(host.querySelectorAll("button")).toHaveLength(0);
  });

  it("shows approve and reject with seller:kyc:review", () => {
    const host = render(withClient(<ApplicationRow app={app} canReview={true} />));

    expect(host.querySelectorAll("button")).toHaveLength(2);
  });
});
