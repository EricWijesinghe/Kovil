import { Pressable, StyleSheet, Text, View } from "react-native";
import { color, space } from "../tokens";
import { tap } from "../haptics";
import { Icon } from "./Icon";
import type { IconName } from "./paths";

/** Structural subset of react-navigation's tab bar props. */
export interface LiquidTabBarProps {
  readonly state: { index: number; routes: { key: string; name: string }[] };
  readonly descriptors: Record<string, { options: { title?: string; tabBarBadge?: number | string } }>;
  readonly navigation: { navigate: (name: string) => void; emit: (e: { type: "tabPress"; target: string; canPreventDefault: true }) => { defaultPrevented: boolean } };
  readonly icons: Readonly<Record<string, IconName>>;
}

/**
 * Flat bottom tab bar (P3): white, 1px top hairline, no capsule, shadow or gloss. Active tab is black and bold,
 * inactive is gray, with no motion beyond the colour change. Name kept for call-site stability.
 * shortcut: no drag-to-switch; add back only with a perf reason.
 */
export function LiquidTabBar({ state, descriptors, navigation, icons }: LiquidTabBarProps) {
  const select = (i: number) => {
    const route = state.routes[i];
    if (!route || i === state.index) return;
    const e = navigation.emit({ type: "tabPress", target: route.key, canPreventDefault: true });
    if (!e.defaultPrevented) {
      tap("light");
      navigation.navigate(route.name);
    }
  };

  return (
    <View style={styles.bar}>
      {state.routes.map((r, i) => {
        const on = state.index === i;
        const { title, tabBarBadge } = descriptors[r.key]?.options ?? {};
        const label = title ?? r.name;
        const tone = on ? color.text : color.textFaint;
        return (
          <Pressable key={r.key} onPress={() => select(i)} accessibilityRole="tab" accessibilityState={{ selected: on }} accessibilityLabel={label} style={styles.item}>
            <Icon name={icons[r.name] ?? "home"} size={24} color={tone} filled={on} />
            <Text style={[styles.label, { color: tone, fontWeight: on ? "700" : "400" }]} numberOfLines={1}>{label}</Text>
            {tabBarBadge ? <View style={styles.dot}><Text style={styles.count}>{String(tabBarBadge)}</Text></View> : null}
          </Pressable>
        );
      })}
    </View>
  );
}

const styles = StyleSheet.create({
  bar: {
    flexDirection: "row",
    paddingTop: space.sm,
    paddingBottom: space.xl,
    backgroundColor: color.light.bg,
    borderTopWidth: StyleSheet.hairlineWidth,
    borderTopColor: color.line,
  },
  item: { flex: 1, alignItems: "center", justifyContent: "center", minHeight: 44, gap: 2 },
  label: { fontSize: 11 },
  dot: { position: "absolute", top: 0, end: "30%", minWidth: 16, height: 16, borderRadius: 8, backgroundColor: color.brand.bg, alignItems: "center", justifyContent: "center", paddingHorizontal: 4 },
  count: { fontSize: 10, fontWeight: "700", color: color.brand.onBg },
});
