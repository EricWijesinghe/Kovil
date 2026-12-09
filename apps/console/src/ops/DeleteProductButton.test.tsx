import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { act } from "react";
import { createRoot, type Root } from "react-dom/client";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { DeleteProductButton } from "./DeleteProductButton";

const takedownProduct = vi.fn((_id: string, _body: unknown) => Promise.resolve({}));
vi.mock("../api/instance", () => ({ api: { takedownProduct: (id: string, body: unknown) => takedownProduct(id, body) } }));

(globalThis as { IS_REACT_ACT_ENVIRONMENT?: boolean }).IS_REACT_ACT_ENVIRONMENT = true;

describe("DeleteProductButton", () => {
  let host: HTMLDivElement;
  let root: Root;

  beforeEach(() => {
    takedownProduct.mockClear();
    host = document.createElement("div");
    document.body.appendChild(host);
    root = createRoot(host);
  });

  afterEach(() => {
    act(() => root.unmount());
    host.remove();
  });

  const render = () =>
    act(() => {
      root.render(
        <QueryClientProvider client={new QueryClient({ defaultOptions: { mutations: { retry: false } } })}>
          <DeleteProductButton productId="p-1" />
        </QueryClientProvider>,
      );
    });

  const openDialog = () => act(() => host.querySelector("button")?.click());
  const setField = (el: HTMLSelectElement | HTMLTextAreaElement, value: string) => {
    const proto = el instanceof HTMLSelectElement ? HTMLSelectElement.prototype : HTMLTextAreaElement.prototype;
    Object.getOwnPropertyDescriptor(proto, "value")?.set?.call(el, value);
    el.dispatchEvent(new Event(el instanceof HTMLSelectElement ? "change" : "input", { bubbles: true }));
  };
  const submit = () => host.querySelectorAll("button").item(host.querySelectorAll("button").length - 1);
  const memo = () => host.querySelector("textarea") as HTMLTextAreaElement;
  const select = () => host.querySelector("select") as HTMLSelectElement;

  it("opens a modal dialog with the memo prefilled and submit disabled until a reason is chosen", () => {
    render();
    openDialog();

    expect(host.querySelector('[role="dialog"][aria-modal="true"]')).not.toBeNull();
    expect(memo().value).not.toBe("");
    expect(submit().disabled).toBe(true);
  });

  it("submits the coded reason and memo", async () => {
    render();
    openDialog();

    act(() => setField(select(), "IMAGE_THEFT"));
    expect(submit().disabled).toBe(false);
    await act(async () => submit().click());

    expect(takedownProduct).toHaveBeenCalledWith("p-1", expect.objectContaining({ reason: "IMAGE_THEFT" }));
  });

  it("requires a memo when the reason is Other", () => {
    render();
    openDialog();
    act(() => {
      setField(select(), "OTHER");
      setField(memo(), "");
    });

    expect(submit().disabled).toBe(true);
  });
});
