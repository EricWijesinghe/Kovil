import { describe, expect, it } from "vitest";
import { firstAddressError, toAddressRequest } from "./validate";

const ok = {
  recipient: "Kim", phone: "010-1234-5678", countryCode: "KR", postalCode: "06236", roadAddressKo: "서울 강남구 테헤란로 1", detail: "101동",
};

describe("firstAddressError", () => {
  it("accepts a complete Korean draft", () => {
    expect(firstAddressError(ok)).toBeNull();
  });

  it("flags the first invalid field", () => {
    expect(firstAddressError({ ...ok, recipient: "  " })).toBe("recipient");
    expect(firstAddressError({ ...ok, phone: "12" })).toBe("phone");
    expect(firstAddressError({ ...ok, postalCode: "6236" })).toBe("postalCode");
    expect(firstAddressError({ ...ok, roadAddressKo: undefined })).toBe("roadAddressKo");
    expect(firstAddressError({ ...ok, detail: "" })).toBe("detail");
  });
});

describe("toAddressRequest", () => {
  it("strips phone separators and forces KR", () => {
    const out = toAddressRequest({ ...ok, countryCode: "US" });
    expect(out.phone).toBe("01012345678");
    expect(out.countryCode).toBe("KR");
    expect(firstAddressError(out)).toBeNull();
  });
});
