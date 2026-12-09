import { describe, expect, it } from "vitest";
import { firstAddressError, hasLatin, toAddressRequest } from "./validate";

const ok = {
  recipient: "Kim", phone: "010-1234-5678", countryCode: "KR", postalCode: "06236", roadAddressKo: "서울 강남구 테헤란로 1", detail: "101동",
};

describe("firstAddressError", () => {
  it("accepts a complete Korean draft", () => {
    expect(firstAddressError(ok)).toBeNull();
  });

  it("accepts an English recipient name", () => {
    expect(firstAddressError({ ...ok, recipient: "Mia O'Neil-Park" })).toBeNull();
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

describe("C-37 name and Korean mobile", () => {
  it("accepts an English recipient name", () => {
    expect(firstAddressError({ ...ok, recipient: "Min-ji Kim" })).toBeNull();
  });

  it("accepts a Korean mobile or a foreign E.164 number, rejects other shapes", () => {
    expect(firstAddressError({ ...ok, phone: "+821012345678" })).toBeNull();
    expect(firstAddressError({ ...ok, phone: "+1 415 555 0100" })).toBeNull();
    expect(firstAddressError({ ...ok, phone: "02-123-4567" })).toBe("phone");
    expect(firstAddressError({ ...ok, phone: "4155550100" })).toBe("phone");
  });
});

describe("detail is dong/ho numbers only", () => {
  it("rejects Latin letters in the detail address", () => {
    expect(hasLatin("101-1203")).toBe(false);
    expect(hasLatin("101동 A1203")).toBe(true);
    expect(firstAddressError({ ...ok, detail: "101-1203" })).toBeNull();
    expect(firstAddressError({ ...ok, detail: "Apt 12" })).toBe("detail");
  });
});
