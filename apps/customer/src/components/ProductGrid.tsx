import type { ReactNode } from "react";
import { useWindowDimensions, View } from "react-native";
import { listEntering, space } from "@kovil/ui";
import Animated, { useReducedMotion } from "react-native-reanimated";
import type { ProductSummary } from "../api/types";
import { ProductTile, type TileProduct } from "./ProductTile";

/**
 * Grid of catalog tiles: two columns on phones by default (three for the wishlist), more on wide web.
 * Tile width follows the viewport. Tiles rise in staggered.
 */
export function ProductGrid({
  items,
  onOpen,
  phoneColumns = 2,
  renderTrailing,
}: {
  items: readonly TileProduct[];
  onOpen: (p: ProductSummary) => void;
  phoneColumns?: number;
  renderTrailing?: (p: TileProduct) => ReactNode;
}) {
  const { width } = useWindowDimensions();
  const reduced = useReducedMotion() ?? false;
  const cols = width >= 900 ? 4 : phoneColumns;
  const tile = (Math.min(width, 1100) - space.lg * 2 - space.md * (cols - 1)) / cols;
  return (
    <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.md }}>
      {items.map((p, i) => (
        <Animated.View key={p.id} entering={listEntering(i, reduced)}>
          <ProductTile p={p} width={tile} onPress={() => onOpen(p)} trailing={renderTrailing?.(p)} />
        </Animated.View>
      ))}
    </View>
  );
}
