import { getStyleSurvey } from "../api/styleSurvey";

/** Size from the style survey, or null when there is none (guest, survey not done, or lookup failed). */
export async function fetchMySize(token: string | null | undefined): Promise<string | null> {
  if (!token) return null;
  // The size filter is a convenience default, so a failed lookup falls back to no default size.
  const status = await getStyleSurvey(token).catch(() => null);
  return status?.answers?.size ?? null;
}
