import { describe, expect, it, beforeEach } from "vitest";
import {
  canContinueFromStyles,
  getStyleQuizDraft,
  resetStyleQuizDraft,
  toSurveyAnswers,
  updateStyleQuizDraft,
} from "./styleQuizDraft";

describe("style quiz draft", () => {
  beforeEach(() => resetStyleQuizDraft());

  it("needs two style picks before continuing", () => {
    updateStyleQuizDraft({ styles: ["minimal"] });
    expect(canContinueFromStyles(getStyleQuizDraft())).toBe(false);
    updateStyleQuizDraft({ styles: ["minimal", "lovely"] });
    expect(canContinueFromStyles(getStyleQuizDraft())).toBe(true);
  });

  it("maps skipped steps to null and budget to min/max", () => {
    updateStyleQuizDraft({ styles: ["street", "casual"] });
    expect(toSurveyAnswers(getStyleQuizDraft())).toEqual({
      styles: ["street", "casual"],
      categories: [],
      sizeSystem: null,
      size: null,
      waist: null,
      heightCm: null,
      budgetMinKrw: null,
      budgetMaxKrw: null,
    });

    updateStyleQuizDraft({ budget: { minKrw: 30000, maxKrw: 60000 } });
    expect(toSurveyAnswers(getStyleQuizDraft()).budgetMaxKrw).toBe(60000);
  });

  it("reset clears every answer", () => {
    updateStyleQuizDraft({ styles: ["office", "vintage"], sizeSystem: "EU", size: "M" });
    resetStyleQuizDraft();
    expect(getStyleQuizDraft().styles).toEqual([]);
    expect(getStyleQuizDraft().sizeSystem).toBeNull();
  });
});
