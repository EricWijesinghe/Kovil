import { color, radius, space, Txt } from "@kovil/ui";
import { Image } from "expo-image";
import { useState } from "react";
import { Pressable, ScrollView, StyleSheet, View, useWindowDimensions, type NativeScrollEvent, type NativeSyntheticEvent } from "react-native";
import Svg, { Defs, LinearGradient, Rect, Stop } from "react-native-svg";
import { useT } from "../i18n";
import { CONTENT_MAX_WIDTH } from "./layout";

// Prototype v1.3 .ban: 300px tall, 6px radius, full-bleed photo with a bottom scrim and white copy.
const SLIDE_HEIGHT = 300;
const DOT_SIZE = 6;

export interface HeroCarouselProps {
  /** Real image URLs from the feed (one per slide). Missing URLs fall back to a black field. */
  images: readonly (string | undefined)[];
  onFallbackPress: () => void;
}

/** Paging hero: brand slides on real catalog photos. No paid placement sits here (ADR-065/066: ads removed). */
export function HeroCarousel({ images, onFallbackPress }: HeroCarouselProps) {
  const { t } = useT();
  const { width } = useWindowDimensions();
  const slideWidth = Math.min(width, CONTENT_MAX_WIDTH) - space.lg * 2;
  const [index, setIndex] = useState(0);
  const copy = [t("shop.tagline"), t("shop.hero.clothingFirst")];

  const onEnd = (e: NativeSyntheticEvent<NativeScrollEvent>) => {
    setIndex(Math.round(e.nativeEvent.contentOffset.x / slideWidth));
  };

  return (
    <View style={styles.wrap}>
      <ScrollView horizontal pagingEnabled showsHorizontalScrollIndicator={false} onMomentumScrollEnd={onEnd} style={{ width: slideWidth }}>
        {copy.map((title, i) => (
          <Slide key={i} width={slideWidth} eyebrow={t("shop.hero.brand")} title={title} uri={images[i]} onPress={onFallbackPress} />
        ))}
      </ScrollView>
      <View style={styles.dots} accessibilityElementsHidden importantForAccessibility="no-hide-descendants">
        {copy.map((_, i) => (
          <View key={i} style={[styles.dot, i === index ? styles.dotOn : null]} />
        ))}
      </View>
    </View>
  );
}

function Slide({ width, eyebrow, title, uri, onPress }: {
  width: number; eyebrow: string; title: string; uri: string | undefined; onPress: () => void;
}) {
  return (
    <Pressable onPress={onPress} accessibilityRole="button" accessibilityLabel={title} style={[styles.slide, { width }]}>
      {uri ? <Image source={uri} style={StyleSheet.absoluteFill} contentFit="cover" transition={250} accessible={false} /> : null}
      <Svg style={StyleSheet.absoluteFill} accessible={false}>
        <Defs>
          <LinearGradient id="scrim" x1="0" y1="0" x2="0" y2="1">
            <Stop offset="0.45" stopColor="#000" stopOpacity="0" />
            <Stop offset="1" stopColor="#000" stopOpacity="0.6" />
          </LinearGradient>
        </Defs>
        <Rect x="0" y="0" width="100%" height="100%" fill="url(#scrim)" />
      </Svg>
      <View style={styles.copy}>
        <Txt variant="caption" tone={color.light.bg}>{eyebrow}</Txt>
        <Txt variant="headline" tone={color.light.bg}>{title}</Txt>
      </View>
    </Pressable>
  );
}

const styles = StyleSheet.create({
  wrap: { gap: space.sm },
  slide: { height: SLIDE_HEIGHT, justifyContent: "flex-end", overflow: "hidden", borderRadius: radius.md, backgroundColor: color.ink },
  copy: { paddingHorizontal: space.lg, paddingBottom: space.lg, gap: space.xs },
  dots: { flexDirection: "row", justifyContent: "center", gap: space.xs },
  dot: { width: DOT_SIZE, height: DOT_SIZE, borderRadius: DOT_SIZE / 2, backgroundColor: color.line },
  dotOn: { backgroundColor: color.action.bg },
});
