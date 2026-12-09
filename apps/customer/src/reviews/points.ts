// Mirrors LoyaltyPointsProperties defaults (backend loyalty module). The server grants the points; this only tells the buyer what to expect.
export const REVIEW_TEXT_POINTS = 100;
export const REVIEW_PHOTO_POINTS = 500;
export const REVIEW_MIN_CHARS = 20;
export const OOTD_POINTS = 1000;

/** Points a new review is expected to earn: photo rate, else text rate when the trimmed body is long enough. */
export function reviewPointsFor(body: string, withPhoto: boolean): number {
  if (withPhoto) return REVIEW_PHOTO_POINTS;
  return body.trim().length >= REVIEW_MIN_CHARS ? REVIEW_TEXT_POINTS : 0;
}
