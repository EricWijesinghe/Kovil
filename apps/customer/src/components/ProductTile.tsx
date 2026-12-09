import { Image } from "expo-image";
import { StyleSheet, View } from "react-native";
import { Badge, cardToDetail, color, Glass, Press, Price, Txt, gradient, radius, savePct, space } from "@kovil/ui";
import Animated, { useReducedMotion } from "react-native-reanimated";
import type { ProductSummary } from "../api/types";
import type { FeedSource } from "../home/feedApi";
import { useT } from "../i18n";
import { tileBadge } from "./tileBadge";

/** Shared-element tag: the card's image and the detail's first image morph into each other (zoom). */
export const productHeroTag = (id: string) => `product-hero-${id}`;

/** Catalog card: image (or gradient placeholder), saving badge, KRW price. Exploration cards get a Discover label above. */
export function ProductTile({ p, width, onPress }: { p: ProductSummary & { source?: FeedSource }; width: number; onPress: () => void }) {
  const { t } = useT();
  const reduced = useReducedMotion() ?? false;
  const { sharedTransitionStyle } = cardToDetail(reduced);
  const pct = savePct(p);
  const img = p.thumbnailUrl;
  const badge = tileBadge(p.source, pct);
  return (
    <View style={{ width, gap: space.xs }}>
      {badge === "discover" ? <Badge label={t("feed.discover")} tone={color.solidGlass} /> : null}
      <Press onPress={onPress} accessibilityLabel={`${p.title}, ${p.priceKrw}`} style={{ width }}>
        <Glass radius={radius.lg} style={styles.card}>
          <Animated.View sharedTransitionTag={productHeroTag(p.id)} sharedTransitionStyle={sharedTransitionStyle} style={[styles.media, { height: width }]}>
            {img ? (
              <Image source={img} style={StyleSheet.absoluteFill} contentFit="cover" transition={250} />
            ) : (
              <View style={[StyleSheet.absoluteFill, { backgroundColor: gradient.tiles[p.id.length % gradient.tiles.length]?.[0] ?? PLACEHOLDER }]} />
            )}
            {badge === "save" ? <View style={styles.badge}><Badge label={t("shop.saveBadge", { pct })} tone={color.savings.bg} /></View> : null}
            {p.isBest ? <View style={styles.bestBadge}><Badge label={t("shop.badgeBest")} tone={color.action.text} /></View> : null}
          </Animated.View>
          <View style={styles.body}>
            <Txt variant="caption" faint numberOfLines={1}>{p.brand}</Txt>
            <Txt numberOfLines={2} style={{ minHeight: 40 }}>{p.title}</Txt>
            <Price krw={p.priceKrw} compareAtKrw={p.compareAtKrw} />
          </View>
        </Glass>
      </Press>
    </View>
  );
}

/** Sky wash behind images that have not loaded (palette rev.4). */
const PLACEHOLDER = color.sky.wash2;

const styles = StyleSheet.create({
  card: { padding: space.sm },
  media: { borderRadius: radius.md, overflow: "hidden", backgroundColor: PLACEHOLDER },
  badge: { position: "absolute", start: space.sm, top: space.sm },
  bestBadge: { position: "absolute", end: space.sm, top: space.sm },
  body: { padding: space.sm, gap: space.xs },
});
