import { useEffect, useState } from "react";
import { ScrollView, View } from "react-native";
import { Txt, space } from "@kovil/ui";
import { getRelatedProducts, toTileProduct, type RelatedItem } from "../api/recs";
import { useT } from "../i18n";
import { ProductTile } from "./ProductTile";

const TILE_WIDTH = 140;

/** PDP rail "You may also like". Renders nothing when the server returns no items or the call fails. */
export function YouMayAlsoLike({ productId, locale, onOpen }: { productId: string; locale: string; onOpen: (id: string) => void }) {
  const { t } = useT();
  const [items, setItems] = useState<RelatedItem[]>([]);

  useEffect(() => {
    let live = true;
    getRelatedProducts(productId, locale)
      .then((r) => { if (live) setItems(r.items); })
      .catch(() => { if (live) setItems([]); });
    return () => { live = false; };
  }, [productId, locale]);

  if (items.length === 0) return null;
  return (
    <View style={{ gap: space.sm }}>
      <Txt variant="title">{t("recs.youMayAlsoLike")}</Txt>
      <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: space.md }}>
        {items.map((r) => (
          <ProductTile key={r.id} p={toTileProduct(r)} width={TILE_WIDTH} onPress={() => onOpen(r.id)} />
        ))}
      </ScrollView>
    </View>
  );
}
