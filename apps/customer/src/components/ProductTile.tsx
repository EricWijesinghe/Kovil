import { Image } from "expo-image";
import { StyleSheet, View } from "react-native";
import { Badge, Glass, Press, Price, Txt, color, gradient, radius, savePct, space } from "@kovil/ui";
import type { Product } from "../api/types";
import { useT } from "../i18n";

/** Catalog card: image (or gradient placeholder), saving badge, KRW price. */
export function ProductTile({ p, width, onPress }: { p: Product; width: number; onPress: () => void }) {
  const { t } = useT();
  const pct = savePct(p);
  const img = p.images[0];
  const soldOut = p.variants.every((v) => v.stock <= 0);
  return (
    <Press onPress={onPress} accessibilityLabel={`${p.title}, ${p.priceKrw}`} style={{ width }}>
      <Glass radius={radius.lg} style={styles.card}>
        <View style={[styles.media, { height: width }]}>
          {img ? (
            <Image source={img} style={StyleSheet.absoluteFill} contentFit="cover" transition={250} />
          ) : (
            <View style={[StyleSheet.absoluteFill, { backgroundColor: gradient.tiles[p.id.length % gradient.tiles.length]?.[0] ?? color.night }]} />
          )}
          {pct > 0 ? <View style={styles.badge}><Badge label={t("shop.saveBadge", { pct })} /></View> : null}
        </View>
        <View style={styles.body}>
          <Txt variant="caption" faint numberOfLines={1}>{p.brand}</Txt>
          <Txt numberOfLines={2} style={{ minHeight: 40 }}>{p.title}</Txt>
          <Price krw={p.priceKrw} compareAtKrw={p.compareAtKrw} />
          {soldOut ? <Txt variant="caption" tone={color.danger}>{t("shop.soldOut")}</Txt> : null}
        </View>
      </Glass>
    </Press>
  );
}

const styles = StyleSheet.create({
  card: { padding: space.sm },
  media: { borderRadius: radius.md, overflow: "hidden", backgroundColor: "rgba(255,255,255,0.06)" },
  badge: { position: "absolute", left: space.sm, top: space.sm },
  body: { padding: space.sm, gap: space.xs },
});
