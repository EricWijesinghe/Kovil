import { useEffect, useState } from "react";
import { Pressable, StyleSheet, Text, View, type LayoutChangeEvent } from "react-native";
import Animated, { useAnimatedStyle, useReducedMotion, useSharedValue, withSequence, withSpring, withTiming } from "react-native-reanimated";
import { color } from "../tokens";
import { tap } from "../haptics";
import { Icon } from "./Icon";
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
const SPRING = { stiffness: 290, damping: 24, mass: 0.9 } as const;
const BLUE = color.trust.bg;

/**
 * Liquid-glass tab bar. A raised clear capsule (taller than the bar) slides to the active tab on a spring,
 * stretches toward the destination mid-flight, then settles with a small overshoot. Active icon fills and
 * lifts; labels crossfade colour. Reduced motion: instant move with a 120 ms fade, no stretch.
 */
export function LiquidTabBar({ state, descriptors, navigation, icons }: LiquidTabBarProps) {
  const reduced = useReducedMotion();
  const [barWidth, setBarWidth] = useState(0);
  const tabW = Math.max(0, (barWidth - PAD * 2) / Math.max(1, state.routes.length));
  const x = useSharedValue(state.index * tabW);
  const stretch = useSharedValue(1);
  const sink = useSharedValue(1);

  useEffect(() => {
    const target = state.index * tabW;
    if (reduced) {
      x.value = withTiming(target, { duration: 120 });
      return;
    }
    x.value = withSpring(target, SPRING);
    stretch.value = withSequence(withTiming(1.15, { duration: 120 }), withSpring(1, { damping: 14, stiffness: 240 }));
    sink.value = withSequence(withTiming(0.92, { duration: 120 }), withSpring(1, { damping: 12, stiffness: 260 }));
  }, [state.index, tabW, reduced, x, stretch, sink]);

  const indicator = useAnimatedStyle(() => ({
    width: tabW,
    transform: [{ translateX: x.value }, { scaleX: stretch.value }, { scaleY: sink.value }],
  }));

  return (
    <View style={styles.wrap} pointerEvents="box-none">
      <View style={styles.bar} onLayout={(e: LayoutChangeEvent) => setBarWidth(e.nativeEvent.layout.width)}>
        {tabW > 0 ? (
          <Animated.View pointerEvents="none" style={[styles.capsule, { left: PAD }, indicator]}>
            <View style={styles.capsuleHighlight} />
          </Animated.View>
        ) : null}
        {state.routes.map((r, i) => {
          const on = state.index === i;
          const { title, tabBarBadge } = descriptors[r.key]?.options ?? {};
          const label = title ?? r.name;
          const press = () => {
            const e = navigation.emit({ type: "tabPress", target: r.key, canPreventDefault: true });
            if (!on && !e.defaultPrevented) {
              tap("light");
              navigation.navigate(r.name);
            }
          };
          return (
            <Pressable key={r.key} onPress={press} accessibilityRole="tab" accessibilityState={{ selected: on }} accessibilityLabel={label} style={styles.item}>
              <View style={on ? styles.lift : undefined}>
                <Icon name={icons[r.name] ?? "home"} size={24} color={on ? BLUE : color.textDim} filled={on} />
              </View>
              <Text style={[styles.label, { color: on ? BLUE : color.textDim }]} numberOfLines={1}>{label}</Text>
              {tabBarBadge ? <Badge value={tabBarBadge} /> : null}
            </Pressable>
          );
        })}
      </View>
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
  wrap: { position: "absolute", left: 16, right: 16, bottom: 24, alignItems: "center" },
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
  capsuleHighlight: { position: "absolute", top: 0, left: 8, right: 8, height: 10, borderRadius: 8, backgroundColor: "rgba(255,255,255,0.7)" },
  item: { flex: 1, alignItems: "center", justifyContent: "center", minHeight: 44, gap: 1 },
  lift: { transform: [{ translateY: -1.5 }] },
  label: { fontSize: 11, fontWeight: "600" },
  badge: { position: "absolute", top: 2, right: "28%", minWidth: 18, height: 18, borderRadius: 9, backgroundColor: color.teal, alignItems: "center", justifyContent: "center", paddingHorizontal: 4 },
  badgeText: { fontSize: 10, fontWeight: "800", color: color.ink },
});
