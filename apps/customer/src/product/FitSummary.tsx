import { Txt, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { getProductReviewSummary } from "../api/reviews";
import type { ReviewSummary } from "../api/reviewTypes";
import { useT } from "../i18n";
import { fitShares } from "../reviews/fit";

/** Share of reviewers who said the item runs small, true to size, or large. Hidden until there is at least one review. */
export function FitSummary({ productId, locale }: { productId: string; locale: string }) {
  const { t } = useT();
  const [summary, setSummary] = useState<ReviewSummary | undefined>(undefined);

  useEffect(() => {
    let live = true;
    getProductReviewSummary(productId, locale)
      .then((s) => { if (live) setSummary(s); })
      .catch(() => {
        // shortcut: fit summary is supplementary; on failure the block is hidden rather than showing an error.
      });
    return () => { live = false; };
  }, [productId, locale]);

  if (!summary || summary.count === 0) return null;
  const shares = fitShares(summary.fit);
  const rows = [
    { key: "SMALL", label: t("shop.fitSmall"), pct: shares.SMALL },
    { key: "TRUE_TO_SIZE", label: t("shop.fitTrue"), pct: shares.TRUE_TO_SIZE },
    { key: "LARGE", label: t("shop.fitLarge"), pct: shares.LARGE },
  ];
  return (
    <View style={{ gap: space.xs }} accessibilityRole="summary">
      <Txt variant="caption" dim>{t("shop.fitFromReviews", { count: summary.count })}</Txt>
      {rows.map((r) => (
        <View key={r.key} style={{ flexDirection: "row", alignItems: "center", gap: space.sm }}>
          <Txt variant="caption" style={{ width: 96 }}>{r.label}</Txt>
          <View style={{ flex: 1, height: 6, borderRadius: 3, overflow: "hidden", backgroundColor: "rgba(255,255,255,0.12)" }}>
            <View style={{ width: `${r.pct}%`, height: 6, backgroundColor: "rgba(255,255,255,0.7)" }} />
          </View>
          <Txt variant="caption" faint style={{ width: 40, textAlign: "center" }}>{`${r.pct}%`}</Txt>
        </View>
      ))}
    </View>
  );
}
