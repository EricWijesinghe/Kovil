import type { QuestionTopic, ReportReason } from "./communityApi";

/** Topic chips on a question, in display order. Codes must match the server's TOPICS set. */
export const QUESTION_TOPICS: readonly QuestionTopic[] = ["SIZE", "STYLING", "SKIN_TYPE", "OTHER"];

/** Report reasons, in display order. Codes must match the server's REPORT_REASONS set. */
export const REPORT_REASONS: readonly ReportReason[] = ["SPAM", "ABUSE", "NUDITY", "FAKE", "STOLEN_PHOTO"];

/** Language name in its own language (e.g. "Español"); the bare code when Intl cannot name it. */
export function languageName(code: string): string {
  try {
    return new Intl.DisplayNames([code], { type: "language" }).of(code) ?? code;
  } catch {
    return code;
  }
}
