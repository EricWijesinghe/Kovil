import { Ionicons } from "@expo/vector-icons";
import { Press, Price, Txt, color, space } from "@kovil/ui";
import type { ReactNode } from "react";
import { StyleSheet, View } from "react-native";
import { TranslationChip } from "../../components/TranslationChip";
import { useT } from "../../i18n";

export interface PdpStats { rating: number | null; reviewCount: number; ootdCount: number; ootdMore: boolean }

/**
 * Summary block in prototype order (DF P1-4): seller › and translation chip, title, ★ rating · reviews · OOTD,
 * price with the Coupon button. `fx` is the three-currency slot (src/fx, 고-16) under the KRW price.
 */
export function PdpSummary({ sellerName, title, showOriginal, onToggleOriginal, canToggle, stats, priceKrw, compareAtKrw, fx, onSeller, onReviews, onOotd, onCoupon }: {
  sellerName: string; title: string; showOriginal: boolean; onToggleOriginal: () => void; canToggle: boolean;
  stats: PdpStats | null; priceKrw: number; compareAtKrw?: number | undefined; fx?: ReactNode;
  onSeller: (() => void) | null; onReviews: () => void; onOotd: () => void; onCoupon: () => void;
}) {
  const { t } = useT();
  return (
    <View style={styles.wrap}>
      <View style={styles.sellerRow}>
        <Press onPress={onSeller ?? undefined} disabled={!onSeller} accessibilityRole={onSeller ? "link" : "text"}>
          <Txt variant="body" style={styles.seller}>{t("pdpx.seller", { name: sellerName })}</Txt>
        </Press>
        {canToggle ? <TranslationChip showOriginal={showOriginal} onToggle={onToggleOriginal} /> : null}
      </View>
      <Txt variant="title" accessibilityRole="header">{title}</Txt>
      {stats && stats.reviewCount > 0 ? (
        <View style={styles.statRow}>
          <Ionicons name="star" size={14} color={color.text} />
          <Txt variant="body" style={styles.bold}>{stats.rating?.toFixed(1) ?? "–"}</Txt>
          <Press onPress={onReviews} accessibilityRole="link">
            <Txt variant="body" dim style={styles.link}>{t("pdpx.reviewCount", { count: stats.reviewCount.toLocaleString("en-US") })}</Txt>
          </Press>
          {stats.ootdCount > 0 ? (
            <>
              <Txt variant="body" dim>·</Txt>
              <Press onPress={onOotd} accessibilityRole="link">
                <Txt variant="body" dim style={styles.link}>{t("pdpx.ootdCount", { count: `${stats.ootdCount}${stats.ootdMore ? "+" : ""}` })}</Txt>
              </Press>
            </>
          ) : null}
        </View>
      ) : null}
      <View style={styles.priceRow}>
        <View style={styles.priceText}>
          <Price krw={priceKrw} compareAtKrw={compareAtKrw} size="display" />
          {fx ?? <Txt variant="caption" dim>{t("payment.notice.productKrw")}</Txt>}
        </View>
        <Press onPress={onCoupon} accessibilityRole="button" accessibilityLabel={t("coupon.product.button")} style={styles.coupon}>
          <Ionicons name="download-outline" size={14} color={color.text} />
          <Txt variant="caption" tone={color.text}>{t("coupon.product.button")}</Txt>
        </Press>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { paddingHorizontal: space.lg, paddingVertical: space.md, gap: space.sm },
  sellerRow: { flexDirection: "row", alignItems: "center", justifyContent: "space-between", gap: space.sm },
  seller: { fontWeight: "700" },
  statRow: { flexDirection: "row", alignItems: "center", gap: space.xs, flexWrap: "wrap" },
  bold: { fontWeight: "700" },
  link: { textDecorationLine: "underline" },
  priceRow: { flexDirection: "row", alignItems: "center", justifyContent: "space-between", gap: space.md },
  priceText: { flex: 1, gap: space.xs },
  coupon: { flexDirection: "row", alignItems: "center", gap: space.xs, minHeight: 36, paddingHorizontal: space.md, borderRadius: 99, borderWidth: 1, borderColor: color.text },
});
