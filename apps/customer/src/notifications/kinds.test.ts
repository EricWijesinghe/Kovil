import { describe, expect, it } from "vitest";
import type { KindPreference } from "../api/commerceTypes";
import { KIND_GROUPS, groupEnabled, mergeKinds } from "./kinds";

const all = (enabled: boolean): KindPreference[] =>
  KIND_GROUPS.flatMap((g) => g.kinds.map((kind) => ({ kind, enabled })));

describe("kind groups", () => {
  it("covers every switchable kind exactly once", () => {
    const kinds = KIND_GROUPS.flatMap((g) => g.kinds);
    expect(new Set(kinds).size).toBe(kinds.length);
    expect(kinds).toHaveLength(9);
  });

  it("is on only when every kind in the group is on", () => {
    const community = KIND_GROUPS.find((g) => g.id === "community")!;
    const items: KindPreference[] = [
      { kind: "COMMUNITY_COMMENT", enabled: true },
      { kind: "QNA_ANSWER", enabled: false },
    ];
    expect(groupEnabled(items, community)).toBe(false);
    expect(groupEnabled(all(true), community)).toBe(true);
  });

  it("treats a missing kind as on", () => {
    const chat = KIND_GROUPS.find((g) => g.id === "chat")!;
    expect(groupEnabled([], chat)).toBe(true);
  });

  it("merges saved kinds and keeps the rest", () => {
    const merged = mergeKinds(all(true), [{ kind: "CHAT", enabled: false }]);
    expect(merged.find((i) => i.kind === "CHAT")?.enabled).toBe(false);
    expect(merged.find((i) => i.kind === "ORDER")?.enabled).toBe(true);
    expect(merged).toHaveLength(9);
  });
});
