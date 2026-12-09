import { Image } from "expo-image";
import { StyleSheet, Text, View } from "react-native";
import { color, cardToDetail, formatKrw, Press, savePct, space, Txt } from "@kovil/ui";
import Animated, { useReducedMotion } from "react-native-reanimated";
import type { ProductSummary } from "../api/types";
import type { FeedSource } from "../home/feedApi";
import { useT } from "../i18n";
import { tileBadges, type TileBadgeKind } from "./productTileModel";

/** Shared-element tag: the card's image and the detail's first image morph into each other (zoom). */
export const productHeroTag = (id: string) => `product-hero-${id}`;

const PHOTO_RATIO = 4 / 3;
const NAME_TWO_LINES = 36;
const BADGE_RADIUS = 4;
const BADGE_FONT = 11;

/** Feed card (design v1.3): seller, two-line name, pink discount % and black price. Missing photos hide their slot. */
export function ProductTile({
  p,
  width,
  onPress,
}: {
  p: ProductSummary & { source?: FeedSource };
  width: number;
  onPress: () => void;
}) {
  const { t } = useT();
  const reduced = useReducedMotion() ?? false;
  const { sharedTransitionStyle } = cardToDetail(reduced);
  const pct = savePct(p);
  const badges = tileBadges(p);
  const labels: Record<TileBadgeKind, string> = {
    discover: t("shop.discover"),
    best: t("shop.badgeBest"),
    new: t("shop.badgeNew"),
  };
  return (
    <Press onPress={onPress} accessibilityLabel={`${p.title}, ${formatKrw(p.priceKrw)}`} style={{ width }}>
      {p.thumbnailUrl ? (
        <Animated.View
          sharedTransitionTag={productHeroTag(p.id)}
          sharedTransitionStyle={sharedTransitionStyle}
          style={[styles.media, { height: width * PHOTO_RATIO }]}
        >
          <Image
            source={p.thumbnailUrl}
            style={StyleSheet.absoluteFill}
            contentFit="cover"
            transition={250}
          />
        </Animated.View>
      ) : null}
      <View style={styles.body}>
        {badges.length > 0 ? (
          <View style={styles.badges}>
            {badges.map((kind) => (
              <View key={kind} style={[styles.badge, { backgroundColor: BADGE_BG[kind] }]}>
                <Text
                  style={[styles.badgeText, { color: kind === "discover" ? color.text : color.action.onBg }]}
                >
                  {labels[kind]}
                </Text>
              </View>
            ))}
          </View>
        ) : null}
        <Txt variant="caption" faint numberOfLines={1}>
          {p.brand}
        </Txt>
        <Txt numberOfLines={2} style={styles.name}>
          {p.title}
        </Txt>
        <View style={styles.priceRow}>
          {pct > 0 ? <Txt variant="caption" style={styles.discount}>{`${pct}%`}</Txt> : null}
          <Txt variant="caption" tone={color.text} style={styles.price}>
            {formatKrw(p.priceKrw)}
          </Txt>
        </View>
      </View>
    </Press>
  );
}

const BADGE_BG: Record<TileBadgeKind, string> = {
  discover: color.warning.bg,
  best: color.action.bg,
  new: color.brand.bg,
};

const styles = StyleSheet.create({
  media: { overflow: "hidden", backgroundColor: color.surface.calm.bg },
  body: { paddingTop: space.sm, gap: space.xs },
  badges: { flexDirection: "row", flexWrap: "wrap", gap: space.xs },
  badge: { borderRadius: BADGE_RADIUS, paddingHorizontal: space.xs, paddingVertical: 2 },
  badgeText: { fontSize: BADGE_FONT, fontWeight: "700", color: color.action.onBg },
  name: { minHeight: NAME_TWO_LINES },
  priceRow: { flexDirection: "row", alignItems: "baseline", gap: space.xs },
  discount: { color: color.brand.text, fontWeight: "700" },
  price: { fontWeight: "700" },
});
