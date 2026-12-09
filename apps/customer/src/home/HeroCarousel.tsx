import { Txt, space } from "@kovil/ui";
import { Image } from "expo-image";
import { useState } from "react";
import {
  ScrollView,
  StyleSheet,
  View,
  useWindowDimensions,
  type NativeScrollEvent,
  type NativeSyntheticEvent,
} from "react-native";
import { bannerIndicator, type HomeBanner } from "./banners";
import { CONTENT_MAX_WIDTH } from "./layout";

const BANNER_RATIO = 16 / 9;
const BANNER_RADIUS = 6;

/** Paging photo banner with a "1 / N" counter. Renders nothing without banner photos. */
export function HeroCarousel({ banners }: { banners: readonly HomeBanner[] }) {
  const { width } = useWindowDimensions();
  const slideWidth = Math.min(width, CONTENT_MAX_WIDTH) - space.lg * 2;
  const [index, setIndex] = useState(0);
  if (banners.length === 0) return null;

  const onEnd = (e: NativeSyntheticEvent<NativeScrollEvent>) => {
    setIndex(Math.round(e.nativeEvent.contentOffset.x / slideWidth));
  };

  return (
    <View style={styles.wrap}>
      <ScrollView
        horizontal
        pagingEnabled
        showsHorizontalScrollIndicator={false}
        onMomentumScrollEnd={onEnd}
        style={{ width: slideWidth }}
      >
        {banners.map((b) => (
          <Image
            key={b.id}
            source={b.uri}
            style={[styles.slide, { width: slideWidth }]}
            contentFit="cover"
            transition={250}
          />
        ))}
      </ScrollView>
      <View style={styles.counter}>
        <Txt variant="caption">{bannerIndicator(index, banners.length)}</Txt>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { gap: space.sm },
  slide: { aspectRatio: BANNER_RATIO, borderRadius: BANNER_RADIUS, overflow: "hidden" },
  counter: { alignSelf: "flex-end" },
});
