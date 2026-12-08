import { act } from "react";
import { afterEach, beforeAll, describe, expect, it, vi } from "vitest";
import { cleanup, renderUi, typeInto } from "../framework/harness";
import { VendorCard, type VendorCardProps } from "../../integrations/VendorCard";
import { SECRET_PLAINTEXT, TOSS, capsFor } from "./fixtures";

beforeAll(() => {
  (globalThis as { IS_REACT_ACT_ENVIRONMENT?: boolean }).IS_REACT_ACT_ENVIRONMENT = true;
});
afterEach(cleanup);

function mount(over: Partial<VendorCardProps> = {}) {
  const props: VendorCardProps = {
    vendor: TOSS,
    caps: capsFor(true),
    pending: [],
    now: Date.parse("2026-12-08T00:00:00Z"),
    testResult: null,
    testing: false,
    busy: false,
    onTest: vi.fn(),
    onPropose: vi.fn(async () => true),
    onApply: vi.fn(),
    ...over,
  };
  const host = renderUi(<VendorCard {...props} />);
  const buttonByText = (text: string) => [...document.querySelectorAll<HTMLButtonElement>("button")].find((b) => b.textContent === text);
  return { host, props, buttonByText };
}

const click = (el: HTMLElement | undefined) => act(() => el?.click());

describe("VendorCard", () => {
  it("never renders the secret plaintext, only the masked last 4", () => {
    const { host } = mount();
    expect(host.textContent).not.toContain(SECRET_PLAINTEXT);
    expect(host.textContent).toContain("•••• 9f3a");
    expect(host.textContent).toContain("Not set");
    for (const input of host.querySelectorAll("input")) expect(input.value).not.toContain(SECRET_PLAINTEXT);
  });

  it("uses password inputs with autocomplete off for secrets", () => {
    const { host } = mount();
    const secrets = [...host.querySelectorAll<HTMLInputElement>('input[type="password"]')];
    expect(secrets).toHaveLength(2);
    for (const s of secrets) {
      expect(s.autocomplete).toBe("off");
      expect(s.labels?.length).toBe(1);
    }
  });

  it("shows the status tag and runs a test", () => {
    const { host, props, buttonByText } = mount({ testResult: { ok: false, message: "401 from Toss", checkedAt: "2026-12-08T00:00:00Z" } });
    expect(host.textContent).toContain("Active");
    expect(host.textContent).toContain("Connection failed: 401 from Toss");
    click(buttonByText("Test connection"));
    expect(props.onTest).toHaveBeenCalledOnce();
  });

  it("hides every write control without the write capability, but keeps Test", () => {
    const { host, buttonByText } = mount({ caps: capsFor(false) });
    expect(host.querySelectorAll("input, select, textarea")).toHaveLength(0);
    expect(buttonByText("Request change")).toBeUndefined();
    expect(buttonByText("Clear")).toBeUndefined();
    expect(buttonByText("Test connection")).toBeDefined();
    expect(host.textContent).not.toContain("24 h cooldown");
  });

  it("requires typing LIVE before requesting live mode", () => {
    const { host, props, buttonByText } = mount();
    const select = host.querySelector<HTMLSelectElement>("select")!;
    act(() => {
      select.value = "live";
      select.dispatchEvent(new Event("change", { bubbles: true }));
    });
    click(buttonByText("Request change"));
    expect(props.onPropose).not.toHaveBeenCalled();
    const dialog = document.querySelector<HTMLElement>('[role="dialog"]')!;
    const input = dialog.querySelector<HTMLInputElement>("input")!;
    expect(document.activeElement).toBe(input);
    const confirm = () => buttonByText("Request live mode")!;
    typeInto(input, "live");
    expect(confirm().disabled).toBe(true);
    typeInto(input, "LIVE");
    expect(confirm().disabled).toBe(false);
    click(confirm());
    expect(props.onPropose).toHaveBeenCalledWith(TOSS.fields[1], "live");
  });

  it("sends the typed secret once and clears the input; clear needs a confirm", () => {
    const { host, props, buttonByText } = mount();
    const input = host.querySelector<HTMLInputElement>('input[type="password"]')!;
    typeInto(input, "new-secret-value");
    click(buttonByText("Replace"));
    expect(props.onPropose).toHaveBeenCalledWith(TOSS.fields[2], "new-secret-value");
    expect(input.value).toBe("");
    click(buttonByText("Clear"));
    expect(props.onPropose).toHaveBeenCalledTimes(1);
    click(buttonByText("Yes, request clear"));
    expect(props.onPropose).toHaveBeenLastCalledWith(TOSS.fields[2], "");
  });

  it("enables Apply only after the cooldown and never shows a secret proposal raw", () => {
    const pending = [
      { id: "cr1", settingKey: "integrations.toss.secret_key", proposedValue: SECRET_PLAINTEXT, status: "PENDING" as const,
        requestedAt: "2026-12-07T00:00:00Z", applicableAt: "2026-12-09T00:00:00Z", appliedAt: null },
    ];
    const early = mount({ pending });
    expect(early.host.textContent).not.toContain(SECRET_PLAINTEXT);
    expect(early.buttonByText("Apply")?.disabled).toBe(true);
    cleanup();
    const late = mount({ pending, now: Date.parse("2026-12-09T00:00:01Z") });
    expect(late.buttonByText("Apply")?.disabled).toBe(false);
    click(late.buttonByText("Apply"));
    expect(late.props.onApply).toHaveBeenCalledWith("cr1");
  });
});
