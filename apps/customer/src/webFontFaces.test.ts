import { describe, expect, it } from "vitest";
import { fontFamily } from "../../../packages/ui/src/fontFamily";
import { KOVIL_WEB_FONT_FACES } from "./webFontFaces";

describe("web @font-face list", () => {
  it("registers every family the UI names, under the same name", () => {
    const registered = KOVIL_WEB_FONT_FACES.map(([family]) => family);
    const named = [...Object.values(fontFamily.body), fontFamily.logoBrand, fontFamily.logoTag];
    for (const family of named) expect(registered).toContain(family);
  });

  it("points each face at a woff2 under /fonts", () => {
    for (const [, file] of KOVIL_WEB_FONT_FACES) expect(file).toMatch(/^[\w-]+\.woff2$/);
  });
});
