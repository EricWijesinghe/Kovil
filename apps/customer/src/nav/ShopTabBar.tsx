import { color, Icon, tap } from "@kovil/ui";
import { Pressable, StyleSheet, Text, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { useT } from "../i18n";
import { tabItems } from "./shopTabs";

export interface ShopTabBarProps {
  readonly state: { index: number; routes: { key: string; name: string }[] };
  readonly navigation: {
    navigate: (name: string) => void;
    emit: (e: { type: "tabPress"; target: string; canPreventDefault: true }) => { defaultPrevented: boolean };
  };
  /** Shows the pink unread dot on the chat tab. */
  readonly chatUnread: boolean;
}

const ICON_SIZE = 24;
const DOT_SIZE = 8;

/** Flat white bottom bar with a 1px top rule. Plain Pressables: no gesture layer, so taps land on web and native. */
export function ShopTabBar({ state, navigation, chatUnread }: ShopTabBarProps) {
  const { t } = useT();
  const insets = useSafeAreaInsets();
  const focusedKey = state.routes[state.index]?.key;
  const select = (name: string, key: string) => {
    const e = navigation.emit({ type: "tabPress", target: key, canPreventDefault: true });
    if (!e.defaultPrevented) {
      tap("light");
      navigation.navigate(name);
    }
  };
  return (
    <View style={[styles.bar, { paddingBottom: insets.bottom }]}>
      {tabItems(state.routes).map(({ tab, route }) => {
        const on = route.key === focusedKey;
        const tone = on ? color.text : color.textDim;
        const label = t(tab.labelKey);
        return (
          <Pressable
            key={route.key}
            onPress={() => select(route.name, route.key)}
            accessibilityRole="tab"
            accessibilityState={{ selected: on }}
            accessibilityLabel={label}
            style={styles.item}
          >
            <View>
              <Icon name={tab.icon} size={ICON_SIZE} color={tone} filled={on} />
              {tab.name === "chat" && chatUnread ? (
                <View style={styles.dot} accessibilityElementsHidden importantForAccessibility="no" />
              ) : null}
            </View>
            <Text style={[styles.label, { color: tone, fontWeight: on ? "700" : "400" }]} numberOfLines={1}>
              {label}
            </Text>
          </Pressable>
        );
      })}
    </View>
  );
}

const styles = StyleSheet.create({
  bar: {
    flexDirection: "row",
    backgroundColor: color.light.bg,
    borderTopWidth: 1,
    borderTopColor: color.solidGlassBorder,
  },
  item: {
    flex: 1,
    minHeight: 56,
    alignItems: "center",
    justifyContent: "center",
    paddingVertical: 6,
    gap: 2,
  },
  label: { fontSize: 11, lineHeight: 14 },
  dot: {
    position: "absolute",
    top: 0,
    end: -3,
    width: DOT_SIZE,
    height: DOT_SIZE,
    borderRadius: DOT_SIZE / 2,
    backgroundColor: color.brand.bg,
  },
});
