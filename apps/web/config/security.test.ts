import { describe, expect, it } from "vitest";
import { contentSecurityPolicy } from "./security";

const env = { api: "https://api.example.test", ads: "https://ads-usercontent.example.test", media: "https://media.example.test" };

describe("contentSecurityPolicy", () => {
  it("allows frames only from the ads-usercontent origin", () => {
    const csp = contentSecurityPolicy(env, false);
    expect(csp).toContain("frame-src https://ads-usercontent.example.test");
    expect(csp).toContain("frame-ancestors 'none'");
  });

  it("disables framing entirely when no ads origin is configured", () => {
    expect(contentSecurityPolicy({ ...env, ads: "" }, false)).toContain("frame-src 'none'");
  });

  it("omits unsafe-eval outside development", () => {
    expect(contentSecurityPolicy(env, false)).not.toContain("unsafe-eval");
  });
});
