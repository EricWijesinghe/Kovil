import { Ionicons } from "@expo/vector-icons";
import { Button, Glass, GlassCard, Loading, Failed, Press, Price, Screen, Txt, color, radius, space, tap } from "@kovil/ui";
import { Image } from "expo-image";
import { router, useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { StyleSheet, View, useWindowDimensions } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import type { Product } from "../../../src/api/types";
import { useCart } from "../../../src/cart/CartProvider";
import { findVariant, firstInStock, sizesOf } from "../../../src/catalog/variants";
import { SizeChart } from "../../../src/components/SizeChart";
import { VariantPicker } from "../../../src/components/VariantPicker";
import { ReviewsSection } from "../../../src/components/reviews/ReviewsSection";
import { useT } from "../../../src/i18n";
import { useLoadedProduct } from "../../../src/catalog/useLoadedProduct";

const MAX_IMG = 640;
const ADDED_MS = 1600;

/** Product detail: images, KRW price, seller identity above the fold (FR-CUS-008), variant and size picker. */
export default function ProductScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const { t, locale } = useT();
  const { width } = useWindowDimensions();
  const insets = useSafeAreaInsets();
  const cart = useCart();
  const q = useLoadedProduct(id ?? "", locale);
  const [size, setSize] = useState("");
  const [colorName, setColorName] = useState("");
  const [added, setAdded] = useState(false);
  const p = q.product;

  useEffect(() => {
    if (!p) return;
    const first = sizesOf(p).find((s) => firstInStock(p, s)) ?? sizesOf(p)[0] ?? "";
    setSize(first);
    setColorName(firstInStock(p, first)?.color ?? "");
  }, [p]);

  if (q.loading) return <Screen><Loading /></Screen>;
  if (q.error || !p) return <Screen><Failed text={t("shop.loadError")} retryLabel={t("shop.retry")} onRetry={q.reload} /></Screen>;

  const variant = findVariant(p, size, colorName);
  const canBuy = !!variant && variant.stock > 0;
  const imgW = Math.min(width - space.lg * 2, MAX_IMG);

  const add = () => {
    if (!variant) return;
    cart.add({ productId: p.id, variantId: variant.id, title: p.title, variantLabel: `${size} / ${colorName}`, unitKrw: p.priceKrw, stock: variant.stock });
    tap("success");
    setAdded(true);
    setTimeout(() => setAdded(false), ADDED_MS);
  };

  return (
    <View style={{ flex: 1 }}>
      <Screen maxWidth={720} style={{ paddingBottom: 140 }}>
        <Press onPress={() => router.back()} accessibilityLabel={t("shop.back")} style={{ alignSelf: "flex-start" }}>
          <Glass radius={radius.pill} strong style={styles.round}><Ionicons name="chevron-back" size={22} color={color.text} /></Glass>
        </Press>
        <ProductMedia uri={p.images[0]} width={imgW} />
        <GlassCard strong style={{ padding: space.xl }}>
          <Txt variant="caption" faint>{p.brand}</Txt>
          <Txt variant="title">{p.title}</Txt>
          <Price krw={p.priceKrw} compareAtKrw={p.compareAtKrw} size="display" />
          <SellerBlock product={p} />
        </GlassCard>
        <GlassCard>
          <VariantPicker product={p} size={size} color={colorName} onSize={(s) => { setSize(s); setColorName(firstInStock(p, s)?.color ?? colorName); }} onColor={setColorName} />
          <Txt variant="caption" tone={canBuy ? color.success : color.danger}>
            {canBuy ? t("shop.inStock", { count: variant?.stock ?? 0 }) : t("shop.soldOut")}
          </Txt>
        </GlassCard>
        <SizeChart rows={p.sizeChart} />
        <ReviewsSection productId={p.id} />
        <Txt variant="caption" dim>{t("shop.fitLabel")}: {t(`shop.fit.${p.fit}`)}</Txt>
      </Screen>
      <View style={[styles.dock, { paddingBottom: Math.max(insets.bottom, space.md) }]} pointerEvents="box-none">
        <Glass radius={radius.pill} strong style={styles.dockBar}>
          <Price krw={p.priceKrw} />
          <Button label={added ? t("shop.added") : t("shop.addToCart")} icon={added ? "checkmark-circle" : "bag-add"} onPress={add} disabled={!canBuy} />
        </Glass>
      </View>
    </View>
  );
}

function ProductMedia({ uri, width }: { uri: string | undefined; width: number }) {
  return (
    <View style={[styles.media, { width, height: width }]}>
      {uri ? <Image source={uri} style={{ width, height: width }} contentFit="cover" transition={300} /> : null}
    </View>
  );
}

/** Seller identity block required above the fold (E-Commerce Act art. 20, ADR-033). */
function SellerBlock({ product }: { product: Product }) {
  const { t } = useT();
  const s = product.seller;
  return (
    <View style={{ gap: space.xs }} accessibilityLabel={t("shop.sellerIdentity")}>
      <Txt variant="caption" dim>{t("shop.soldBy", { name: s.name })}</Txt>
      <Txt variant="caption" faint>{t("shop.representative")}: {s.representative} · {t("shop.businessNo")}: {s.businessNo}</Txt>
      <Txt variant="caption" faint>{t("shop.mailOrderNo")}: {s.mailOrderNo} · {s.contact}</Txt>
    </View>
  );
}

const styles = StyleSheet.create({
  round: { width: 44, height: 44, alignItems: "center", justifyContent: "center" },
  media: { alignSelf: "center", borderRadius: radius.xl, overflow: "hidden" },
  dock: { position: "absolute", left: space.lg, right: space.lg, bottom: 0, alignItems: "center" },
  dockBar: { flexDirection: "row", alignItems: "center", gap: space.md, paddingLeft: space.xl, padding: space.sm, width: "100%", maxWidth: 560 },
});
