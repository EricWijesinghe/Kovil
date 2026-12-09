import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { act, type ReactNode } from "react";
import { createRoot, type Root } from "react-dom/client";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import type { Page } from "../api/types";
import { CursorList } from "./CursorList";

(globalThis as { IS_REACT_ACT_ENVIRONMENT?: boolean }).IS_REACT_ACT_ENVIRONMENT = true;

interface Row { id: string; tag: string }

const flush = async () => {
  for (let i = 0; i < 20; i++) await act(async () => { await new Promise((r) => setTimeout(r, 0)); });
};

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

  const render = (ui: (client: QueryClient) => ReactNode) => {
    const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    act(() => root.render(<QueryClientProvider client={client}>{ui(client)}</QueryClientProvider>));
  };

  it("keeps reading pages while a client filter hides every loaded row", async () => {
    const pages: Record<string, Page<Row>> = {
      start: { items: [{ id: "1", tag: "other" }], nextCursor: "p2" },
      p2: { items: [{ id: "2", tag: "other" }], nextCursor: "p3" },
      p3: { items: [{ id: "3", tag: "match" }], nextCursor: null },
    };
    const fetchPage = vi.fn((cursor?: string) => Promise.resolve(pages[cursor ?? "start"]!));
    render(() => (
      <CursorList<Row>
        queryKey={["t-scan"]}
        fetchPage={fetchPage}
        emptyLabel="none"
        filter={(r) => r.tag === "match"}
        renderItem={(r) => <span>{r.id}</span>}
      />
    ));
    await flush();
    expect(fetchPage).toHaveBeenCalledTimes(3);
    expect(host.textContent).toContain("3");
    expect(host.textContent).not.toContain("none");
  });

  it("shows the empty label once every page is read with no match", async () => {
    const fetchPage = vi.fn(() => Promise.resolve<Page<Row>>({ items: [{ id: "1", tag: "other" }], nextCursor: null }));
    render(() => (
      <CursorList<Row>
        queryKey={["t-empty"]}
        fetchPage={fetchPage}
        emptyLabel="none"
        filter={(r) => r.tag === "match"}
        renderItem={(r) => <span>{r.id}</span>}
      />
    ));
    await flush();
    expect(fetchPage).toHaveBeenCalledTimes(1);
    expect(host.textContent).toContain("none");
  });

  it("applies the sort to loaded rows", async () => {
    const fetchPage = () => Promise.resolve<Page<Row>>({ items: [{ id: "a", tag: "x" }, { id: "b", tag: "x" }], nextCursor: null });
    render(() => (
      <CursorList<Row>
        queryKey={["t-sort"]}
        fetchPage={fetchPage}
        emptyLabel="none"
        sort={(x, y) => y.id.localeCompare(x.id)}
        renderItem={(r) => <span>{r.id}</span>}
      />
    ));
    await flush();
    expect(host.textContent?.indexOf("b")).toBeLessThan(host.textContent?.indexOf("a") ?? -1);
  });
});
