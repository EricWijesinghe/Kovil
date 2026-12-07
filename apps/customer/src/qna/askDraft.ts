/** Mirrors the server bounds (1..1000 characters after trimming). Returns an i18n key, or null when valid. */
export const QUESTION_MAX = 1000;

export function questionErrorKey(body: string): string | null {
  const trimmed = body.trim();
  if (trimmed.length === 0) return "qna.err.empty";
  if (trimmed.length > QUESTION_MAX) return "qna.err.tooLong";
  return null;
}
