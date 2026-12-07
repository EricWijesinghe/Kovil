import { describe, expect, it } from "vitest";
import { budgetProblems, initialScripts, sumSizes } from "./web-bundle-budget.mjs";

describe("home-route JS budget", () => {
  it("reads only the script tags the home HTML loads", () => {
    const html = '<script src="/a.js" defer></script><link rel="preload" href="/x.js">';
    expect(initialScripts(html)).toEqual(["/a.js"]);
  });

  it("sums sizes and reports only when over budget", () => {
    const { total } = sumSizes([{ src: "/a.js", bytes: 40 }, { src: "/b.js", bytes: 60 }]);
    expect(total).toBe(100);
    expect(budgetProblems(100, 100)).toEqual([]);
    expect(budgetProblems(101, 100)).toHaveLength(1);
  });
});
