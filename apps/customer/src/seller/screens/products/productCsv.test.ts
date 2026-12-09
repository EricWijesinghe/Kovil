import { describe, expect, it } from "vitest";
import type { SellerProductListItem } from "../../../api/catalog";
import { csvCell, toCsv } from "./productCsv";

const product: SellerProductListItem = {
  id: "3f2a9c1e-0000-4000-8000-000000000000",
  title: 'Linen "relaxed" shirt',
  category: "Tops",
  priceKrw: 64_400,
  variants: [
    { id: "v1", size: "M", color: "Blue", stock: 3 },
    { id: "v2", size: "L", color: "Blue", stock: 2 },
  ],
  status: "LIVE",
  reviewNote: null,
  takedownReason: null,
  createdAt: "2026-11-02T03:00:00Z",
  activeDiscount: { percent: 18, endsAt: "2026-12-14T14:59:00Z" },
} as unknown as SellerProductListItem;

describe("csvCell", () => {
  it("quotes and escapes text with commas, quotes or line breaks", () => {
    expect(csvCell('a,"b"')).toBe('"a,""b"""');
    expect(csvCell("line\nbreak")).toBe('"line\nbreak"');
  });

  it("prefixes text that a spreadsheet would run as a formula", () => {
    expect(csvCell("=HYPERLINK(1)")).toBe("'=HYPERLINK(1)");
    expect(csvCell("+1")).toBe("'+1");
  });

  it("leaves numbers and plain text alone", () => {
    expect(csvCell(64_400)).toBe("64400");
    expect(csvCell("Tops")).toBe("Tops");
  });
});

describe("toCsv", () => {
  it("writes a header and one row per product with summed stock", () => {
    const [header, row] = toCsv([product]).split("\r\n");
    expect(header).toBe("P-number,Title,Category,Price (KRW),Stock,Status,Discount (%),Registered");
    expect(row).toBe('P-3F2A9C1E,"Linen ""relaxed"" shirt",Tops,64400,5,LIVE,18,2026-11-02');
  });

  it("leaves the discount and date blank when there are none", () => {
    const bare = { ...product, activeDiscount: null, createdAt: "" };
    expect(toCsv([bare]).split("\r\n")[1]).toBe('P-3F2A9C1E,"Linen ""relaxed"" shirt",Tops,64400,5,LIVE,,');
  });
});
