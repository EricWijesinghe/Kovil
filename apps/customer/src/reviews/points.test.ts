import { describe, expect, it } from "vitest";
import { OOTD_POINTS, REVIEW_MIN_CHARS, REVIEW_PHOTO_POINTS, REVIEW_TEXT_POINTS, reviewPointsFor } from "./points";

describe("reviewPointsFor", () => {
  it("awards the photo rate whenever a photo is attached", () => {
    expect(reviewPointsFor("short", true)).toBe(REVIEW_PHOTO_POINTS);
  });

  it("awards the text rate at exactly the minimum length, ignoring surrounding spaces", () => {
    const body = `  ${"a".repeat(REVIEW_MIN_CHARS)}  `;
    expect(reviewPointsFor(body, false)).toBe(REVIEW_TEXT_POINTS);
  });

  it("awards nothing for a body one character under the minimum", () => {
    expect(reviewPointsFor("a".repeat(REVIEW_MIN_CHARS - 1), false)).toBe(0);
  });

  it("keeps the OOTD prompt amount at 1,000P", () => {
    expect(OOTD_POINTS).toBe(1000);
  });
});
