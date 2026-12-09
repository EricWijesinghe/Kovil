import { describe, expect, it, vi } from "vitest";
import { collectPages, type CursorPage } from "./api";

describe("collectPages", () => {
  it("follows nextCursor until the last page", async () => {
    const pages: Record<string, CursorPage<number>> = {
      start: { items: [1, 2], nextCursor: "c1" },
      c1: { items: [3], nextCursor: "c2" },
      c2: { items: [4], nextCursor: null },
    };
    const fetchPage = vi.fn(async (cursor: string | null) => pages[cursor ?? "start"] as CursorPage<number>);

    await expect(collectPages(fetchPage)).resolves.toEqual([1, 2, 3, 4]);
    expect(fetchPage.mock.calls.map((c) => c[0])).toEqual([null, "c1", "c2"]);
  });

  it("stops at the page cap even when more pages remain", async () => {
    const fetchPage = vi.fn(async () => ({ items: [0], nextCursor: "more" }));

    await expect(collectPages(fetchPage, 3)).resolves.toHaveLength(3);
    expect(fetchPage).toHaveBeenCalledTimes(3);
  });
});
