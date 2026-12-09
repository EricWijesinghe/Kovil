import { describe, expect, it } from "vitest";
import { tokenCss } from "./tokens";

describe("tokenCss", () => {
  it("emits color tokens as custom properties", () => {
    expect(tokenCss).toContain("--k-color-light-bg: #FFFFFF;");
  });

  it("resolves alias references to concrete colours", () => {
    expect(tokenCss).toContain("--k-color-action-bg: #111111;");
    // Only the :root block braces may remain; no unresolved "{group.token}" references.
    expect(tokenCss.slice(":root{".length)).not.toContain("{");
  });

  it("adds px units to radius dimensions only and drops the blur token", () => {
    expect(tokenCss).toContain("--k-radius-lg: 10px;");
    expect(tokenCss).not.toContain("--k-blur-");
    expect(tokenCss).toContain("--k-motion-spring-damping: 18;");
  });
});
