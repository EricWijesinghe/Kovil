import { describe, expect, it } from "vitest";
import { contentSecurityPolicy } from "./security";

const env = { api: "https://api.example.test", media: "https://media.example.test" };

describe("contentSecurityPolicy", () => {
  it("disables framing entirely (no third-party frames, ads removed)", () => {
    const csp = contentSecurityPolicy(env, false);
    expect(csp).toContain("frame-src 'none'");
    expect(csp).toContain("frame-ancestors 'none'");
  });

  it("omits unsafe-eval outside development", () => {
    expect(contentSecurityPolicy(env, false)).not.toContain("unsafe-eval");
  });
});
