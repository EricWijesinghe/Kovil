import { describe, expect, it, vi } from "vitest";

vi.mock("@kovil/ui", () => ({ space: { lg: 16, md: 12 } }));

import { PHONE_COLUMNS, WIDE_BREAKPOINT, WIDE_COLUMNS, gridColumns, tileWidth } from "./layout";

describe("home feed grid", () => {
  it("uses the 3-column prototype grid on phones", () => {
    expect(gridColumns(390)).toBe(PHONE_COLUMNS);
    expect(gridColumns(390)).toBe(3);
  });

  it("uses 4 columns from the wide breakpoint up", () => {
    expect(gridColumns(WIDE_BREAKPOINT - 1)).toBe(3);
    expect(gridColumns(WIDE_BREAKPOINT)).toBe(WIDE_COLUMNS);
  });

  it("sizes tiles to fit the columns inside the gutters", () => {
    const width = tileWidth(390, 3);
    expect(width * 3 + 12 * 2).toBeCloseTo(390 - 16 * 2);
  });
});
