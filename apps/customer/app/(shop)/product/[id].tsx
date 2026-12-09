import { Ionicons } from "@expo/vector-icons";
import { Failed, Loading, Press, Screen, Txt, color, formatKrw, savePct, space, tap } from "@kovil/ui";
import { ProductCouponSheet } from "../../../src/coupons/ProductCouponSheet";
import { router, useLocalSearchParams } from "expo-router";
import { useCallback, useEffect, useState } from "react";
import { StyleSheet, View, useWindowDimensions } from "react-native";
import { getMyReferral } from "../../../src/api/referral";
import { Toast } from "../../../src/components/Toast";
import { useCart } from "../../../src/cart/CartProvider";
import { findVariant, firstInStock, sizesOf } from "../../../src/catalog/variants";
import { ReviewsSection } from "../../../src/components/reviews/ReviewsSection";
import { QnaSection } from "../../../src/qna/QnaSection";
import { YouMayAlsoLike } from "../../../src/components/YouMayAlsoLike";
import { useT } from "../../../src/i18n";
import { recordView } from "../../../src/recent/recentSync";
import { useSession } from "../../../src/session/SessionProvider";
import { useLoadedProduct } from "../../../src/catalog/useLoadedProduct";
import { FitSummary } from "../../../src/product/FitSummary";
import { SizeRecommendationBadge } from "../../../src/fit/SizeRecommendationBadge";
import { ProductGallery } from "../../../src/product/ProductGallery";
import { SellerBlock } from "../../../src/product/SellerBlock";
import { StickyBuyBar } from "../../../src/product/StickyBuyBar";
import { BuySheet } from "../../../src/product/BuySheet";
import { ProductBadges } from "../../../src/product/ProductBadges";
import { ProductDetails, TranslationChip } from "../../../src/product/ProductDetails";
import { ProductRating } from "../../../src/product/ProductRating";
import { ShareSheet } from "../../../src/share/ShareSheet";
import { WEB_ORIGIN, buildShareUrl } from "../../../src/share/shareUrl";
import { stockState } from "../../../src/product/stock";

const MAX_WIDTH = 720;

