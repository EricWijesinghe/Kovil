import { describe, expect, it } from "vitest";
import type { SizeReference, SizeRow } from "../api/types";
import { countrySizeLabel, hasReference } from "./sizeReference";

const refs = [{ size: "66", us: "8", eu: "36", uk: "10", jp: "9" }] as SizeReference[];
const known = { size: "66", chestCm: 55 } as SizeRow;
const unknown = { size: "XL", chestCm: 60 } as SizeRow;

describe("countrySizeLabel", () => {
  it("returns the buyer's country size for a converted row", () => {
    expect(countrySizeLabel(known, refs, "us")).toBe("8");
    expect(countrySizeLabel(known, refs, "eu")).toBe("36");
    expect(countrySizeLabel(known, refs, "uk")).toBe("10");
    expect(countrySizeLabel(known, refs, "jp")).toBe("9");
  });

  it("keeps the seller's size label when there is no conversion", () => {
    expect(countrySizeLabel(unknown, refs, "us")).toBe("XL");
  });

  it("keeps the seller's size label when the system has no value", () => {
    expect(countrySizeLabel(known, [{ size: "66" } as SizeReference], "eu")).toBe("66");
  });
});

describe("hasReference", () => {
  it("tells converted rows from unconverted ones", () => {
    expect(hasReference(known, refs)).toBe(true);
    expect(hasReference(unknown, refs)).toBe(false);
    expect(hasReference(known, [])).toBe(false);
  });
});
