import { describe, expect, it } from "vitest";
import type { StyleSurveyStatus } from "../api/styleSurvey";
import { surveyCardTitleKey, surveyCardVisible } from "./surveyCardRules";

const status = (over: Partial<StyleSurveyStatus> = {}): StyleSurveyStatus => ({
  completed: false,
  answers: null,
  skipped: false,
  ...over,
});

describe("survey card visibility", () => {
  it("hides while the status is still loading", () => {
    expect(surveyCardVisible(null)).toBe(false);
  });

  it("shows for a member who has not completed the survey", () => {
    expect(surveyCardVisible(status())).toBe(true);
  });

  it("keeps showing after a skip until the survey is completed", () => {
    expect(surveyCardVisible(status({ skipped: true }))).toBe(true);
  });

  it("hides once the survey is completed, even if it was skipped first", () => {
    expect(surveyCardVisible(status({ completed: true, skipped: true }))).toBe(false);
  });

  it("uses the resume copy only after a skip", () => {
    expect(surveyCardTitleKey(status())).toBe("survey.card.title");
    expect(surveyCardTitleKey(status({ skipped: true }))).toBe("survey.card.resumeTitle");
  });
});
