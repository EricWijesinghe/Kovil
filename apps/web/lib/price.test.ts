import { describe, expect, it } from "vitest";
import { formatKrw } from "./price";

describe("formatKrw", () => {
  it("emits exactly one won sign and no currency code", () => {
    const out = formatKrw(9900, "ko-KR");
    expect(out.match(/₩/g)).toHaveLength(1);
    expect(out).not.toContain("KRW");
  });
});
