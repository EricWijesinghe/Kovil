import { Ionicons } from "@expo/vector-icons";
import {
  Button,
  Glass,
  GlassCard,
  GlassSheet,
  Loading,
  Failed,
  Press,
  Price,
  Screen,
  Txt,
  color,
  formatKrw,
  radius,
  space,
  tap,
} from "@kovil/ui";
import { ProductCouponSheet } from "../../../src/coupons/ProductCouponSheet";
import { router, useLocalSearchParams } from "expo-router";
import { useCallback, useEffect, useState } from "react";
import { StyleSheet, View, useWindowDimensions } from "react-native";
import { getMyReferral } from "../../../src/api/referral";
import { Toast } from "../../../src/components/Toast";
import { useCart } from "../../../src/cart/CartProvider";
import { findVariant, firstInStock, sizesOf } from "../../../src/catalog/variants";
import { SizeChartSheet } from "../../../src/components/SizeChartSheet";
import { preferredSizeSystem, sizeLabel } from "../../../src/catalog/sizeConversion";
import { VariantPicker } from "../../../src/components/VariantPicker";
import { ReviewsSection } from "../../../src/components/reviews/ReviewsSection";
import { QnaSection } from "../../../src/qna/QnaSection";
import { YouMayAlsoLike } from "../../../src/components/YouMayAlsoLike";
import { useT } from "../../../src/i18n";
import { recordView } from "../../../src/recent/recentSync";
import { useSession } from "../../../src/session/SessionProvider";
import { useLoadedProduct } from "../../../src/catalog/useLoadedProduct";
import { FitSummary } from "../../../src/product/FitSummary";
import { SizeRecommendationBadge } from "../../../src/fit/SizeRecommendationBadge";
import { HeartButton } from "../../../src/likes/HeartButton";
import { StockAlertButton } from "../../../src/likes/StockAlertButton";
import { ProductGallery } from "../../../src/product/ProductGallery";
import { SellerBlock } from "../../../src/product/SellerBlock";
import { StickyBuyBar } from "../../../src/product/StickyBuyBar";
import { signInHref } from "../../../src/auth/signInHref";
import { ProductBadges } from "../../../src/product/ProductBadges";
import { ProductDetails } from "../../../src/product/ProductDetails";
import { FxPriceLines } from "../../../src/fx/FxPriceLines";
import { ShareSheet } from "../../../src/share/ShareSheet";
import { WEB_ORIGIN, buildShareUrl } from "../../../src/share/shareUrl";

// Buy bar: 8pt rhythm, one-line shipping copy, ~72px pill plus 16px dock inset and 40px breathing room.
const BUY_BAR_CLEARANCE = 128;
import { stockState } from "../../../src/product/stock";

const MAX_IMG = 640;
const ADDED_MS = 1600;

