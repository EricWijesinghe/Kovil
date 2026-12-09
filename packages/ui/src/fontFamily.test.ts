import { describe, expect, it } from "vitest";
import { fontFamily, KOVIL_WORDMARK } from "./fontFamily";
import { ICON_STROKE } from "./icons/paths";

describe("logo lockup", () => {
  it("sets 'kovil' in the brand face and 'STYLE' in the tag face", () => {
    expect(KOVIL_WORDMARK).toEqual({ brand: "kovil", tag: "STYLE" });
    expect(fontFamily.logoBrand).toBe("Poppins-ExtraBold");
    expect(fontFamily.logoTag).toBe("Montserrat-Black");
  });

  it("names every bundled Pretendard weight the Txt scale uses", () => {
    expect(fontFamily.body).toEqual({
      "400": "Pretendard-Regular",
      "600": "Pretendard-SemiBold",
      "700": "Pretendard-Bold",
      "800": "Pretendard-ExtraBold",
    });
  });
});

describe("icon stroke", () => {
  it("uses the 1.8 px stroke from the icon spec", () => {
    expect(ICON_STROKE).toBe(1.8);
  });
});
