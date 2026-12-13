import { Failed, Loading, Screen, color, formatKrw, space, tap } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useCallback, useEffect, useRef, useState } from "react";
import { ScrollView, StyleSheet, View, useWindowDimensions, type ScrollViewInstance } from "react-native";
import { getMyReferral } from "../../../src/api/referral";
import { getProductReviewSummary } from "../../../src/api/reviews";
import { useLoginGate } from "../../../src/auth/LoginGate";
import { useCart } from "../../../src/cart/CartProvider";
import { useLoadedProduct } from "../../../src/catalog/useLoadedProduct";
import { listProductOotd } from "../../../src/community/communityApi";
import { Toast } from "../../../src/components/Toast";
import { YouMayAlsoLike } from "../../../src/components/YouMayAlsoLike";
import { ReviewsSection } from "../../../src/components/reviews/ReviewsSection";
import { ProductCouponSheet } from "../../../src/coupons/ProductCouponSheet";
import { useT } from "../../../src/i18n";
import { HeartButton } from "../../../src/likes/HeartButton";
import { StockAlertButton } from "../../../src/likes/StockAlertButton";
import { CosmeticsSection } from "../../../src/product/CosmeticsSection";
import { FitSummary } from "../../../src/product/FitSummary";
import { ProductBadges } from "../../../src/product/ProductBadges";
import { ProductDetails } from "../../../src/product/ProductDetails";
import { ProductGallery } from "../../../src/product/ProductGallery";
import { SellerInfoRow } from "../../../src/product/SellerInfoRow";
import { StickyBuyBar } from "../../../src/product/StickyBuyBar";
import { TaggedOotd } from "../../../src/product/TaggedOotd";
import { ZeroReviewSpecs } from "../../../src/product/ZeroReviewSpecs";
import { OptionSheet, type OptionPick } from "../../../src/product/pdp/OptionSheet";
import { PdpHeader } from "../../../src/product/pdp/PdpHeader";
import { PdpInfoTable } from "../../../src/product/pdp/PdpInfoTable";
import { PdpSummary, type PdpStats } from "../../../src/product/pdp/PdpSummary";
import { PdpTabBar } from "../../../src/product/pdp/PdpTabBar";
import { ProductGone } from "../../../src/product/pdp/ProductGone";
import { SizeTab } from "../../../src/product/pdp/SizeTab";
import { DEFAULT_DISPATCH_DAYS } from "../../../src/product/pdp/pdpConstants";
import { tabsFor, type PdpTab } from "../../../src/product/pdp/pdpModel";
import { QnaSection } from "../../../src/qna/QnaSection";
import { recordView } from "../../../src/recent/recentSync";
import { useSession } from "../../../src/session/SessionProvider";
import { ShareSheet } from "../../../src/share/ShareSheet";
import { WEB_ORIGIN, buildShareUrl } from "../../../src/share/shareUrl";

// Buy bar: 44pt controls plus the dock inset and breathing room.
const BUY_BAR_CLEARANCE = 112;
const MAX_IMG = 720;

/** Review and OOTD counts for the summary line; each is supplementary, so a failure leaves it out. */
function usePdpStats(productId: string | undefined, token: string | undefined, locale: string): PdpStats | null {
  const [stats, setStats] = useState<PdpStats | null>(null);
  useEffect(() => {
    if (!productId) return;
    let live = true;
    void Promise.all([
      getProductReviewSummary(productId, locale).catch(() => null),
      listProductOotd(productId, token ?? null, locale).catch(() => null),
    ]).then(([rv, ootd]) => {
      if (!live) return;
      setStats({
        rating: rv?.averageRating ?? null,
        reviewCount: rv?.count ?? 0,
        ootdCount: ootd?.items.length ?? 0,
        ootdMore: !!ootd?.nextCursor,
      });
    });
    return () => { live = false; };
  }, [productId, token, locale]);
  return stats;
}

