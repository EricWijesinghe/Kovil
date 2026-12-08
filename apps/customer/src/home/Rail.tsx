import { Txt, space } from "@kovil/ui";
import { ScrollView, StyleSheet, View } from "react-native";
import type { ProductSummary } from "../api/types";
import { ProductTile } from "../components/ProductTile";

const RAIL_TILE_WIDTH = 160;

/** Horizontal curated row (new arrivals, under-price, trending). Renders nothing when empty. */
export function Rail({ title, items, onOpen, badge }: { title: string; items: readonly ProductSummary[]; onOpen: (p: ProductSummary) => void; badge?: "new" | "best" }) {
  if (items.length === 0) return null;
  return (
    <View style={styles.wrap}>
      <Txt variant="bodyLg" style={styles.title}>{title}</Txt>
      <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.strip}>
        {items.map((p) => <ProductTile key={p.id} p={p} width={RAIL_TILE_WIDTH} onPress={() => onOpen(p)} badge={badge} />)}
      </ScrollView>
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { gap: space.sm },
  title: { fontWeight: "700" },
  strip: { gap: space.md, paddingVertical: space.xs },
});
