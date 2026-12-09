import { Txt } from "@kovil/ui";
import { useProductReviews } from "../reviews/useProductReviews";
import { useT } from "../i18n";

/** "★ 4.8 · 4,888 reviews" line for the product info row. Renders nothing until a rating exists. */
export function ProductRating({ productId, locale }: { productId: string; locale: string }) {
  const { t } = useT();
  const { summary } = useProductReviews(productId, locale);
  if (!summary || summary.averageRating === null) return null;
  return <Txt variant="caption" dim>{t("shop.ratingLine", { rating: summary.averageRating.toFixed(1), count: summary.count })}</Txt>;
}
