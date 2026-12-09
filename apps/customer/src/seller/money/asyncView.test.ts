import { describe, expect, it } from "vitest";
import { listView } from "./asyncView";

describe("listView", () => {
  it("maps loading and error straight through", () => {
    expect(listView({ status: "loading" })).toBe("loading");
    expect(listView({ status: "error" })).toBe("error");
  });

  it("treats a ready list with no rows as empty", () => {
    expect(listView({ status: "ready", data: [] })).toBe("empty");
  });

  it("treats a ready list with rows as ready", () => {
    expect(listView({ status: "ready", data: [1] })).toBe("ready");
  });
});
