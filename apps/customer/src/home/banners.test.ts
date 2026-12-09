import { describe, expect, it } from "vitest";
import { bannerIndicator } from "./banners";

describe("bannerIndicator", () => {
  it("shows the 1-based position over the total", () => {
    expect(bannerIndicator(0, 12)).toBe("1 / 12");
    expect(bannerIndicator(11, 12)).toBe("12 / 12");
  });
});
