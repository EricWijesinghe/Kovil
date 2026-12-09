import type { StyleSurveyStatus } from "../api/styleSurvey";

/** The Home and My survey card stays until the survey is completed, whether or not it was skipped. */
export function surveyCardVisible(status: StyleSurveyStatus | null): boolean {
  return status !== null && !status.completed;
}

/** Copy changes after a skip so the card reads as a resume, not a first ask. */
export function surveyCardTitleKey(status: StyleSurveyStatus): string {
  return status.skipped ? "survey.card.resumeTitle" : "survey.card.title";
}
