import { afterEach, beforeAll, describe, expect, it, vi } from "vitest";
import { cleanup, renderUi, typeInto } from "./harness";
import { DiffPreview } from "../../framework/DiffPreview";
import { SPECS, diff } from "./fixtures";
import { act } from "react";

beforeAll(() => {
  (globalThis as { IS_REACT_ACT_ENVIRONMENT?: boolean }).IS_REACT_ACT_ENVIRONMENT = true;
});
afterEach(cleanup);

const specOf = (key: string) => SPECS.find((s) => s.key === key);
const DANGER = diff({ key: "checkout.payment_request_hours", old: 48, new: 24, dangerDirection: "DOWN" });
const SAFE = diff({ key: "t.text", old: "KOVIL", new: "Store" });

function mountPreview(entries = [DANGER, SAFE]) {
  const handlers = { onConfirm: vi.fn(), onCancel: vi.fn() };
  const host = renderUi(<DiffPreview entries={entries} specOf={specOf} busy={false} {...handlers} />);
  const buttons = () => [...host.querySelectorAll<HTMLButtonElement>("button")];
  const input = () => host.querySelector<HTMLInputElement>('input[type="text"]');
  return { host, handlers, buttons, input, dialog: host.querySelector<HTMLElement>('[role="dialog"]') };
}

describe("diff confirm keyboard path", () => {
  it("keeps cancel first in tab order and enabled", () => {
    const { buttons } = mountPreview();
    expect(buttons()[0]?.textContent).toBe("cc.diff.cancel");
    expect(buttons()[0]?.disabled).toBe(false);
  });

  it("labels the confirm button with the verb and key, disabled until typed", () => {
    const { buttons } = mountPreview();
    const confirm = buttons()[1];
    expect(confirm?.textContent).toBe("cc.verb.lower checkout.payment_request_hours");
    expect(confirm?.disabled).toBe(true);
  });

  it("focuses the first dangerous key input on open", () => {
    const { input } = mountPreview();
    expect(document.activeElement).toBe(input());
  });

  it("enables confirm only after the exact key is typed, then reachable by tab", () => {
    const { input, buttons, handlers } = mountPreview();
    typeInto(input()!, "checkout.payment_request");
    expect(buttons()[1]?.disabled).toBe(true);
    typeInto(input()!, "checkout.payment_request_hours");
    const confirm = buttons()[1]!;
    expect(confirm.disabled).toBe(false);
    expect(confirm.tabIndex).toBeGreaterThanOrEqual(0);
    act(() => confirm.click());
    expect(handlers.onConfirm).toHaveBeenCalledTimes(1);
  });

  it("submits from the keyboard (Enter) only when confirm is enabled", () => {
    const { input, host, handlers } = mountPreview([DANGER]);
    const form = host.querySelector("form")!;
    act(() => form.requestSubmit());
    expect(handlers.onConfirm).not.toHaveBeenCalled();
    typeInto(input()!, "checkout.payment_request_hours");
    act(() => form.requestSubmit());
    expect(handlers.onConfirm).toHaveBeenCalledTimes(1);
  });

  it("closes on Escape and on cancel", () => {
    const { dialog, buttons, handlers } = mountPreview();
    act(() => dialog!.dispatchEvent(new KeyboardEvent("keydown", { key: "Escape", bubbles: true })));
    expect(handlers.onCancel).toHaveBeenCalledTimes(1);
    act(() => buttons()[0]!.click());
    expect(handlers.onCancel).toHaveBeenCalledTimes(2);
  });

  it("shows the dangerous badge only for dangerous-direction keys", () => {
    expect(mountPreview([DANGER]).host.textContent).toContain("cc.badge.dangerDown");
    cleanup();
    const { host, buttons } = mountPreview([SAFE]);
    expect(host.textContent).not.toContain("cc.badge.dangerDown");
    expect(buttons()[1]?.disabled).toBe(false);
  });
});
