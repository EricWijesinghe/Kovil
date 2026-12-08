import { describe, expect, it } from "vitest";
import { fontFamily, KOVIL_WORDMARK } from "./fontFamily";
import { ICON_STROKE } from "./icons/paths";

describe("logo lockup", () => {
  it("sets 'kovil' in the brand face and 'STYLE' in the tag face", () => {
    expect(KOVIL_WORDMARK).toEqual({ brand: "kovil", tag: "STYLE" });
    expect(fontFamily.logoBrand).toBe("Poppins");
    expect(fontFamily.logoTag).toBe("Montserrat");
    expect(fontFamily.body).toBe("Pretendard");
  });
});

describe("icon stroke", () => {
  it("uses the 1.8 px stroke from the icon spec", () => {
    expect(ICON_STROKE).toBe(1.8);
  });
});
