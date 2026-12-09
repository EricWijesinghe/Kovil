import { describe, expect, it } from "vitest";
import { CONTENT_MAX_WIDTH, FEED_COLUMNS, FEED_GAP, tileWidth } from "./layout";

const SIDE_PADDING = 16;

describe("home feed layout", () => {
  it("uses three columns with a 6 px gap", () => {
    expect(FEED_COLUMNS).toBe(3);
    expect(FEED_GAP).toBe(6);
  });

  it("fits three tiles and two gaps inside the padded phone width", () => {
    const tile = tileWidth(390, SIDE_PADDING);
    expect(tile * FEED_COLUMNS + FEED_GAP * (FEED_COLUMNS - 1)).toBeCloseTo(390 - 2 * SIDE_PADDING, 5);
  });

  it("caps the grid at the content width on wide web", () => {
    expect(tileWidth(1280, SIDE_PADDING)).toBe(tileWidth(CONTENT_MAX_WIDTH, SIDE_PADDING));
  });
});
