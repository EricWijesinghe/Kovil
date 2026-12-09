import { Button, color, Glass, radius, space, Txt } from "@kovil/ui";
import { useState } from "react";
import { ScrollView, StyleSheet, View, useWindowDimensions, type NativeScrollEvent, type NativeSyntheticEvent } from "react-native";
import { CONTENT_MAX_WIDTH } from "./layout";
import { useT } from "../i18n";

const SLIDE_HEIGHT = 180;
const DOT_SIZE = 6;
const SLIDE_COUNT = 2;

export interface HeroCarouselProps {
  onFallbackPress: () => void;
}

/** Paging hero: brand slides. No paid placement sits here (ADR-065/066: ads removed). */
export function HeroCarousel({ onFallbackPress }: HeroCarouselProps) {
  const { t } = useT();
  const { width } = useWindowDimensions();
  const slideWidth = Math.min(width, CONTENT_MAX_WIDTH) - space.lg * 2;
  const [index, setIndex] = useState(0);

  const onEnd = (e: NativeSyntheticEvent<NativeScrollEvent>) => {
    setIndex(Math.round(e.nativeEvent.contentOffset.x / slideWidth));
  };

  return (
    <View style={styles.wrap}>
      <ScrollView horizontal pagingEnabled showsHorizontalScrollIndicator={false} onMomentumScrollEnd={onEnd} style={{ width: slideWidth }}>
        <Slide width={slideWidth} eyebrow={t("shop.hero.brand")} title={t("shop.tagline")}
          cta={t("shop.seeNew")} onCta={onFallbackPress} />
        <Slide width={slideWidth} eyebrow={t("shop.hero.brand")} title={t("shop.hero.clothingFirst")}
          cta={t("shop.categories")} onCta={onFallbackPress} />
      </ScrollView>
      <View style={styles.dots} accessibilityElementsHidden importantForAccessibility="no-hide-descendants">
        {Array.from({ length: SLIDE_COUNT }, (_, i) => (
          <View key={i} style={[styles.dot, i === index ? styles.dotOn : null]} />
        ))}
      </View>
    </View>
  );
}

function Slide({ width, eyebrow, title, cta, onCta }: {
  width: number; eyebrow: string; title: string; cta?: string | undefined; onCta: () => void;
}) {
  // White hero (ADR-030 rev.7): ink copy on white.
  return (
    <Glass radius={radius.lg} strong style={[styles.slide, { width }]}>
      <View style={[StyleSheet.absoluteFill, { backgroundColor: color.light.bg }]} />
      <View style={styles.copy}>
        <Txt variant="caption" tone={color.text}>{eyebrow}</Txt>
        <Txt variant="headline" tone={color.text}>{title}</Txt>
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
  dotOn: { backgroundColor: color.action.bg },
});
