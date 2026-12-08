import { useEffect, useState } from "react";
import { Pressable, StyleSheet, Text, View, type LayoutChangeEvent } from "react-native";
import { Gesture, GestureDetector } from "react-native-gesture-handler";
import Animated, { runOnJS, useAnimatedStyle, useReducedMotion, useSharedValue, withSequence, withSpring, withTiming } from "react-native-reanimated";
import { color } from "../tokens";
import { tap } from "../haptics";
import { Icon } from "./Icon";
import { clampIndex, rubberBand, snapIndex } from "./tab-drag";
import type { IconName } from "./paths";

/** Structural subset of react-navigation's tab bar props (the same shape GlassTabBar takes). */
export interface LiquidTabBarProps {
  readonly state: { index: number; routes: { key: string; name: string }[] };
  readonly descriptors: Record<string, { options: { title?: string; tabBarBadge?: number | string } }>;
  readonly navigation: { navigate: (name: string) => void; emit: (e: { type: "tabPress"; target: string; canPreventDefault: true }) => { defaultPrevented: boolean } };
  readonly icons: Readonly<Record<string, IconName>>;
}

const BAR_HEIGHT = 64;
const OVERHANG = 10;
const PAD = 6;
const SPRING = { stiffness: 260, damping: 18, mass: 0.9 } as const; // watery overshoot (rev.5)
const BLUE = color.trust.bg;
/** Seconds of fling velocity projected forward before snapping (drag release). */
const PROJECTION_S = 0.18;

/**
 * Liquid-glass tab bar. The raised capsule (taller than the bar) springs to the active tab, stretches toward
 * the destination mid-flight, and can be dragged: it follows the finger, rubber-bands past the ends, and on
 * release snaps to the tab the fling projects onto. Reduced motion: instant move with a 120 ms fade.
 */
export function LiquidTabBar({ state, descriptors, navigation, icons }: LiquidTabBarProps) {
  const reduced = useReducedMotion();
  const [barWidth, setBarWidth] = useState(0);
  const count = Math.max(1, state.routes.length);
  const tabW = Math.max(0, (barWidth - PAD * 2) / count);
  const maxX = (count - 1) * tabW;
  const x = useSharedValue(state.index * tabW);
  const stretch = useSharedValue(1);
  const sink = useSharedValue(1);
  const dragging = useSharedValue(false);
  const dragStart = useSharedValue(0);

  useEffect(() => {
    if (dragging.value) return;
    const target = state.index * tabW;
    if (reduced) {
      x.value = withTiming(target, { duration: 120 });
      return;
    }
    x.value = withSpring(target, SPRING);
    stretch.value = withSequence(withTiming(1.15, { duration: 120 }), withSpring(1, { damping: 14, stiffness: 240 }));
    sink.value = withSequence(withTiming(0.92, { duration: 120 }), withSpring(1, { damping: 12, stiffness: 260 }));
  }, [state.index, tabW, reduced, x, stretch, sink, dragging]);

  const select = (i: number) => {
    const route = state.routes[i];
    if (!route || i === state.index) return;
    const e = navigation.emit({ type: "tabPress", target: route.key, canPreventDefault: true });
    if (!e.defaultPrevented) {
      tap("light");
      navigation.navigate(route.name);
    }
  };

  const pan = Gesture.Pan()
    .enabled(!reduced && tabW > 0)
    .onBegin(() => {
      dragging.value = true;
      dragStart.value = x.value;
    })
    .onUpdate((ev) => {
      const raw = dragStart.value + ev.translationX;
      x.value = raw < 0 ? -rubberBand(-raw, maxX) : raw > maxX ? maxX + rubberBand(raw - maxX, maxX) : raw;
      stretch.value = 1 + Math.min(Math.abs(ev.velocityX) / 9000, 0.15);
    })
    .onEnd((ev) => {
      const index = snapIndex(x.value, ev.velocityX, tabW, PROJECTION_S, count);
      dragging.value = false;
      x.value = withSpring(index * tabW, SPRING);
      stretch.value = withSpring(1, { damping: 14, stiffness: 240 });
      runOnJS(select)(index);
    });

  const indicator = useAnimatedStyle(() => ({
    width: tabW,
    transform: [{ translateX: x.value }, { scaleX: stretch.value }, { scaleY: sink.value }],
  }));

  return (
    <View style={styles.wrap} pointerEvents="box-none">
      <GestureDetector gesture={pan}>
        <View style={styles.bar} onLayout={(e: LayoutChangeEvent) => setBarWidth(e.nativeEvent.layout.width)}>
          {tabW > 0 ? (
            // eslint-disable-next-line no-restricted-syntax -- measured physical x offset of the indicator
            <Animated.View pointerEvents="none" style={[styles.capsule, { left: PAD }, indicator]}>
              <View style={styles.capsuleHighlight} />
            </Animated.View>
          ) : null}
          {state.routes.map((r, i) => {
            const on = state.index === i;
            const { title, tabBarBadge } = descriptors[r.key]?.options ?? {};
            const label = title ?? r.name;
            return (
              <Pressable key={r.key} onPress={() => select(clampIndex(i, count))} accessibilityRole="tab" accessibilityState={{ selected: on }} accessibilityLabel={label} style={styles.item}>
                <View style={on ? styles.lift : undefined}>
                  <Icon name={icons[r.name] ?? "home"} size={24} color={on ? BLUE : color.textDim} filled={on} />
                </View>
                <Text style={[styles.label, { color: on ? BLUE : color.textDim }]} numberOfLines={1}>{label}</Text>
                {tabBarBadge ? <Badge value={tabBarBadge} /> : null}
              </Pressable>
            );
          })}
        </View>
      </GestureDetector>
    </View>
  );
}

