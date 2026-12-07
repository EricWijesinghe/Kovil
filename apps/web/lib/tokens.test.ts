import { describe, expect, it } from "vitest";
import { tokenCss } from "./tokens";

describe("tokenCss", () => {
  it("emits color tokens as custom properties", () => {
    expect(tokenCss).toContain("--k-color-ink: #07061A;");
  });

  it("adds px units to blur and radius dimensions only", () => {
    expect(tokenCss).toContain("--k-blur-glass: 28px;");
    expect(tokenCss).toContain("--k-motion-spring-damping: 18;");
  });
});
