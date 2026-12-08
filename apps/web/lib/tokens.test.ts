import { describe, expect, it } from "vitest";
import { tokenCss } from "./tokens";

describe("tokenCss", () => {
  it("emits color tokens as custom properties", () => {
    expect(tokenCss).toContain("--k-color-page: #FFFFFF;");
  });

  it("resolves alias references to concrete colours", () => {
    expect(tokenCss).toContain("--k-color-action-bg: #111111;");
    // Only the :root block braces may remain; no unresolved "{group.token}" references.
    expect(tokenCss.slice(":root{".length)).not.toContain("{");
  });

  it("adds px units to blur and radius dimensions only", () => {
    expect(tokenCss).toContain("--k-blur-glass: 20px;");
    expect(tokenCss).toContain("--k-motion-spring-damping: 18;");
  });
});
