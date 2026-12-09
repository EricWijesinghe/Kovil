import { describe, expect, it } from "vitest";
import { applyCandidate, defaultSearchLang, koreanTwin } from "./search";
import type { AddressRequest } from "../api/address";

const draft: AddressRequest = { recipient: "Mia", phone: "01012345678", countryCode: "KR", postalCode: "", roadAddressKo: "", detail: "302" };
const hit = { roadAddress: "12, World Cup buk-ro 4-gil, Mapo-gu, Seoul", zipCode: "04001", admCode: "1144010100" };
const korean = { roadAddress: "서울 마포구 월드컵북로4길 12", zipCode: "04001", admCode: "1144010100" };

describe("defaultSearchLang", () => {
  it("searches Korean only for the Korean UI", () => {
    expect(defaultSearchLang("ko")).toBe("KO");
    expect(defaultSearchLang("en")).toBe("EN");
    expect(defaultSearchLang("ja")).toBe("EN");
  });
});

describe("koreanTwin", () => {
  it("finds the Korean candidate with the same postal and legal-dong code", () => {
    expect(koreanTwin(hit, [{ roadAddress: "other", zipCode: "04001", admCode: "9" }, korean])).toEqual(korean);
  });

  it("returns nothing when no candidate matches or the pick has no codes", () => {
    expect(koreanTwin(hit, [{ roadAddress: "x", zipCode: "99999", admCode: "1144010100" }])).toBeUndefined();
    expect(koreanTwin({ roadAddress: "x" }, [korean])).toBeUndefined();
  });
});

describe("applyCandidate", () => {
  it("writes an English pick to the English road, and the Korean road when its twin is known", () => {
    const next = applyCandidate(draft, "EN", hit, korean);
    expect(next).toMatchObject({ roadAddressEn: hit.roadAddress, roadAddressKo: korean.roadAddress, postalCode: "04001", detail: "302" });
  });

  it("leaves the Korean road blank for an English pick without a twin", () => {
    const next = applyCandidate(draft, "EN", hit);
    expect(next).toMatchObject({ roadAddressEn: hit.roadAddress, roadAddressKo: "", postalCode: "04001" });
  });

  it("writes a Korean pick to the Korean road", () => {
    const next = applyCandidate(draft, "KO", korean);
    expect(next.roadAddressKo).toBe(korean.roadAddress);
    expect(next.roadAddressEn).toBeUndefined();
  });

  it("does not mutate the draft", () => {
    applyCandidate(draft, "KO", hit);
    expect(draft.postalCode).toBe("");
  });
});
