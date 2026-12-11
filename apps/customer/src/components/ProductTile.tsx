import { Image } from "expo-image";
import type { ReactNode } from "react";
import { StyleSheet, View } from "react-native";
import {
  Badge,
  cardToDetail,
  color,
  Glass,
  Press,
  Price,
  Txt,
  radius,
  savePct,
  space,
} from "@kovil/ui";
import Animated, { useReducedMotion } from "react-native-reanimated";
import type { ProductSummary } from "../api/types";
import type { FeedSource } from "../home/feedApi";
import { useT } from "../i18n";
import { FxPriceLines } from "../fx/FxPriceLines";
import { tileBadge } from "./tileBadge";

/** Shared-element tag: the card's image and the detail's first image morph into each other (zoom). */
export const productHeroTag = (id: string) => `product-hero-${id}`;

export type TileProduct = ProductSummary & { source?: FeedSource; soldOut?: boolean };

/** Catalog card: image (or flat grey placeholder), saving badge, KRW price. Sold-out greys the photo; trailing is an optional corner control. */
export function ProductTile({
  p,
  width,
  onPress,
  trailing,
}: {
  p: TileProduct;
  width: number;
  onPress: () => void;
  trailing?: ReactNode;
}) {
  const { t } = useT();
  const reduced = useReducedMotion() ?? false;
  const { sharedTransitionStyle } = cardToDetail(reduced);
  const pct = savePct(p);
  const img = p.thumbnailUrl;
  const badge = tileBadge(p.source, pct);
  return (
    <Press onPress={onPress} accessibilityLabel={`${p.title}, ${p.priceKrw}`} style={{ width }}>
      <Glass radius={radius.lg} style={styles.card}>
        <Animated.View
          sharedTransitionTag={productHeroTag(p.id)}
          sharedTransitionStyle={sharedTransitionStyle}
          style={[styles.media, { height: width }]}
        >
          {img ? (
            <Image
              source={img}
              style={[StyleSheet.absoluteFill, p.soldOut && styles.soldOut]}
              contentFit="cover"
              transition={250}
            />
          ) : (
            <View
              style={[
                StyleSheet.absoluteFill,
                p.soldOut && styles.soldOut,
                { backgroundColor: color.surface.calm.bg },
              ]}
            />
          )}
          {p.soldOut ? (
            <View style={styles.soldLabel}>
              <Badge label={t("shop.soldOut")} tone={color.action.text} />
            </View>
          ) : null}
          {trailing ? <View style={styles.trailing}>{trailing}</View> : null}
          {badge === "discover" ? (
            <View style={styles.badge}>
              <Badge label={t("feed.discover")} tone={color.warning.bg} />
            </View>
          ) : badge === "save" ? (
            <View style={styles.badge}>
              <Badge label={t("shop.saveBadge", { pct })} tone={color.savings.bg} />
            </View>
          ) : null}
          {p.isBest ? (
            <View style={styles.bestBadge}>
              <Badge label={t("shop.badgeBest")} tone={color.action.text} />
            </View>
          ) : null}
        </Animated.View>
        <View style={styles.body}>
          <Txt variant="caption" faint numberOfLines={1}>
            {p.brand}
          </Txt>
          <Txt numberOfLines={2} style={{ minHeight: 40 }}>
            {p.title}
          </Txt>
          <Price krw={p.priceKrw} compareAtKrw={p.compareAtKrw} />
          <FxPriceLines krw={p.priceKrw} />
        </View>
      </Glass>
    </Press>
  );
}

/** Sky wash behind images that have not loaded (palette rev.4). */
const PLACEHOLDER = color.surface.calm.bg;

const styles = StyleSheet.create({
  card: { padding: space.sm },
  media: { borderRadius: radius.xs, overflow: "hidden", backgroundColor: PLACEHOLDER },
  badge: { position: "absolute", start: space.sm, top: space.sm },
  bestBadge: { position: "absolute", end: space.sm, top: space.sm },
  soldOut: { opacity: 0.4 },
  soldLabel: { position: "absolute", start: space.sm, bottom: space.sm },
  trailing: { position: "absolute", end: space.sm, bottom: space.sm },
  body: { padding: space.sm, gap: space.xs },
});
