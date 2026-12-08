import { describe, expect, it } from "vitest";
import { budgetProblems, initialScripts, sellerLeaks, sumSizes } from "./web-bundle-budget.mjs";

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

  it("flags only eager files that contain the seller marker", () => {
    const problems = sellerLeaks([
      { src: "/entry.js", text: "const a = 1;" },
      { src: "/__common.js", text: 't("sellerMoney.account.bank")' },
    ]);
    expect(problems).toHaveLength(1);
    expect(problems[0]).toContain("/__common.js");
  });
});
