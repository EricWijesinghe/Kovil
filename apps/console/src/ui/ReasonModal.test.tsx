import { act } from "react";
import { createRoot, type Root } from "react-dom/client";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { ReasonModal, canConfirmReason, nextTrapIndex } from "./ReasonModal";

(globalThis as { IS_REACT_ACT_ENVIRONMENT?: boolean }).IS_REACT_ACT_ENVIRONMENT = true;

describe("canConfirmReason", () => {
  it("rejects empty and whitespace-only reasons", () => {
    expect(canConfirmReason("")).toBe(false);
    expect(canConfirmReason("   ")).toBe(false);
  });

  it("accepts a reason with text", () => {
    expect(canConfirmReason("Duplicate account")).toBe(true);
  });
});

describe("nextTrapIndex", () => {
  it("wraps forward from last to first and backward from first to last", () => {
    expect(nextTrapIndex(2, 3, false)).toBe(0);
    expect(nextTrapIndex(0, 3, true)).toBe(2);
  });

  it("advances in the middle and returns -1 for an empty trap", () => {
    expect(nextTrapIndex(0, 3, false)).toBe(1);
    expect(nextTrapIndex(0, 0, false)).toBe(-1);
  });
});

describe("ReasonModal", () => {
  let host: HTMLDivElement;
  let root: Root;

  beforeEach(() => {
    host = document.createElement("div");
    document.body.appendChild(host);
    root = createRoot(host);
  });

  afterEach(() => {
    act(() => root.unmount());
    host.remove();
  });

  const render = (onConfirm = vi.fn(), onCancel = vi.fn()) => {
    act(() => root.render(
      <ReasonModal title="Suspend seller" body="This blocks sales." confirmLabel="Suspend" onConfirm={onConfirm} onCancel={onCancel} />,
    ));
    return { onConfirm, onCancel };
  };

  const confirmButton = () => [...host.querySelectorAll("button")].find((b) => b.textContent === "Suspend") as HTMLButtonElement;

  it("fills the reason from a preset and confirms with it", () => {
    const onConfirm = vi.fn();
    act(() => root.render(
      <ReasonModal
        title="Reject" body="Shown to the seller." confirmLabel="Reject" onConfirm={onConfirm} onCancel={vi.fn()}
        presets={[{ label: "Missing documents", text: "Upload the bank copy." }]}
      />,
    ));
    const preset = [...host.querySelectorAll("button")].find((b) => b.textContent === "Missing documents") as HTMLButtonElement;
    act(() => preset.click());
    const confirm = [...host.querySelectorAll("button")].find((b) => b.textContent === "Reject") as HTMLButtonElement;
    expect(confirm.disabled).toBe(false);
    act(() => confirm.click());
    expect(onConfirm).toHaveBeenCalledWith("Upload the bank copy.");
  });

  it("keeps confirm disabled while the reason is empty", () => {
    render();
    expect(confirmButton().disabled).toBe(true);
  });

  it("enables confirm once a reason is typed and passes the trimmed reason", () => {
    const { onConfirm } = render();
    const textarea = host.querySelector("textarea") as HTMLTextAreaElement;
    act(() => {
      const setValue = Object.getOwnPropertyDescriptor(HTMLTextAreaElement.prototype, "value")!.set!;
      setValue.call(textarea, "  Chargeback risk  ");
      textarea.dispatchEvent(new Event("input", { bubbles: true }));
    });
    expect(confirmButton().disabled).toBe(false);
    act(() => host.querySelector("form")!.dispatchEvent(new Event("submit", { bubbles: true, cancelable: true })));
    expect(onConfirm).toHaveBeenCalledWith("Chargeback risk");
  });

  it("cancels on Escape", () => {
    const { onCancel } = render();
    act(() => host.querySelector("form")!.dispatchEvent(new KeyboardEvent("keydown", { key: "Escape", bubbles: true })));
    expect(onCancel).toHaveBeenCalledTimes(1);
  });
});
