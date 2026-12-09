import { Txt } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { getRelatedProducts, toTileProduct } from "../api/recs";
import type { ProductSummary } from "../api/types";
import { ProductGrid } from "../components/ProductGrid";
import { useT } from "../i18n";

/** Similar in-stock items after a sold-out cancel (c-order-soldout). Hidden when none load. */
export function SoldOutSimilar({ productId }: { productId: string }) {
  const { t, locale } = useT();
  const [items, setItems] = useState<ProductSummary[]>([]);
  useEffect(() => {
    let cancelled = false;
    getRelatedProducts(productId, locale)
      .then((r) => !cancelled && setItems(r.items.slice(0, 4).map(toTileProduct)))
      .catch(() => !cancelled && setItems([]));
    return () => {
      cancelled = true;
    };
  }, [productId, locale]);
  if (items.length === 0) return null;
  return (
    <>
      <Txt variant="bodyLg">{t("order.soldOut.similar")}</Txt>
      <ProductGrid items={items} onOpen={(p) => router.push({ pathname: "/(shop)/product/[id]", params: { id: p.id } })} />
    </>
  );
}
