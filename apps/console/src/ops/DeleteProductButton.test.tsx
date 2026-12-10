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
          <DeleteProductButton productId="p-1" title="무드 니트 베스트" seller="디어민" />
        </QueryClientProvider>,
      );
    });

  const openDialog = () => act(() => host.querySelector("button")?.click());
  const radio = (value: string) => document.body.querySelector(`input[type="radio"][value="${value}"]`) as HTMLInputElement;
  const pick = (value: string) => act(() => radio(value).click());
  const memo = () => document.body.querySelector("textarea") as HTMLTextAreaElement;
  const setMemo = (value: string) => {
    Object.getOwnPropertyDescriptor(HTMLTextAreaElement.prototype, "value")?.set?.call(memo(), value);
    act(() => {
      memo().dispatchEvent(new Event("input", { bubbles: true }));
    });
  };
  const submit = () => [...document.body.querySelectorAll("button")].at(-1) as HTMLButtonElement;

  it("opens the modal with title, subtitle and six radio reasons, and keeps delete disabled until one is chosen", () => {
    render();
    openDialog();

    expect(document.body.querySelector('[role="dialog"][aria-modal="true"]')).not.toBeNull();
    expect(document.body.querySelector("h3")?.textContent).toBe("Delete product");
    expect(document.body.textContent).toContain("무드 니트 베스트 · 디어민 · p-1");
    expect(document.body.querySelectorAll('input[type="radio"]')).toHaveLength(6);
    expect(radio("PRICING_ERROR").checked).toBe(false);
    expect(submit().disabled).toBe(true);
  });

  it("submits the coded reason and memo", async () => {
    render();
    openDialog();

    pick("IMAGE_THEFT");
    expect(submit().disabled).toBe(false);
    await act(async () => submit().click());

    expect(takedownProduct).toHaveBeenCalledWith("p-1", expect.objectContaining({ reason: "IMAGE_THEFT" }));
  });

  it("requires a memo when the reason is Other", () => {
    render();
    openDialog();
    pick("OTHER");
    setMemo("");

    expect(submit().disabled).toBe(true);
  });
});
