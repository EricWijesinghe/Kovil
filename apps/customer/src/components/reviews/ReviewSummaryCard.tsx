import { GlassCard, Txt, space } from "@kovil/ui";
import { View } from "react-native";
import type { ReviewSummary } from "../../api/reviewTypes";
import { useT } from "../../i18n";
import { FitBar } from "./FitBar";
import { RatingStars } from "./RatingStars";

/** Average rating, review count and fit distribution for a product. */
export function ReviewSummaryCard({ summary }: { summary: ReviewSummary }) {
  const { t } = useT();
  if (summary.count === 0 || summary.averageRating === null) return <Txt variant="caption" dim>{t("reviews.none")}</Txt>;
  return (
    <GlassCard>
      <View style={{ flexDirection: "row", alignItems: "center", gap: space.lg }}>
        <Txt variant="display">{summary.averageRating.toFixed(1)}</Txt>
        <View style={{ gap: space.xs }}>
          <RatingStars rating={summary.averageRating} />
          <Txt variant="caption" dim>{t("reviews.count", { count: summary.count })}</Txt>
        </View>
      </View>
      <FitBar fit={summary.fit} />
    </GlassCard>
  );
}
