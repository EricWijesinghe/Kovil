import { createRoot } from "react-dom/client";
import { act, type ReactElement } from "react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { EmptyState, Failed, Loading } from "./primitives";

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

describe("EmptyState", () => {
  it("renders the shared empty label", () => {
    const host = render(<EmptyState label="Nothing here" />);
    expect(host.textContent).toBe("Nothing here");
  });
});

describe("Failed", () => {
  it("shows the message as an alert and wires retry", () => {
    const onRetry = vi.fn();
    const host = render(<Failed message="Boom" retryLabel="Retry" onRetry={onRetry} />);
    expect(host.querySelector('[role="alert"]')?.textContent).toBe("Boom");
    act(() => host.querySelector("button")?.click());
    expect(onRetry).toHaveBeenCalledTimes(1);
  });
});

describe("Loading", () => {
  it("keeps the label for screen readers", () => {
    const host = render(<Loading label="Loading" />);
    expect(host.querySelector('[role="status"]')?.textContent).toContain("Loading");
  });
});
