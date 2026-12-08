import { describe, expect, it } from "vitest";
import manifest from "./manifest";

describe("web app manifest (C-01 install)", () => {
  const m = manifest();

  it("launches standalone at the storefront root", () => {
    expect(m.display).toBe("standalone");
    expect(m.start_url).toBe("/");
    expect(m.scope).toBe("/");
  });

  it("names the app and sets neutral theme colours", () => {
    expect(m.name).toBe("KOVIL");
    expect(m.short_name).toBe("KOVIL");
    expect(m.theme_color).toBe("#111111");
    expect(m.background_color).toBe("#FFFFFF");
  });

  it("ships at least one icon with a real type", () => {
    expect(m.icons?.length).toBeGreaterThan(0);
    expect(m.icons?.[0]?.type).toBe("image/svg+xml");
  });
});
