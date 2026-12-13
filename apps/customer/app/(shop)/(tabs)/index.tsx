import { Badge, color, KovilLogo, Press, Screen, Txt, radius, space, useScrollOffset } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { Pressable, StyleSheet, useWindowDimensions, View } from "react-native";
import type { ProductSummary } from "../../../src/api/types";
import { listProducts } from "../../../src/api/catalog";
import { ResumeBanner } from "../../../src/checkout/ResumeBanner";
import { ProductTile } from "../../../src/components/ProductTile";
import { CategoryChips } from "../../../src/home/CategoryChips";
import { DiscoveryList } from "../../../src/home/DiscoveryList";
import { GuestCouponBand } from "../../../src/home/GuestCouponBand";
import { bannerPhotos, homeSections, splitFeed } from "../../../src/home/homeSections";
import { gridColumns, tileWidth } from "../../../src/home/layout";
import { OotdRow } from "../../../src/home/OotdRow";
import { PhotoBanner } from "../../../src/home/PhotoBanner";
import { SectionHeader } from "../../../src/home/SectionHeader";
import { SurveyBand } from "../../../src/home/SurveyBand";
import { useFeed } from "../../../src/home/useFeed";
import { useT } from "../../../src/i18n";
import { LanguageChip } from "../../../src/i18n/LanguageChip";
import { BellBadge } from "../../../src/inbox/BellBadge";
import { useSession } from "../../../src/session/SessionProvider";
import { useCart } from "../../../src/cart/CartProvider";

/** Prototype .srch: gray fill, no hairline. */
const FILL_SEARCH = "#F4F4F5";

const openProduct = (p: ProductSummary) => router.push(`/(shop)/product/${p.id}`);
const openProductId = (id: string) => router.push(`/(shop)/product/${id}`);

/**
 * Home (prototype c-home / c-home-guest, DF P2-1): logo header → search → photo banner → category circles →
 * quiz band (member) or sign-up band (guest) → 3-column top grid → Trending OOTD → bottom grid.
 */
export default function HomeScreen() {
  const { t, locale } = useT();
  const { token } = useSession();
  const member = Boolean(token);
  const { count } = useCart();
  const feed = useFeed(locale, token);
  const newest = useNewest(member ? null : locale);
  const { onScroll } = useScrollOffset();
  const { width } = useWindowDimensions();
  const tile = tileWidth(width, gridColumns(width));
  const sections = homeSections(member);
  const { top, rest } = splitFeed(feed.items);

  const header = (
    <View style={styles.header}>
      <View style={styles.titleRow}>
        <KovilLogo width={110} />
        <View style={styles.headerActions}>
          <LanguageChip />
          <BellBadge token={token} />
          <Pressable onPress={() => router.push("/(shop)/(tabs)/cart")} accessibilityRole="button" accessibilityLabel={t("shop.cart")} style={styles.cart}>
            <Ionicons name="bag-outline" size={24} color={color.text} />
            {count ? <View style={styles.cartBadge}><Badge label={String(count)} /></View> : null}
          </Pressable>
        </View>
      </View>
      <Press onPress={() => router.push("/(shop)/search")} accessibilityLabel={t("shop.searchLabel")} style={styles.search}>
        <Ionicons name="search" size={18} color={color.textDim} />
        <Txt dim>{t("homeHw.searchPlaceholder")}</Txt>
      </Press>
      <PhotoBanner photos={bannerPhotos(feed.items)} onOpen={openProductId} label={t("homeHw.bannerLabel")} />
      <CategoryChips onSelect={(id) => router.push({ pathname: "/(shop)/(tabs)/browse", params: { category: id } })} />
      {member ? <SurveyBand /> : <GuestCouponBand />}
      {member ? <ResumeBanner /> : null}
      {top.length ? <SectionHeader title={t(sections.top)} /> : null}
      <View style={styles.grid}>
        {top.map((p) => <ProductTile key={p.id} p={p} width={tile} onPress={() => openProduct(p)} />)}
      </View>
      <OotdRow token={token} />
      <SectionHeader title={t(sections.bottom)} />
    </View>
  );
  return (
    <Screen scroll={false}>
      <DiscoveryList header={header} feed={feed} items={member ? rest : newest} onOpen={openProduct} onScroll={onScroll} paged={member} />
    </Screen>
  );
}

/** Guests' "New this week": the newest catalog page (GET /v1/products is newest-first). */
function useNewest(locale: string | null): ProductSummary[] {
  const [items, setItems] = useState<ProductSummary[]>([]);
  useEffect(() => {
    if (!locale) return undefined;
    let live = true;
    listProducts("", locale)
      .then((list) => live && setItems(list))
      .catch(() => live && setItems([]));
    return () => {
      live = false;
    };
  }, [locale]);
  return items;
}

const styles = StyleSheet.create({
  header: { gap: space.lg },
  titleRow: { flexDirection: "row", alignItems: "center", justifyContent: "space-between" },
  headerActions: { flexDirection: "row", alignItems: "center", gap: space.sm },
  search: {
    flexDirection: "row",
    alignItems: "center",
    gap: space.sm,
    width: "100%",
    paddingVertical: space.md,
    paddingHorizontal: space.lg,
    borderRadius: radius.lg,
    backgroundColor: FILL_SEARCH,
  },
  grid: { flexDirection: "row", flexWrap: "wrap", gap: space.md },
  cart: { width: 44, height: 44, alignItems: "center", justifyContent: "center" },
  cartBadge: { position: "absolute", top: 2, end: 0 },
});
