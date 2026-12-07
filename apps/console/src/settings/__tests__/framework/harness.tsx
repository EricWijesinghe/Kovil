import { act, type ReactElement } from "react";
import { createRoot, type Root } from "react-dom/client";

// Minimal render helper: avoids adding @testing-library/react to the console package.
let root: Root | undefined;
let host: HTMLDivElement | undefined;

export function renderUi(ui: ReactElement): HTMLDivElement {
  host = document.createElement("div");
  document.body.append(host);
  root = createRoot(host);
  act(() => root?.render(ui));
  return host;
}

export function cleanup(): void {
  if (root) act(() => root?.unmount());
  host?.remove();
  root = undefined;
  host = undefined;
}

/** Sets a controlled input's value through the native setter so React's onChange fires. */
export function typeInto(el: HTMLInputElement | HTMLTextAreaElement, value: string): void {
  const proto = el instanceof HTMLTextAreaElement ? HTMLTextAreaElement.prototype : HTMLInputElement.prototype;
  const setter = Object.getOwnPropertyDescriptor(proto, "value")?.set;
  act(() => {
    setter?.call(el, value);
    el.dispatchEvent(new Event("input", { bubbles: true }));
  });
}