/** c-product: full-width 3:4 gallery, summary, info table, Details/Size/Reviews/OOTD/Q&A tabs, sticky heart · Ask · Buy now. */
export default function ProductScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const { t, locale } = useT();
  const { width } = useWindowDimensions();
  const cart = useCart();
  const { token } = useSession();
  const { openLoginSheet } = useLoginGate();
  const q = useLoadedProduct(id ?? "", locale);
  const p = q.product;
  const stats = usePdpStats(p?.id, token, locale);
  const scroll = useRef<ScrollViewInstance>(null);
  const [tabY, setTabY] = useState(0);
  const [tab, setTab] = useState<PdpTab>("details");
  const [optionOpen, setOptionOpen] = useState(false);
  const [couponsOpen, setCouponsOpen] = useState(false);
  const [shareOpen, setShareOpen] = useState(false);
  const [showOriginal, setShowOriginal] = useState(false); // Translated view by default; the title chip flips it
  const [referralCode, setReferralCode] = useState<string | undefined>();
  const [toast, setToast] = useState<string | null>(null);
  const hideToast = useCallback(() => setToast(null), []);

  const pid = p?.id;
  useEffect(() => {
    if (pid) void recordView(pid, token).catch(() => undefined); // best-effort history write
  }, [pid, token]);

  if (q.loading) return <Screen><Loading /></Screen>;
  if (q.gone) return <ProductGone />;
  if (q.error || !p) return <Screen><Failed text={t("shop.loadError")} retryLabel={t("shop.retry")} onRetry={q.reload} /></Screen>;

  const allSoldOut = p.variants.every((v) => v.stock <= 0);
  const tabs = tabsFor(!!p.cosmetics);
  const imgW = Math.min(width, MAX_IMG);

  const openTab = (next: PdpTab) => {
    setTab(next);
    scroll.current?.scrollTo({ y: tabY, animated: true });
  };

  const addToCart = (pick: OptionPick) => {
    void cart.add({
      productId: p.id, variantId: pick.variantId, title: p.title, variantLabel: `${pick.size} / ${pick.color}`,
      unitKrw: p.priceKrw, stock: pick.stock, qty: pick.qty,
    });
    tap("success");
    setOptionOpen(false);
    setToast(t("c.added"));
  };

  /** Buy now: checks out this option alone via the checkout screen; the server cart is not touched. */
  const buyNow = (pick: OptionPick) => {
    const href = `/(shop)/checkout?buyNowSku=${encodeURIComponent(pick.variantId)}&buyNowQty=${pick.qty}`;
    setOptionOpen(false);
    if (token) router.push(href as never);
    else openLoginSheet(href);
  };

  const ask = () => {
    const href = `/(shop)/qna/ask/${p.id}`;
    if (token) router.push(href as never);
    else openLoginSheet(href);
  };

  // The referral code is optional: a failed lookup shares the plain product link.
  const openShare = () => {
    setShareOpen(true);
    if (token) void getMyReferral(token).then((s) => setReferralCode(s.code)).catch(() => undefined);
  };

  return (
    <View style={styles.page}>
      <PdpHeader cartCount={cart.count} onBack={() => router.back()} onShare={openShare} onCart={() => router.push("/(shop)/(tabs)/cart")} />
      <ScrollView ref={scroll} contentContainerStyle={{ paddingBottom: BUY_BAR_CLEARANCE }}>
        <View style={styles.galleryWrap}>
          <ProductGallery images={showOriginal ? (p.originalImages ?? p.images) : p.images} width={imgW} title={p.title} heroId={p.id} />
        </View>
        <View style={styles.body}>
          <ProductBadges isNew={!!p.isNew} isBest={!!p.isBest} />
          <PdpSummary
            sellerName={p.seller.name}
            title={showOriginal ? (p.originalTitle ?? p.title) : p.title}
            showOriginal={showOriginal}
            onToggleOriginal={() => setShowOriginal((v) => !v)}
            canToggle={!!p.originalAvailable}
            stats={stats}
            priceKrw={p.priceKrw}
            compareAtKrw={p.compareAtKrw}
            onSeller={null}
            onReviews={() => openTab("reviews")}
            onOotd={() => openTab("ootd")}
            onCoupon={() => setCouponsOpen(true)}
          />
          <PdpInfoTable
            sizeValue={t(`shop.fit.${p.fit}`)}
            onSizeGuide={() => openTab("size")}
            priceKrw={p.priceKrw}
            shippingKrw={p.shippingKrw}
            dispatchDays={p.dispatchDays ?? DEFAULT_DISPATCH_DAYS}
            locale={locale}
          />
          <FitSummary productId={p.id} locale={locale} />
          <ZeroReviewSpecs productId={p.id} locale={locale} sizeChart={p.sizeChart} modelInfo={p.modelInfo} />
        </View>
        <View onLayout={(e) => setTabY(e.nativeEvent.layout.y)}>
          <PdpTabBar tabs={tabs} active={tab} onChange={setTab} />
        </View>
        <View style={styles.tabBody}>
          {tab === "details" ? <ProductDetails product={p} showOriginal={showOriginal} onToggleOriginal={() => setShowOriginal((v) => !v)} /> : null}
          {tab === "ingredients" && p.cosmetics ? <CosmeticsSection block={p.cosmetics} /> : null}
          {tab === "size" ? <SizeTab rows={p.sizeChart} refs={p.sizeReference} highlight="" /> : null}
          {tab === "reviews" ? <ReviewsSection productId={p.id} /> : null}
          {tab === "ootd" ? <TaggedOotd productId={p.id} /> : null}
          {tab === "qna" ? <QnaSection productId={p.id} /> : null}
        </View>
        <View style={styles.body}>
          <YouMayAlsoLike productId={p.id} locale={locale} title={t("pdpx.alsoLike")} onOpen={(next) => router.push(`/product/${next}`)} />
          <SellerInfoRow seller={p.seller} />
        </View>
      </ScrollView>
      <ShareSheet
        visible={shareOpen}
        onClose={() => setShareOpen(false)}
        url={buildShareUrl({ webOrigin: WEB_ORIGIN, locale, productId: p.id, referralCode })}
        title={p.title}
        priceLabel={formatKrw(p.priceKrw)}
        imageUrl={p.images[0]}
        onCopied={() => { setShareOpen(false); setToast(t("shareSheet.toastCopied")); }}
      />
      <OptionSheet
        product={p}
        visible={optionOpen}
        token={token}
        onClose={() => setOptionOpen(false)}
        onSizeGuide={() => { setOptionOpen(false); openTab("size"); }}
        onAddToCart={addToCart}
        onBuyNow={buyNow}
      />
      <ProductCouponSheet visible={couponsOpen} onClose={() => setCouponsOpen(false)} productId={p.id} token={token ?? null} />
      <StickyBuyBar
        heart={<HeartButton productId={p.id} token={token} soldOut={allSoldOut} />}
        onAsk={ask}
        onBuyNow={() => setOptionOpen(true)}
        soldOut={allSoldOut ? <StockAlertButton productId={p.id} token={token} bar /> : undefined}
      />
      <Toast message={toast} onDone={hideToast} action={{ label: t("shop.viewCart"), onPress: () => router.push("/(shop)/(tabs)/cart") }} />
    </View>
  );
}

const styles = StyleSheet.create({
  page: { flex: 1, backgroundColor: color.light.bg },
  galleryWrap: { alignItems: "center" },
  body: { paddingHorizontal: space.lg, paddingTop: space.lg, gap: space.lg },
  tabBody: { paddingTop: space.lg, gap: space.lg },
});
