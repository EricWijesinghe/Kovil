import { color, radius, space, Txt } from "@kovil/ui";
import { Image } from "expo-image";
import { useState } from "react";
import { Pressable, ScrollView, StyleSheet, View, useWindowDimensions, type NativeScrollEvent, type NativeSyntheticEvent } from "react-native";
import type { BannerPhoto } from "./homeSections";
import { CONTENT_MAX_WIDTH } from "./layout";

// Prototype .ban: 300px tall, 6px radius, full-bleed photo, "1 / 12" counter bottom-right.
const SLIDE_HEIGHT = 300;

/** Photo-only home banner. Renders nothing when there are no photos (DF P0-6/7). */
export function PhotoBanner({ photos, onOpen, label }: { photos: readonly BannerPhoto[]; onOpen: (productId: string) => void; label: string }) {
  const { width } = useWindowDimensions();
  const slideWidth = Math.min(width, CONTENT_MAX_WIDTH) - space.lg * 2;
  const [index, setIndex] = useState(0);
  if (photos.length === 0) return null;

  const onEnd = (e: NativeSyntheticEvent<NativeScrollEvent>) => {
    setIndex(Math.round(e.nativeEvent.contentOffset.x / slideWidth));
  };

  return (
    <View style={[styles.wrap, { width: slideWidth }]}>
      <ScrollView horizontal pagingEnabled showsHorizontalScrollIndicator={false} onMomentumScrollEnd={onEnd} style={{ width: slideWidth }}>
        {photos.map((b) => (
          <Pressable key={b.productId} onPress={() => onOpen(b.productId)} accessibilityRole="button" accessibilityLabel={label} style={[styles.slide, { width: slideWidth }]}>
            <Image source={b.uri} style={StyleSheet.absoluteFill} contentFit="cover" transition={250} accessible={false} />
          </Pressable>
        ))}
      </ScrollView>
      <View style={styles.count} pointerEvents="none">
        <Txt variant="caption" tone={color.light.bg}>{`${Math.min(index + 1, photos.length)} / ${photos.length}`}</Txt>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { borderRadius: radius.md, overflow: "hidden" },
  slide: { height: SLIDE_HEIGHT, backgroundColor: color.line },
  count: {
    position: "absolute",
    end: space.md,
    bottom: space.md,
    paddingHorizontal: space.sm,
    paddingVertical: 2,
    borderRadius: radius.pill,
    backgroundColor: "rgba(0,0,0,0.45)",
  },
});
