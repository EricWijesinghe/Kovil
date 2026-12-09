import { describe, expect, it } from "vitest";
import { applyCandidate, defaultSearchLang } from "./search";
import type { AddressRequest } from "../api/address";

const draft: AddressRequest = { recipient: "Mia", phone: "01012345678", countryCode: "KR", postalCode: "", roadAddressKo: "", detail: "302" };
const hit = { roadAddress: "12, World Cup buk-ro 4-gil, Mapo-gu, Seoul", zipCode: "04001" };

describe("defaultSearchLang", () => {
  it("searches Korean only for the Korean UI", () => {
    expect(defaultSearchLang("ko")).toBe("KO");
    expect(defaultSearchLang("en")).toBe("EN");
    expect(defaultSearchLang("ja")).toBe("EN");
  });
});

describe("applyCandidate", () => {
  it("writes an English pick to the English road and keeps the Korean road blank", () => {
    const next = applyCandidate(draft, "EN", hit);
    expect(next).toMatchObject({ roadAddressEn: hit.roadAddress, roadAddressKo: "", postalCode: "04001", detail: "302" });
  });

  it("writes a Korean pick to the Korean road", () => {
    const next = applyCandidate(draft, "KO", { roadAddress: "서울 마포구 월드컵북로4길 12", zipCode: "04001" });
    expect(next.roadAddressKo).toBe("서울 마포구 월드컵북로4길 12");
    expect(next.roadAddressEn).toBeUndefined();
  });

  it("does not mutate the draft", () => {
    applyCandidate(draft, "KO", hit);
    expect(draft.postalCode).toBe("");
  });
});
