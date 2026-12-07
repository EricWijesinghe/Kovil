import { useWindowDimensions, View } from "react-native";
import { space } from "@kovil/ui";
import type { ProductSummary } from "../api/types";
import { ProductTile } from "./ProductTile";

/** Two-column grid on phones, more columns on wide web; tile width follows the viewport. */
export function ProductGrid({ items, onOpen }: { items: readonly ProductSummary[]; onOpen: (p: ProductSummary) => void }) {
  const { width } = useWindowDimensions();
  const cols = width >= 900 ? 4 : 2;
  const tile = (Math.min(width, 1100) - space.lg * 2 - space.md * (cols - 1)) / cols;
  return (
    <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.md }}>
      {items.map((p) => (
        <ProductTile key={p.id} p={p} width={tile} onPress={() => onOpen(p)} />
      ))}
    </View>
  );
}