/** Product detail: gallery, KRW price, seller identity above the fold (FR-CUS-008), variant and size picker, sticky buy bar. */
export default function ProductScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const { t, locale } = useT();
  const { width } = useWindowDimensions();
  const cart = useCart();
  const q = useLoadedProduct(id ?? "", locale);
  const [size, setSize] = useState("");
  const [colorName, setColorName] = useState("");
  const [added, setAdded] = useState(false);
  const [shareOpen, setShareOpen] = useState(false);
  const [toast, setToast] = useState<string | null>(null);
  const hideToast = useCallback(() => setToast(null), []);
  const [referralCode, setReferralCode] = useState<string | undefined>();
  const p = q.product;
  const { token } = useSession();
  const [couponsOpen, setCouponsOpen] = useState(false);
  const [optionOpen, setOptionOpen] = useState(false);
  const [showOriginal, setShowOriginal] = useState(false); // Translated view by default; the Details chip flips it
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

  if (q.loading)
    return (
      <Screen>
        <Loading />
      </Screen>
    );
  if (q.error || !p)
    return (
      <Screen>
        <Failed text={t("shop.loadError")} retryLabel={t("shop.retry")} onRetry={q.reload} />
      </Screen>
    );

  const variant = findVariant(p, size, colorName);
  const canBuy = !!variant && variant.stock > 0;
  const allSoldOut = p.variants.every((v) => v.stock <= 0);
  const stock = variant?.stock ?? 0;
  const low = canBuy && stockState(stock) === "low";
  const imgW = Math.min(width - space.lg * 2, MAX_IMG);

  const add = () => {
    if (!variant) return;
    cart.add({
      productId: p.id,
      variantId: variant.id,
      title: p.title,
      variantLabel: `${size} / ${colorName}`,
      unitKrw: p.priceKrw,
      stock: variant.stock,
    });
    tap("success");
    setAdded(true);
    setToast(t("c.added"));
    setTimeout(() => setAdded(false), ADDED_MS);
  };

  /** Buy now: checks out this variant alone via the checkout screen; the server cart is not touched. */
  const buyNow = () => {
    if (!variant) return;
    const href = `/(shop)/checkout?buyNowSku=${encodeURIComponent(variant.id)}&buyNowQty=1`;
    router.push((token ? href : signInHref(href)) as never);
  };

  // The referral code is optional: a failed lookup shares the plain product link.
  const openShare = () => {
    setShareOpen(true);
    if (token)
      void getMyReferral(token)
        .then((s) => setReferralCode(s.code))
        .catch(() => undefined);
  };

  return (
    <View style={{ flex: 1 }}>
      <Screen maxWidth={720} bottomInset={BUY_BAR_CLEARANCE}>
        <View style={styles.header}>
          <Press onPress={() => router.back()} accessibilityLabel={t("shop.back")}>
            <Glass radius={radius.pill} strong style={styles.round}>
              <Ionicons name="chevron-back" size={22} color={color.text} />
            </Glass>
          </Press>
          <Press onPress={openShare} accessibilityLabel={t("shop.share")}>
            <Glass radius={radius.pill} strong style={styles.round}>
              <Ionicons name="share-outline" size={22} color={color.text} />
            </Glass>
          </Press>
        </View>
        <ShareSheet
          visible={shareOpen}
          onClose={() => setShareOpen(false)}
          url={buildShareUrl({ webOrigin: WEB_ORIGIN, locale, productId: p.id, referralCode })}
          title={p.title}
          priceLabel={formatKrw(p.priceKrw)}
          imageUrl={p.images[0]}
          onCopied={() => { setShareOpen(false); setToast(t("shareSheet.toastCopied")); }}
        />
        <ProductGallery
          images={showOriginal ? (p.originalImages ?? p.images) : p.images}
          width={imgW}
          title={p.title}
          heroId={p.id}
        />
        <GlassCard style={{ padding: space.xl, gap: space.md }}>
          <ProductBadges isNew={!!p.isNew} isBest={!!p.isBest} />
          <Txt variant="caption" faint>
            {p.brand}
          </Txt>
          <Txt variant="title">{showOriginal ? (p.originalTitle ?? p.title) : p.title}</Txt>
          {/* Prototype v1.3 price row: price left, compact outline Coupon right. */}
          <View style={styles.priceRow}>
            <View style={styles.priceText}>
              <Price krw={p.priceKrw} compareAtKrw={p.compareAtKrw} size="display" />
              <FxPriceLines krw={p.priceKrw} detail />
              <Txt variant="caption" dim>{t("payment.notice.productKrw")}</Txt>
            </View>
            <Press onPress={() => setCouponsOpen(true)} accessibilityRole="button" accessibilityLabel={t("coupon.product.button")} style={styles.coupon}>
              <Ionicons name="ticket-outline" size={16} color={color.text} />
              <Txt variant="caption" tone={color.text}>{t("coupon.product.button")}</Txt>
            </Press>
          </View>
          {p.cosmetic ? <Txt variant="caption" tone={color.danger}>{t("pdp.cosmeticNoReturn")}</Txt> : null}
          <SellerBlock seller={p.seller} storeId={storeId} token={token ?? null} />
          <FitSummary productId={p.id} locale={locale} />
          <SizeRecommendationBadge productId={p.id} locale={locale} />
          <Button
            kind="glass"
            label={added ? t("shop.added") : t("shop.addToCart")}
            onPress={add}
            disabled={!canBuy}
          />
          <HeartButton productId={p.id} token={token} soldOut={allSoldOut} />
        </GlassCard>
        <GlassCard>
          <Button
            kind="glass"
            icon="options-outline"
            label={`${sizeLabel(p.sizeReference, size, preferredSizeSystem())} / ${colorName}`}
            onPress={() => setOptionOpen(true)}
          />
          <Txt variant="caption" tone={!canBuy ? color.danger : low ? color.urgency.text : color.success}>
            {!canBuy
              ? t("shop.soldOut")
              : low
                ? t("shop.lowStock", { count: stock })
                : t("shop.inStock", { count: stock })}
          </Txt>
          {!canBuy ? <StockAlertButton productId={p.id} token={token} /> : null}
          <SizeChartSheet rows={p.sizeChart} refs={p.sizeReference} />
        </GlassCard>
        <GlassSheet visible={optionOpen} onClose={() => setOptionOpen(false)}>
          <VariantPicker
            product={p}
            size={size}
            color={colorName}
            onSize={(s) => {
              setSize(s);
              setColorName(firstInStock(p, s)?.color ?? colorName);
            }}
            onColor={setColorName}
          />
          <Button kind="glass" label={t("shop.done")} onPress={() => setOptionOpen(false)} />
        </GlassSheet>
        <ProductDetails
          product={p}
          showOriginal={showOriginal}
          onToggleOriginal={() => setShowOriginal((v) => !v)}
        />
        <ReviewsSection productId={p.id} />
        <QnaSection productId={p.id} />
        <YouMayAlsoLike productId={p.id} locale={locale} onOpen={(pid) => router.push(`/product/${pid}`)} />
        <Txt variant="caption" dim>
          {t("shop.fitLabel")}: {t(`shop.fit.${p.fit}`)}
        </Txt>
      </Screen>
      <ProductCouponSheet
        visible={couponsOpen}
        onClose={() => setCouponsOpen(false)}
        productId={p.id}
        token={token ?? null}
      />
      <StickyBuyBar
        priceKrw={p.priceKrw}
        compareAtKrw={p.compareAtKrw}
        shippingKrw={p.shippingKrw}
        state={{ canBuy }}
        onBuyNow={buyNow}
        heart={<HeartButton productId={p.id} token={token} soldOut={allSoldOut} />}
        onAsk={() => router.push((token ? `/(shop)/qna/ask/${p.id}` : signInHref(`/(shop)/qna/ask/${p.id}`)) as never)}
      />
      <Toast message={toast} onDone={hideToast} action={{ label: t("shop.viewCart"), onPress: () => router.push("/(shop)/(tabs)/cart") }} />
    </View>
  );
}

const styles = StyleSheet.create({
  priceRow: { flexDirection: "row", alignItems: "center", justifyContent: "space-between", gap: space.md },
  priceText: { flex: 1, gap: space.xs },
  coupon: {
    flexDirection: "row",
    alignItems: "center",
    gap: space.xs,
    minHeight: 36,
    paddingHorizontal: space.md,
    borderRadius: 99,
    borderWidth: 1,
    borderColor: color.text,
  },
  header: { flexDirection: "row", justifyContent: "space-between" },
  round: { width: 44, height: 44, alignItems: "center", justifyContent: "center" },
});
