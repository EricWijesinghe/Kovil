import { describe, expect, it } from "vitest";
import {
  KIND_ICON,
  appendPage,
  badgeLabel,
  markAllItemsRead,
  markItemRead,
  safeRoute,
  type InboxItem,
} from "./inboxModel";

describe("KIND_ICON", () => {
  it("gives every inbox family a line icon", () => {
    expect(KIND_ICON.DEAL).toBe("heart");
    expect(Object.keys(KIND_ICON)).toHaveLength(9);
  });

  it("gives refund-complete items the wallet icon", () => {
    expect(KIND_ICON.REFUND).toBe("wallet");
  });
});

const item = (id: string, read = false): InboxItem => ({
  id,
  kind: "ORDER",
  category: "SERVICE",
  title: id,
  body: "",
  deepLink: null,
  createdAt: "2026-12-07T00:00:00Z",
  read,
});

describe("badgeLabel", () => {
  it("hides at zero and caps at 99+", () => {
    expect(badgeLabel(0)).toBeNull();
    expect(badgeLabel(7)).toBe("7");
    expect(badgeLabel(99)).toBe("99");
    expect(badgeLabel(100)).toBe("99+");
  });
});

describe("safeRoute", () => {
  it("keeps in-app paths only", () => {
    expect(safeRoute("/orders/abc")).toBe("/orders/abc");
    expect(safeRoute("https://evil.test")).toBeNull();
    expect(safeRoute("//evil.test")).toBeNull();
    expect(safeRoute(null)).toBeNull();
    // Order notices carry the order id (notify InboxLinks); the app's /orders/[id] route takes it.
    const orderId = "0190a000-0000-7000-8000-000000000001";
    expect(safeRoute(`/orders/${orderId}`)).toBe(`/orders/${orderId}`);
  });
});

describe("list helpers", () => {
  it("appendPage skips ids already shown", () => {
    const merged = appendPage([item("a"), item("b")], [item("b"), item("c")]);
    expect(merged.map((i) => i.id)).toEqual(["a", "b", "c"]);
  });

  it("markItemRead flips only the target and leaves others untouched", () => {
    const after = markItemRead([item("a"), item("b")], "a");
    expect(after.map((i) => i.read)).toEqual([true, false]);
  });

  it("markAllItemsRead marks every item", () => {
    expect(markAllItemsRead([item("a"), item("b", true)]).every((i) => i.read)).toBe(true);
  });
});
