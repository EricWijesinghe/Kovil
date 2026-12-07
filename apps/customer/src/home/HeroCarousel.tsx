import { Button, color, Glass, GradientFill, gradient, radius, space, Txt } from "@kovil/ui";
import { Image } from "expo-image";
import { useState } from "react";
import { ScrollView, StyleSheet, View, useWindowDimensions, type NativeScrollEvent, type NativeSyntheticEvent } from "react-native";
import type { BannerCreative } from "./banner";
import { CONTENT_MAX_WIDTH } from "./layout";
import { useT } from "../i18n";

const SLIDE_HEIGHT = 180;
const DOT_SIZE = 6;

export interface HeroCarouselProps {
  banner: BannerCreative | null;
  onFallbackPress: () => void;
  onAdPress: (b: BannerCreative) => void;
}

/** Paging hero: served HOME_BANNER first (labelled Sponsored), then brand fallback slides. */
export function HeroCarousel({ banner, onFallbackPress, onAdPress }: HeroCarouselProps) {
  const { t } = useT();
  const { width } = useWindowDimensions();
  const slideWidth = Math.min(width, CONTENT_MAX_WIDTH) - space.lg * 2;
  const [index, setIndex] = useState(0);
  const total = banner ? 3 : 2;

  const onEnd = (e: NativeSyntheticEvent<NativeScrollEvent>) => {
    setIndex(Math.round(e.nativeEvent.contentOffset.x / slideWidth));
  };

  return (
    <View style={styles.wrap}>
      <ScrollView horizontal pagingEnabled showsHorizontalScrollIndicator={false} onMomentumScrollEnd={onEnd} style={{ width: slideWidth }}>
        {banner ? (
          <Slide width={slideWidth} index={0} eyebrow={t("shop.sponsoredLabel")} title={banner.headline} imageUrl={banner.imageUrl}
            cta={banner.cta && banner.ctaUrl ? banner.cta : undefined} onCta={() => onAdPress(banner)} />
        ) : null}
        <Slide width={slideWidth} index={banner ? 1 : 0} eyebrow={t("shop.hero.brand")} title={t("shop.tagline")}
          cta={t("shop.seeNew")} onCta={onFallbackPress} />
        <Slide width={slideWidth} index={banner ? 2 : 1} eyebrow={t("shop.hero.brand")} title={t("shop.hero.clothingFirst")}
          cta={t("shop.categories")} onCta={onFallbackPress} />
      </ScrollView>
      <View style={styles.dots} accessibilityElementsHidden importantForAccessibility="no-hide-descendants">
        {Array.from({ length: total }, (_, i) => (
          <View key={i} style={[styles.dot, i === index ? styles.dotOn : null]} />
        ))}
      </View>
    </View>
  );
}

function Slide({ width, index, eyebrow, title, cta, onCta, imageUrl }: {
  width: number; index: number; eyebrow: string; title: string; cta?: string | undefined; onCta: () => void; imageUrl?: string | null;
}) {
  const pair = gradient.tiles[index % gradient.tiles.length];
  return (
    <Glass radius={radius.lg} strong style={[styles.slide, { width }]}>
      {imageUrl ? (
        <Image source={imageUrl} style={StyleSheet.absoluteFill} contentFit="cover" transition={250} />
      ) : (
        <GradientFill colors={pair ?? [color.night, color.ink]} />
      )}
      {/* Dark scrim keeps the white copy at AA contrast on any gradient or photo. */}
      <View pointerEvents="none" style={[StyleSheet.absoluteFill, { backgroundColor: color.night, opacity: 0.28 }]} />
      <View style={styles.copy}>
        <Txt variant="caption" tone={color.solidGlass}>{eyebrow}</Txt>
        <Txt variant="headline" tone={color.solidGlass}>{title}</Txt>
        {cta ? <Button label={cta} onPress={onCta} kind="glass" /> : null}
      </View>
    </Glass>
  );
}

const styles = StyleSheet.create({
  wrap: { gap: space.sm },
  slide: { height: SLIDE_HEIGHT, justifyContent: "flex-end", overflow: "hidden" },
  copy: { padding: space.lg, gap: space.sm },
  dots: { flexDirection: "row", justifyContent: "center", gap: space.xs },
  dot: { width: DOT_SIZE, height: DOT_SIZE, borderRadius: DOT_SIZE / 2, backgroundColor: color.glassBorder },
  dotOn: { backgroundColor: color.saffron },
});