/** Product detail (P1-1..P1-5): white header with back/share/cart, full-width 3:4 photos, info in the agreed order, bottom bar. */
export default function ProductScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const { t, locale } = useT();
  const { width } = useWindowDimensions();
  const cart = useCart();
  const q = useLoadedProduct(id ?? "", locale);
  const [size, setSize] = useState("");
  const [colorName, setColorName] = useState("");
  const [sheetOpen, setSheetOpen] = useState(false);
  const [sellerOpen, setSellerOpen] = useState(false);
  const [shareOpen, setShareOpen] = useState(false);
  const [toast, setToast] = useState<{ message: string; cart: boolean } | null>(null);
  const hideToast = useCallback(() => setToast(null), []);
  const [referralCode, setReferralCode] = useState<string | undefined>();
  const p = q.product;
  const { token } = useSession();
  const [couponsOpen, setCouponsOpen] = useState(false);
  const [showOriginal, setShowOriginal] = useState(false); // Translated view by default; the chip flips it
  // shortcut: ProductDetail has no sellerId in the schema yet (p2-growth-1 adds it); Follow stays hidden until then.
  const storeId = (p as (typeof p & { sellerId?: string }) | undefined)?.sellerId;

  useEffect(() => {
    if (!p) return;
    const first = sizesOf(p).find((s) => firstInStock(p, s)) ?? sizesOf(p)[0] ?? "";
    setSize(first);
    setColorName(firstInStock(p, first)?.color ?? "");
  }, [p]);

  const pid = p?.id;
  useEffect(() => {
    if (pid) void recordView(pid, token).catch(() => undefined); // best-effort history write
  }, [pid, token]);

  if (q.loading) return <Screen><Loading /></Screen>;
  if (q.error || !p) return <Screen><Failed text={t("shop.loadError")} retryLabel={t("shop.retry")} onRetry={q.reload} /></Screen>;

  const variant = findVariant(p, size, colorName);
  const canBuy = !!variant && variant.stock > 0;
  const allSoldOut = p.variants.every((v) => v.stock <= 0);
  const stock = variant?.stock ?? 0;
  const low = canBuy && stockState(stock) === "low";
  const frameW = Math.min(width, MAX_WIDTH);
  const pct = savePct(p);
  const onSale = pct > 0;
  const lineItem = variant
    ? { productId: p.id, variantId: variant.id, title: p.title, variantLabel: `${size} / ${colorName}`, unitKrw: p.priceKrw, stock: variant.stock }
    : null;

  const addToCart = async () => {
    if (!lineItem) return;
    await cart.add(lineItem);
    tap("success");
    setSheetOpen(false);
    setToast({ message: t("shop.addedToCart"), cart: true });
  };

  const buyNow = async () => {
    if (!lineItem) return;
    await cart.add(lineItem);
    tap("success");
    setSheetOpen(false);
    router.push("/(shop)/checkout");
  };

  // The referral code is optional: a failed lookup shares the plain product link.
  const openShare = () => {
    setShareOpen(true);
    if (token) void getMyReferral(token).then((s) => setReferralCode(s.code)).catch(() => undefined);
  };

  return (
    <View style={{ flex: 1 }}>
      <Screen maxWidth={MAX_WIDTH} bottomInset={space.lg}>
        <View style={styles.header}>
          <Press onPress={() => router.back()} accessibilityLabel={t("shop.back")} style={styles.round}>
            <Ionicons name="chevron-back" size={24} color={color.text} />
          </Press>
          <View style={styles.headerRight}>
            <Press onPress={openShare} accessibilityLabel={t("shop.share")} style={styles.round}>
              <Ionicons name="share-outline" size={22} color={color.text} />
            </Press>
            <Press onPress={() => router.push("/(shop)/(tabs)/cart")} accessibilityLabel={`${t("shop.cart")} ${cart.count}`} style={styles.round}>
              <Ionicons name="bag-outline" size={22} color={color.text} />
              {cart.count > 0 ? (
                <View style={styles.badge}>
                  <Txt variant="caption" tone={color.savings.onBg}>{cart.count}</Txt>
                </View>
              ) : null}
            </Press>
          </View>
        </View>
        <ShareSheet
          visible={shareOpen}
          onClose={() => setShareOpen(false)}
          url={buildShareUrl({ webOrigin: WEB_ORIGIN, locale, productId: p.id, referralCode })}
          title={p.title}
          priceLabel={formatKrw(p.priceKrw)}
          imageUrl={p.images[0]}
          onCopied={() => { setShareOpen(false); setToast({ message: t("shareSheet.toastCopied"), cart: false }); }}
        />
        <View style={styles.bleed}>
          <ProductGallery images={showOriginal ? (p.originalImages ?? p.images) : p.images} width={frameW} title={p.title} heroId={p.id} />
        </View>
        <View style={styles.info}>
          <Txt variant="caption" tone={color.trust.text}>{t("shop.soldBy", { name: p.seller.name })} ›</Txt>
          <TranslationChip product={p} onToggle={() => setShowOriginal((v) => !v)} />
          <View style={styles.nameRow}>
            <Txt variant="title" style={styles.name}>{showOriginal ? (p.originalTitle ?? p.title) : p.title}</Txt>
            <ProductBadges isNew={!!p.isNew} isBest={!!p.isBest} />
          </View>
          <ProductRating productId={p.id} locale={locale} />
          {onSale ? <Txt variant="caption" faint style={styles.strike}>{formatKrw(p.compareAtKrw ?? p.priceKrw)}</Txt> : null}
          <View style={styles.priceRow}>
            {onSale ? <Txt variant="price" tone={color.savings.text}>{pct}%</Txt> : null}
            <Txt variant="price" tone={color.text}>{formatKrw(p.priceKrw)}</Txt>
            <Press onPress={() => setCouponsOpen(true)} accessibilityRole="button" accessibilityLabel={t("coupon.product.button")} style={styles.coupon}>
              <Ionicons name="ticket-outline" size={14} color={color.text} />
              <Txt variant="caption">{t("coupon.product.button")}</Txt>
            </Press>
          </View>
          <Txt variant="caption" faint>{t("payment.notice.productKrw")}</Txt>
          <Press onPress={() => setSheetOpen(true)} accessibilityRole="button" style={styles.sizeLine}>
            <Txt variant="body">{t("shop.size")}: {colorName} / {size} ›</Txt>
          </Press>
          <Txt variant="caption" tone={!canBuy ? color.danger : low ? color.urgency.text : color.success}>
            {!canBuy ? t("shop.soldOut") : low ? t("shop.lowStock", { count: stock }) : t("shop.inStock", { count: stock })}
          </Txt>
          <FitSummary productId={p.id} locale={locale} />
          <SizeRecommendationBadge productId={p.id} locale={locale} />
        </View>
        <ProductDetails product={p} showOriginal={showOriginal} onToggleOriginal={() => setShowOriginal((v) => !v)} />
        <ReviewsSection productId={p.id} />
        <QnaSection productId={p.id} />
        <YouMayAlsoLike productId={p.id} locale={locale} onOpen={(pid) => router.push(`/product/${pid}`)} />
        <Txt variant="caption" dim>{t("shop.fitLabel")}: {t(`shop.fit.${p.fit}`)}</Txt>
        <Press onPress={() => setSellerOpen((v) => !v)} accessibilityRole="button" accessibilityState={{ expanded: sellerOpen }} style={styles.sellerToggle}>
          <Txt variant="caption" faint>{t("shop.sellerIdentity")}</Txt>
          <Ionicons name={sellerOpen ? "chevron-up" : "chevron-down"} size={16} color={color.text} />
        </Press>
        {sellerOpen ? <SellerBlock seller={p.seller} storeId={storeId} token={token ?? null} /> : null}
      </Screen>
      <StickyBuyBar
        productId={p.id}
        token={token ?? undefined}
        soldOut={allSoldOut}
        onAsk={() => router.push(`/(shop)/qna/ask/${p.id}`)}
        onBuyNow={() => setSheetOpen(true)}
      />
      <ProductCouponSheet visible={couponsOpen} onClose={() => setCouponsOpen(false)} productId={p.id} token={token ?? null} />
      <BuySheet
        visible={sheetOpen}
        onClose={() => setSheetOpen(false)}
        product={p}
        size={size}
        colorName={colorName}
        canBuy={canBuy}
        token={token ?? undefined}
        onSize={(s) => { setSize(s); setColorName(firstInStock(p, s)?.color ?? colorName); }}
        onColor={setColorName}
        onAddToCart={() => void addToCart()}
        onBuyNow={() => void buyNow()}
      />
      <Toast
        message={toast?.message ?? null}
        onDone={hideToast}
        action={toast?.cart ? { label: t("shop.viewCart"), onPress: () => { setToast(null); router.push("/(shop)/(tabs)/cart"); } } : undefined}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  header: { flexDirection: "row", justifyContent: "space-between", alignItems: "center", paddingBottom: space.sm },
  headerRight: { flexDirection: "row", alignItems: "center" },
  round: { width: 44, height: 44, alignItems: "center", justifyContent: "center" },
  badge: { position: "absolute", top: 4, end: 2, minWidth: 16, height: 16, borderRadius: 8, alignItems: "center", justifyContent: "center", paddingHorizontal: 3, backgroundColor: color.savings.bg },
  bleed: { marginHorizontal: -space.lg },
  info: { gap: space.sm, paddingTop: space.md },
  nameRow: { flexDirection: "row", flexWrap: "wrap", alignItems: "center", gap: space.xs },
  name: { flexShrink: 1 },
  strike: { textDecorationLine: "line-through" },
  priceRow: { flexDirection: "row", alignItems: "center", gap: space.sm, flexWrap: "wrap" },
  coupon: { flexDirection: "row", alignItems: "center", gap: space.xs, paddingVertical: space.xs, paddingHorizontal: space.md, borderRadius: 999, borderWidth: 1, borderColor: color.line },
  sizeLine: { paddingVertical: space.xs },
  sellerToggle: { flexDirection: "row", alignItems: "center", justifyContent: "space-between", paddingVertical: space.md, borderTopWidth: 1, borderTopColor: color.line },
});
