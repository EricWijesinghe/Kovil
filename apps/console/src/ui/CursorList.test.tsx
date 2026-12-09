import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { act } from "react";
import { createRoot, type Root } from "react-dom/client";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import type { Page } from "../api/types";
import { CursorList } from "./CursorList";

(globalThis as { IS_REACT_ACT_ENVIRONMENT?: boolean }).IS_REACT_ACT_ENVIRONMENT = true;

describe("CursorList", () => {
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

  it("keeps the load-more control when the first page has no rows but more pages exist", async () => {
    const fetchPage = vi.fn((cursor: string | undefined) =>
      Promise.resolve<Page<string>>(cursor === undefined ? { items: [], nextCursor: "next" } : { items: ["today"], nextCursor: null }),
    );
    const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });

    await act(async () => {
      root.render(
        <QueryClientProvider client={client}>
          <CursorList queryKey={["t"]} fetchPage={fetchPage} emptyLabel="none" renderItem={(s) => <span>{s}</span>} />
        </QueryClientProvider>,
      );
    });
    await act(async () => {
      await new Promise((resolve) => setTimeout(resolve, 0));
    });

    const more = [...host.querySelectorAll("button")];
    expect(more).toHaveLength(1);
    await act(async () => more[0]?.click());
    await act(async () => {
      await new Promise((resolve) => setTimeout(resolve, 0));
    });
    expect(host.textContent).toContain("today");
  });
});
