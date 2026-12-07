import { ApiError } from "../api/client";

/** Maps a review API failure to a localized message key; raw problem text never reaches the UI. */
export function reviewErrorKey(e: unknown): string {
  if (!(e instanceof ApiError)) return "reviews.err.generic";
  if (e.status === 403) return "reviews.err.notEligible";
  if (e.status === 409) return "reviews.err.alreadyReviewed";
  if (e.status === 429) return "reviews.err.rateLimited";
  return "reviews.err.generic";
}
