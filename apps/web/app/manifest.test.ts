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

  it("ships 192 and 512 PNG icons for installability", () => {
    const png = (size: string) => m.icons?.find((i) => i.sizes === size && i.type === "image/png");
    expect(png("192x192")?.src).toBe("/icon-192.png");
    expect(png("512x512")?.src).toBe("/icon-512.png");
  });
});
