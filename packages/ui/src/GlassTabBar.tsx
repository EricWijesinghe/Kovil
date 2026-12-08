import { Ionicons } from "@expo/vector-icons";
import { StyleSheet, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { Glass } from "./Glass";
import { Press } from "./Press";
import { Txt } from "./Txt";
import { color, radius, space } from "./tokens";

type Icon = keyof typeof Ionicons.glyphMap;

/** Minimal structural type of the props react-navigation passes to a custom tab bar. */
export interface TabBarLike {
  state: { index: number; routes: { key: string; name: string }[] };
  descriptors: Record<string, { options: { title?: string; tabBarBadge?: number | string } }>;
  navigation: { navigate: (name: string) => void; emit: (e: { type: "tabPress"; target: string; canPreventDefault: true }) => { defaultPrevented: boolean } };
}

/** Floating liquid-glass tab bar. icons maps route name -> Ionicons glyph. */
export function GlassTabBar({ state, descriptors, navigation, icons }: TabBarLike & { icons: Record<string, Icon> }) {
  const insets = useSafeAreaInsets();
  return (
    <View style={[styles.wrap, { bottom: Math.max(insets.bottom, space.md) }]} pointerEvents="box-none">
      <Glass radius={radius.pill} strong interactive style={styles.bar}>
        {state.routes.map((r, i) => {
          const on = state.index === i;
          const { title, tabBarBadge } = descriptors[r.key]?.options ?? {};
          const press = () => {
            const e = navigation.emit({ type: "tabPress", target: r.key, canPreventDefault: true });
            if (!on && !e.defaultPrevented) navigation.navigate(r.name);
          };
          return (
            <Press key={r.key} onPress={press} accessibilityRole="tab" accessibilityState={{ selected: on }} accessibilityLabel={title ?? r.name} style={styles.item}>
              <View style={[styles.pill, on && styles.pillOn]}>
                <Ionicons name={icons[r.name] ?? "ellipse"} size={22} color={on ? color.brand.text : color.textDim} />
                {tabBarBadge ? <View style={styles.dot}><Txt variant="caption" tone={color.sparkle.onBg} style={{ fontSize: 10, fontWeight: "800" }}>{tabBarBadge}</Txt></View> : null}
              </View>
              <Txt variant="caption" tone={on ? color.text : color.textFaint} style={{ fontSize: 11 }}>{title ?? r.name}</Txt>
            </Press>
          );
        })}
      </Glass>
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { position: "absolute", left: space.lg, right: space.lg, alignItems: "center" },
  bar: { flexDirection: "row", paddingVertical: space.sm, paddingHorizontal: space.sm, maxWidth: 480, width: "100%" },
  item: { flex: 1, alignItems: "center", gap: 2 },
  pill: { paddingHorizontal: space.lg, paddingVertical: space.xs + 2, borderRadius: radius.pill },
  pillOn: { backgroundColor: color.sky.pill },
  dot: { position: "absolute", right: 6, top: 0, backgroundColor: color.sparkle.bg, borderRadius: 9, minWidth: 18, height: 18, alignItems: "center", justifyContent: "center", paddingHorizontal: 4 },
});
