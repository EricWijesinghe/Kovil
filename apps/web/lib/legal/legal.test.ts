import { describe, expect, it } from "vitest";
import { LEGAL_DOCS, LEGAL_KINDS, isLegalKind, legalLang } from "@/content/legal";
import { TBD, readBusinessInfo } from "./business";
import { legalCopy } from "./copy";

describe("readBusinessInfo", () => {
  it("marks every unset field TBD", () => {
    const info = readBusinessInfo({});
    expect(Object.values(info).every((v) => v === TBD)).toBe(true);
  });

  it("uses trimmed env values and ignores blank ones", () => {
    const info = readBusinessInfo({ KOVIL_BIZ_NAME: "  Acme  ", KOVIL_BIZ_REG_NO: "   " });
    expect(info.name).toBe("Acme");
    expect(info.registrationNo).toBe(TBD);
  });
});

describe("legal content", () => {
  it("has a version and date for every document", () => {
    for (const kind of LEGAL_KINDS.filter((k) => k !== "business")) {
      const doc = LEGAL_DOCS[kind];
      expect(doc.version).toMatch(/^\d{4}\.\d{2}-v\d+$/);
      expect(doc.effectiveDate).toMatch(/^\d{4}-\d{2}-\d{2}$/);
    }
  });

  it("has non-empty ko and en blocks for every document", () => {
    for (const kind of LEGAL_KINDS.filter((k) => k !== "business")) {
      expect(LEGAL_DOCS[kind].blocks.ko.length).toBeGreaterThan(0);
      expect(LEGAL_DOCS[kind].blocks.en.length).toBeGreaterThan(0);
    }
  });

  it("carries the intermediary notice in both languages", () => {
    expect(legalCopy("ko").intermediary).toContain("통신판매중개자이며 통신판매의 당사자가 아닙니다");
    expect(legalCopy("en").intermediary).toContain("mail-order intermediary");
  });

  it("falls back to English for untranslated locales", () => {
    expect(legalLang("ko")).toBe("ko");
    expect(legalLang("ja")).toBe("en");
  });

  it("rejects unknown legal kinds", () => {
    expect(isLegalKind("terms")).toBe(true);
    expect(isLegalKind("admin")).toBe(false);
  });
});
