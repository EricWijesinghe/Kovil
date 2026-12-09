import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { act } from "react";
import { afterEach, beforeAll, describe, expect, it, vi } from "vitest";
import { cleanup, renderUi, typeInto } from "../settings/__tests__/framework/harness";
import { SellerSanctionPanel } from "./SellerSanctionPanel";

const issue = vi.hoisted(() => vi.fn(async () => ({})));
vi.mock("../api/ops", () => ({ opsApi: { issueSellerSanction: issue } }));

beforeAll(() => {
  (globalThis as { IS_REACT_ACT_ENVIRONMENT?: boolean }).IS_REACT_ACT_ENVIRONMENT = true;
});
afterEach(cleanup);

function mount() {
  const client = new QueryClient();
  return renderUi(
    <QueryClientProvider client={client}>
      <SellerSanctionPanel targetUserId="user-1" />
    </QueryClientProvider>,
  );
}

function button(host: HTMLElement, text: string): HTMLButtonElement {
  const found = [...host.querySelectorAll<HTMLButtonElement>("button")].find((b) => b.textContent === text);
  if (!found) throw new Error(`no button ${text}`);
  return found;
}

describe("SellerSanctionPanel", () => {
  it("opens a confirm dialog from a red action and needs a reason before confirming", () => {
    const host = mount();
    act(() => button(host, "Suspend selling").click());
    const dialog = document.querySelector<HTMLFormElement>('[role="dialog"]');
    expect(dialog).not.toBeNull();
    expect(dialog?.textContent).toContain("Suspend selling");
    const confirm = [...document.querySelectorAll<HTMLButtonElement>("button")].find((b) => b.textContent === "Confirm sanction");
    expect(confirm?.disabled).toBe(true);
  });

  it("issues the chosen sanction with the trimmed reason", async () => {
    const host = mount();
    act(() => button(host, "Suspend account").click());
    const textarea = document.querySelector<HTMLTextAreaElement>('[role="dialog"] textarea');
    if (!textarea) throw new Error("no reason field");
    typeInto(textarea, "  Repeated fake listings  ");
    const confirm = [...document.querySelectorAll<HTMLButtonElement>("button")].find((b) => b.textContent === "Confirm sanction");
    act(() => confirm?.click());
    await vi.waitFor(() => expect(issue).toHaveBeenCalled());
    expect(issue).toHaveBeenCalledWith({
      subjectType: "USER",
      targetPublicId: "user-1",
      kind: "ACCOUNT_SUSPENSION",
      reason: "Repeated fake listings",
    });
  });
});
