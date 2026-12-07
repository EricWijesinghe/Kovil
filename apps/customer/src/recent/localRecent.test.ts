import { describe, expect, it } from "vitest";
import { RECENT_CAP, addLocalRecent, parseLocalRecent, type LocalRecentEntry } from "./localRecent";

const at = (n: number) => new Date(Date.UTC(2026, 0, 1, 0, 0, n)).toISOString();

describe("addLocalRecent", () => {
  it("puts the newest first and dedupes by product", () => {
    const first = addLocalRecent([], "a", at(1));
    const second = addLocalRecent(first, "b", at(2));
    const again = addLocalRecent(second, "a", at(3));
    expect(again.map((e) => e.id)).toEqual(["a", "b"]);
    expect(again[0]?.viewedAt).toBe(at(3));
  });

  it("caps at RECENT_CAP, dropping the oldest", () => {
    let list: LocalRecentEntry[] = [];
    for (let i = 0; i <= RECENT_CAP; i++) list = addLocalRecent(list, `p${i}`, at(i));
    expect(list).toHaveLength(RECENT_CAP);
    expect(list[0]?.id).toBe(`p${RECENT_CAP}`);
    expect(list.at(-1)?.id).toBe("p1");
  });

  it("does not mutate its input", () => {
    const input: LocalRecentEntry[] = [{ id: "a", viewedAt: at(1) }];
    addLocalRecent(input, "b", at(2));
    expect(input).toEqual([{ id: "a", viewedAt: at(1) }]);
  });
});

describe("parseLocalRecent", () => {
  it("returns empty for missing, corrupt or non-array storage", () => {
    expect(parseLocalRecent(null)).toEqual([]);
    expect(parseLocalRecent("{not json")).toEqual([]);
    expect(parseLocalRecent('{"id":"a"}')).toEqual([]);
  });

  it("drops malformed entries and keeps valid ones", () => {
    const raw = JSON.stringify([{ id: "a", viewedAt: at(1) }, { id: 3 }, null, { id: "b", viewedAt: at(2) }]);
    expect(parseLocalRecent(raw).map((e) => e.id)).toEqual(["a", "b"]);
  });
});
