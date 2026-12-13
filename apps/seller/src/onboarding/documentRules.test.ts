import { describe, expect, it } from "vitest";
import { checkDocFile, docContentType, MAX_DOC_BYTES, missingDocTypes, pollUntilReady, type MediaPhase } from "./documentRules";

const file = (name: string, type = "", size = 1024) => ({ name, type, size });

describe("docContentType", () => {
  it("maps the accepted extensions to their content types, ignoring case", () => {
    expect(docContentType(file("business.pdf", "application/pdf"))).toBe("application/pdf");
    expect(docContentType(file("scan.JPG"))).toBe("image/jpeg");
    expect(docContentType(file("scan.jpeg", "image/jpeg"))).toBe("image/jpeg");
    expect(docContentType(file("scan.png"))).toBe("image/png");
  });

  it("rejects other extensions and files with no extension", () => {
    expect(docContentType(file("scan.webp"))).toBeNull();
    expect(docContentType(file("scan.gif"))).toBeNull();
    expect(docContentType(file("scan"))).toBeNull();
    expect(docContentType(file("constructor"))).toBeNull();
  });

  it("rejects a browser MIME that disagrees with the extension, and accepts an empty one", () => {
    expect(docContentType(file("scan.png", "image/jpeg"))).toBeNull();
    expect(docContentType(file("scan.png", ""))).toBe("image/png");
  });
});

describe("checkDocFile", () => {
  it("flags a disallowed type", () => {
    expect(checkDocFile(file("notes.txt", "text/plain"))).toBe("type");
  });

  it("flags an empty file", () => {
    expect(checkDocFile(file("scan.png", "", 0))).toBe("empty");
  });

  it("accepts a file at exactly the size limit and flags one byte more", () => {
    expect(checkDocFile(file("scan.png", "", MAX_DOC_BYTES))).toBeNull();
    expect(checkDocFile(file("scan.png", "", MAX_DOC_BYTES + 1))).toBe("size");
  });
});

describe("missingDocTypes", () => {
  it("lists every slot until all three are attached", () => {
    expect(missingDocTypes([])).toEqual(["BUSINESS_REG", "SALES_REG", "BANK_BOOK"]);
    expect(missingDocTypes(["SALES_REG"])).toEqual(["BUSINESS_REG", "BANK_BOOK"]);
    expect(missingDocTypes(["BUSINESS_REG", "SALES_REG", "BANK_BOOK"])).toEqual([]);
  });
});

describe("pollUntilReady", () => {
  const scripted = (phases: readonly MediaPhase[]) => {
    const queue = [...phases];
    const sleeps: number[] = [];
    return {
      read: async (): Promise<MediaPhase> => queue.shift() ?? "PROCESSING",
      sleep: async (ms: number): Promise<void> => {
        sleeps.push(ms);
      },
      sleeps,
    };
  };

  it("returns READY without sleeping after the READY read", async () => {
    const s = scripted(["UPLOADED", "PROCESSING", "READY"]);
    await expect(pollUntilReady(s.read, s.sleep, { intervalMs: 5, maxAttempts: 10 })).resolves.toBe("READY");
    expect(s.sleeps).toEqual([5, 5]);
  });

  it("fails fast on REJECTED or FAILED", async () => {
    const s = scripted(["PROCESSING", "REJECTED"]);
    await expect(pollUntilReady(s.read, s.sleep, { intervalMs: 5, maxAttempts: 10 })).resolves.toBe("FAILED");
  });

  it("gives up after maxAttempts reads with maxAttempts minus one sleeps", async () => {
    const s = scripted([]);
    await expect(pollUntilReady(s.read, s.sleep, { intervalMs: 5, maxAttempts: 3 })).resolves.toBe("TIMEOUT");
    expect(s.sleeps).toEqual([5, 5]);
  });
});
