import { readFileSync } from "node:fs";
import { describe, expect, it } from "vitest";

// A custom web root must render the router's headNodes and bodyNodes, or expo-router drops every entry script and the app never hydrates.
describe("web document root", () => {
  const source = readFileSync(new URL("../../app/+html.tsx", import.meta.url), "utf8");

  it("renders the router head and body nodes", () => {
    expect(source).toContain("{headNodes}");
    expect(source).toContain("{bodyNodes}");
  });
});