/** Count badge that springs when its value changes (the bag count). */
function Badge({ value }: { value: number | string }) {
  const reduced = useReducedMotion();
  const pop = useSharedValue(1);
  useEffect(() => {
    if (!reduced) pop.value = withSequence(withSpring(1.35, { damping: 8, stiffness: 300 }), withSpring(1, SPRING));
  }, [value, reduced, pop]);
  const style = useAnimatedStyle(() => ({ transform: [{ scale: pop.value }] }));
  return (
    <Animated.View style={[styles.badge, style]}>
      <Text style={styles.badgeText}>{String(value)}</Text>
    </Animated.View>
  );
}

const styles = StyleSheet.create({
  wrap: { position: "absolute", start: 16, end: 16, bottom: 24, alignItems: "center" },
  bar: {
    flexDirection: "row",
    height: BAR_HEIGHT,
    width: "100%",
    maxWidth: 480,
    borderRadius: BAR_HEIGHT / 2,
    padding: PAD,
    backgroundColor: "#E9ECF2",
    shadowColor: "#1D1D1F",
    shadowOpacity: 0.12,
    shadowRadius: 24,
    shadowOffset: { width: 0, height: 10 },
    borderTopWidth: 1,
    borderTopColor: "rgba(255,255,255,0.9)",
  },
  capsule: {
    position: "absolute",
    top: -OVERHANG,
    bottom: -OVERHANG,
    borderRadius: (BAR_HEIGHT + OVERHANG * 2) / 2,
    backgroundColor: "rgba(255,255,255,0.42)",
    borderWidth: 1.5,
    borderColor: "rgba(255,255,255,0.95)",
    shadowColor: BLUE,
    shadowOpacity: 0.22,
    shadowRadius: 14,
    shadowOffset: { width: 0, height: 6 },
    overflow: "hidden",
  },
  capsuleHighlight: { position: "absolute", top: 0, start: 8, end: 8, height: 10, borderRadius: 8, backgroundColor: "rgba(255,255,255,0.7)" },
  item: { flex: 1, alignItems: "center", justifyContent: "center", minHeight: 44, gap: 1 },
  lift: { transform: [{ translateY: -1.5 }] },
  label: { fontSize: 11, fontWeight: "600" },
  badge: { position: "absolute", top: 2, end: "28%", minWidth: 18, height: 18, borderRadius: 9, backgroundColor: color.teal, alignItems: "center", justifyContent: "center", paddingHorizontal: 4 },
  badgeText: { fontSize: 10, fontWeight: "800", color: color.ink },
});
