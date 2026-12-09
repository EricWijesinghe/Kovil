import { Screen, space, Txt, useScrollOffset } from "@kovil/ui";
import { router } from "expo-router";
import { StyleSheet, View } from "react-native";
import type { CategoryId } from "../../../src/catalog/categories";
import type { ProductSummary } from "../../../src/api/types";
import { ResumeBanner } from "../../../src/checkout/ResumeBanner";
import { GuestSignupBand } from "../../../src/auth/GuestSignupBand";
import { CategoryChips } from "../../../src/home/CategoryChips";
import { DiscoveryList } from "../../../src/home/DiscoveryList";
import { HOME_BANNERS } from "../../../src/home/banners";
import { HeroCarousel } from "../../../src/home/HeroCarousel";
import { HomeHeader } from "../../../src/home/HomeHeader";
import { StyleQuizStrip } from "../../../src/home/StyleQuizStrip";
import { useFeed } from "../../../src/home/useFeed";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";

const openProduct = (p: ProductSummary) => router.push(`/(shop)/product/${p.id}`);
const openCategory = (id: CategoryId) =>
  router.push({ pathname: "/(shop)/(tabs)/browse", params: { category: id } });

/** Home (design v1.3): logo header, photo banner, category photos, style quiz strip, then the 3-column feed. */
export default function HomeScreen() {
  const { t, locale } = useT();
  const { token } = useSession();
  const feed = useFeed(locale);
  const { onScroll } = useScrollOffset();
  const header = (
    <View style={styles.header}>
      <HomeHeader />
      <ResumeBanner />
      {token ? null : <GuestSignupBand />}
      <HeroCarousel banners={HOME_BANNERS} />
      <CategoryChips onSelect={openCategory} />
      <StyleQuizStrip />
      <Txt variant="bodyLg" style={styles.heading}>
        {t("shop.pickedForYou")}
      </Txt>
    </View>
  );
  return (
    <Screen scroll={false}>
      <DiscoveryList header={header} feed={feed} onOpen={openProduct} onScroll={onScroll} />
    </Screen>
  );
}

const styles = StyleSheet.create({
  header: { gap: space.md },
  heading: { fontWeight: "700" },
});
