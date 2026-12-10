import type { ReviewView } from "../api/reviewTypes";

type Translate = (key: string, vars?: Record<string, string | number>) => string;

/** Body info and usual size lines for a review card. The server keeps both only with the body opt-in. */
export function reviewInfoLines(review: Pick<ReviewView, "heightCm" | "weightKg" | "usualSize">, t: Translate): string[] {
  const lines: string[] = [];
  if (review.heightCm !== null || review.weightKg !== null) {
    lines.push(t("reviews.bodyInfo", { height: review.heightCm ?? "-", weight: review.weightKg ?? "-" }));
  }
  if (review.usualSize) lines.push(t("reviews.usualSize", { size: review.usualSize }));
  return lines;
}
