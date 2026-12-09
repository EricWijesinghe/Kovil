import { Button, formatKrw, Glass, LargeTitle, Press, Screen, Txt, radius, space, useScrollOffset } from "@kovil/ui";
import { router } from "expo-router";
import { Linking, StyleSheet, View } from "react-native";
import type { ProductSummary } from "../../../src/api/types";
import { ResumeBanner } from "../../../src/checkout/ResumeBanner";
import { CategoryChips } from "../../../src/home/CategoryChips";
import { DiscoveryList } from "../../../src/home/DiscoveryList";
import { HeroCarousel } from "../../../src/home/HeroCarousel";
import { Rail } from "../../../src/home/Rail";
import { RecentRail } from "../../../src/recent/RecentRail";
import { recordAdEvent } from "../../../src/home/adApi";
import type { BannerCreative } from "../../../src/home/banner";
import { newArrivals, trending, UNDER_KRW, underPrice } from "../../../src/home/rails";
import { useFeed } from "../../../src/home/useFeed";
import { useHomeBanner } from "../../../src/home/useHomeBanner";
import { GuestSignupBand } from "../../../src/auth/GuestSignupBand";
import { useT } from "../../../src/i18n";
import { LanguageChip } from "../../../src/i18n/LanguageSheet";
import { BellBadge } from "../../../src/inbox/BellBadge";
import { useSession } from "../../../src/session/SessionProvider";

const openProduct = (p: ProductSummary) => router.push(`/(shop)/product/${p.id}`);
const openBrowse = () => router.push("/(shop)/(tabs)/browse");

/** Served ad click: record best-effort, open only the validated https destination. */
function openAd(b: BannerCreative) {
  if (!b.ctaUrl) return;
  void recordAdEvent(b.serveId, "CLICK").catch(() => undefined); // analytics best-effort, see useHomeBanner
  void Linking.openURL(b.ctaUrl);
}

/** Home: served hero banner, clothing chips, curated rails, then the infinite discovery grid. */
export default function HomeScreen() {
  const { t, locale } = useT();
  const { token } = useSession();
  const feed = useFeed(locale);
  const banner = useHomeBanner(locale);
  const { scrollY, onScroll } = useScrollOffset();
  const header = (
    <View style={styles.header}>
      <View style={styles.titleRow}>
        <LargeTitle scrollY={scrollY}>{t("shop.home")}</LargeTitle>
        <View style={styles.headerActions}>
          <LanguageChip />
          <BellBadge token={token} />
        </View>
      </View>
      <Press onPress={() => router.push("/(shop)/search")} accessibilityLabel={t("shop.search")} style={styles.full}>
        <Glass radius={radius.pill} strong style={styles.search}>
          <Txt dim>{t("shop.searchPlaceholder")}</Txt>
        </Glass>
      </Press>
      <ResumeBanner />
      {token ? null : <GuestSignupBand />}
      <Button label={t("newcomer.hub.title")} kind="glass" onPress={() => router.push("/newcomer")} />
      <Button label={t("telecom.title")} kind="glass" onPress={() => router.push("/telecom")} />
      <HeroCarousel banner={banner} onFallbackPress={openBrowse} onAdPress={openAd} />
      <Txt variant="bodyLg" style={styles.heading}>{t("shop.categories")}</Txt>
      <CategoryChips onSelect={(id) => router.push({ pathname: "/(shop)/(tabs)/browse", params: { category: id } })} />
      <Rail title={t("shop.rail.newArrivals")} items={newArrivals(feed.items)} onOpen={openProduct} />
      <Rail title={t("shop.rail.under", { amount: formatKrw(UNDER_KRW) })} items={underPrice(feed.items)} onOpen={openProduct} />
      <Rail title={t("shop.rail.trending")} items={trending(feed.items)} onOpen={openProduct} />
      <RecentRail />
      <Txt variant="bodyLg" style={styles.heading}>{t("shop.curated")}</Txt>
    </View>
  );
  return (
    <Screen scroll={false}>
      <DiscoveryList header={header} feed={feed} onOpen={openProduct} onScroll={onScroll} />
    </Screen>
  );
}

const styles = StyleSheet.create({
  header: { gap: space.lg },
  titleRow: { flexDirection: "row", alignItems: "center", justifyContent: "space-between" },
  headerActions: { flexDirection: "row", alignItems: "center", gap: space.sm },
  full: { width: "100%" },
  search: { paddingVertical: space.md, paddingHorizontal: space.lg },
  heading: { fontWeight: "700" },
});
