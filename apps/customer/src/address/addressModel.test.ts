import { describe, expect, it } from "vitest";
import type { Address } from "../api/address";
import { defaultRequest, draftFrom, preferredAddress, withDefault } from "./addressModel";

const base: Address = {
  id: "a1", recipient: "Kim", phone: "01012345678", countryCode: "KR", postalCode: "06236",
  roadAddressKo: "서울 강남구 테헤란로 1", roadAddressEn: "1 Teheran-ro", detail: "101dong", isDefault: false,
};
const other: Address = { ...base, id: "a2", recipient: "Lee", isDefault: true };

describe("draftFrom", () => {
  it("keeps every saved field and the default flag", () => {
    expect(draftFrom(other)).toEqual({
      recipient: "Lee", phone: "01012345678", countryCode: "KR", postalCode: "06236",
      roadAddressKo: "서울 강남구 테헤란로 1", roadAddressEn: "1 Teheran-ro", detail: "101dong", isDefault: true,
    });
  });
  it("uses an empty road address when none is saved", () => {
    expect(draftFrom({ ...base, roadAddressKo: undefined }).roadAddressKo).toBe("");
  });
});

describe("defaultRequest", () => {
  it("sends the full record with isDefault set", () => {
    const body = defaultRequest(base);
    expect(body.isDefault).toBe(true);
    expect(body.detail).toBe(base.detail);
    expect(body).not.toHaveProperty("id");
  });
});

describe("withDefault", () => {
  it("marks exactly one address as default without mutating the input", () => {
    const list = [base, other];
    const next = withDefault(list, "a1");
    expect(next.map((a) => a.isDefault)).toEqual([true, false]);
    expect(list[1]?.isDefault).toBe(true);
  });
});

describe("preferredAddress", () => {
  it("keeps the current choice while it is still saved", () => {
    expect(preferredAddress([base, other], "a1")?.id).toBe("a1");
  });
  it("falls back to the default, then the first entry", () => {
    expect(preferredAddress([base, other], "gone")?.id).toBe("a2");
    expect(preferredAddress([base], undefined)?.id).toBe("a1");
  });
  it("is undefined for an empty list", () => {
    expect(preferredAddress([])).toBeUndefined();
  });
});
