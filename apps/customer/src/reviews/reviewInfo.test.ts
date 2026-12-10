import { describe, expect, it } from "vitest";
import { reviewInfoLines } from "./reviewInfo";

const t = (key: string, vars?: Record<string, string | number>) => `${key}${vars ? JSON.stringify(vars) : ""}`;

describe("reviewInfoLines", () => {
  it("shows the reviewer's usual size next to body info", () => {
    expect(reviewInfoLines({ heightCm: 170, weightKg: 60, usualSize: "M" }, t)).toEqual([
      'reviews.bodyInfo{"height":170,"weight":60}',
      'reviews.usualSize{"size":"M"}',
    ]);
  });

  it("shows only the usual size when the body metrics are absent", () => {
    expect(reviewInfoLines({ heightCm: null, weightKg: null, usualSize: "S" }, t)).toEqual(['reviews.usualSize{"size":"S"}']);
  });

  it("shows nothing when the reviewer gave no body info or size", () => {
    expect(reviewInfoLines({ heightCm: null, weightKg: null, usualSize: null }, t)).toEqual([]);
  });

  it("fills a missing height or weight with a dash", () => {
    expect(reviewInfoLines({ heightCm: 165, weightKg: null, usualSize: null }, t)).toEqual(['reviews.bodyInfo{"height":165,"weight":"-"}']);
  });
});
