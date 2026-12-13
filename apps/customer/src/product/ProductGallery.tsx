import { cardToDetail, color, space } from "@kovil/ui";
import Animated, { useReducedMotion } from "react-native-reanimated";
import { Image } from "expo-image";
import { useState } from "react";
import { FlatList, type NativeScrollEvent, type NativeSyntheticEvent, StyleSheet, View } from "react-native";
import { productHeroTag } from "../components/ProductTile";
import { useT } from "../i18n";
import { pageAt } from "./gallery";
import { MIN_ZOOM, pinchScale, settleZoom, touchDistance } from "./zoom";

/** Product photos are 3:4 portrait, full width (prototype c-product). */
const PORTRAIT = 4 / 3;
const DOT_IDLE = "rgba(255,255,255,0.6)";

interface Pinch { startDist: number; startScale: number }

/** Paged image gallery. Two-finger pinch zooms the current image; paging locks while zoomed. */
/** heroId: product id; the first image is the zoom target of the card tapped in the grid. */
export function ProductGallery({ images, width, title, heroId }: { images: readonly string[]; width: number; title: string; heroId?: string }) {
  const { t } = useT();
  const reduced = useReducedMotion() ?? false;
  const { sharedTransitionStyle } = cardToDetail(reduced);
  const [index, setIndex] = useState(0);
  const [zoom, setZoom] = useState(MIN_ZOOM);
  const [pinch, setPinch] = useState<Pinch | null>(null);
  const zoomed = zoom > MIN_ZOOM;
  const height = Math.round(width * PORTRAIT);

  const onScrollEnd = (e: NativeSyntheticEvent<NativeScrollEvent>) => {
    const next = pageAt(e.nativeEvent.contentOffset.x, width, images.length);
    if (next !== index) {
      setIndex(next);
      setZoom(MIN_ZOOM);
    }
  };

  const onTouchStart = (touches: readonly { pageX: number; pageY: number }[]) => {
    const [a, b] = touches;
    if (touches.length >= 2 && a && b) setPinch({ startDist: touchDistance(a, b), startScale: zoom });
  };

  const onTouchMove = (touches: readonly { pageX: number; pageY: number }[]) => {
    const [a, b] = touches;
    if (!pinch || touches.length < 2 || !a || !b) return;
    setZoom(pinchScale(pinch.startScale, pinch.startDist, touchDistance(a, b)));
  };

  const onTouchEnd = (remaining: number) => {
    if (remaining >= 2) return;
    setPinch(null);
    setZoom((z) => settleZoom(z));
  };

  if (images.length === 0) return <View style={[styles.media, { width, height }]} />;

  return (
    <View style={{ width, alignSelf: "center" }}>
      <FlatList
        data={images}
        keyExtractor={(uri, i) => `${i}-${uri}`}
        horizontal
        pagingEnabled
        showsHorizontalScrollIndicator={false}
        scrollEnabled={!zoomed}
        onMomentumScrollEnd={onScrollEnd}
        getItemLayout={(_, i) => ({ length: width, offset: width * i, index: i })}
        renderItem={({ item, index: i }) => (
          <Animated.View
            {...(heroId && i === 0 ? { sharedTransitionTag: productHeroTag(heroId) } : {})}
            sharedTransitionStyle={sharedTransitionStyle}
            style={[styles.media, { width, height }]}
            onTouchStart={(e) => onTouchStart(e.nativeEvent.touches)}
            onTouchMove={(e) => onTouchMove(e.nativeEvent.touches)}
            onTouchEnd={(e) => onTouchEnd(e.nativeEvent.touches.length)}
            onTouchCancel={() => onTouchEnd(0)}
            accessible
            accessibilityRole="image"
            accessibilityLabel={`${title} ${t("shop.imageOf", { index: i + 1, total: images.length })}`}
            accessibilityHint={t("shop.zoomHint")}
          >
            <Image
              source={item}
              style={[styles.image, { width, height, transform: [{ scale: i === index ? zoom : 1 }] }]}
              contentFit="cover"
              transition={300}
            />
          </Animated.View>
        )}
      />
      {images.length > 1 ? (
        <View style={styles.dots} accessibilityElementsHidden importantForAccessibility="no-hide-descendants">
          {images.map((_, i) => (
            <View key={i} style={[styles.dot, i === index && styles.dotOn]} />
          ))}
        </View>
      ) : null}
    </View>
  );
}

const styles = StyleSheet.create({
  media: { overflow: "hidden", backgroundColor: color.light.paper },
  image: {},
  dots: { position: "absolute", bottom: space.md, start: 0, end: 0, flexDirection: "row", justifyContent: "center", gap: space.xs },
  dot: { width: 6, height: 6, borderRadius: 3, backgroundColor: DOT_IDLE },
  dotOn: { backgroundColor: color.light.bg, width: 18 },
});
