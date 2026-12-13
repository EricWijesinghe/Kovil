import { Ionicons } from "@expo/vector-icons";
import { color, radius, space, Txt } from "@kovil/ui";
import { router } from "expo-router";
import type { ReactNode } from "react";
import { ActivityIndicator, Pressable, StyleSheet, View, type StyleProp, type ViewStyle } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { BrandLogo } from "../config/BrandLogo";
import { useT } from "../i18n";
import { admin } from "./palette";

/** Dark top bar (the prototype's admin sidebar colour) with the locked logo and the red ADMIN chip. */
export function AppBar({ title, back }: { title?: string; back?: boolean }) {
  const insets = useSafeAreaInsets();
  const { t } = useT();
  return (
    <View style={[styles.bar, { paddingTop: insets.top + space.sm }]}>
      <View style={styles.barRow}>
        {back ? (
          <Pressable
            accessibilityRole="button"
            accessibilityLabel={t("c.close")}
            hitSlop={12}
            onPress={() => router.back()}
          >
            <Ionicons name="chevron-back" size={24} color={admin.barText} />
          </Pressable>
        ) : (
          <BrandLogo variant="inverse" width={72} />
        )}
        <View style={styles.chip}>
          <Txt variant="caption" tone={admin.barText} style={styles.chipText}>
            {t("app.adminChip")}
          </Txt>
        </View>
      </View>
      {title ? (
        <Txt variant="headline" tone={admin.barText} accessibilityRole="header">
          {title}
        </Txt>
      ) : null}
    </View>
  );
}

export function Panel({ children, style }: { children: ReactNode; style?: StyleProp<ViewStyle> }) {
  return <View style={[styles.panel, style]}>{children}</View>;
}

export function SectionTitle({ children }: { children: string }) {
  return (
    <Txt variant="title" style={{ marginTop: space.md }}>
      {children}
    </Txt>
  );
}

/** Prototype `.st` status: coloured dot plus label. */
export function Status({
  label,
  tone = "dark",
}: {
  label: string;
  tone?: "dark" | "green" | "amber" | "gray" | "blue" | "red";
}) {
  const dot = {
    dark: color.text,
    green: admin.green,
    amber: color.amber,
    gray: admin.grayDot,
    blue: admin.blue,
    red: admin.red,
  }[tone];
  return (
    <View style={styles.status}>
      <View style={[styles.dot, { backgroundColor: dot }]} />
      <Txt variant="caption" dim={tone === "gray"} style={{ fontWeight: "600" }}>
        {label}
      </Txt>
    </View>
  );
}

export type ButtonKind = "k" | "o" | "red" | "redO";

/** Prototype PC buttons: k = pink fill, o = white outline, red = destructive fill, redO = destructive outline. */
export function AButton({
  label,
  onPress,
  kind = "k",
  busy,
  disabled,
  small,
  testID,
}: {
  label: string;
  onPress: () => void;
  kind?: ButtonKind;
  busy?: boolean | undefined;
  disabled?: boolean | undefined;
  small?: boolean;
  testID?: string | undefined;
}) {
  const off = !!(disabled || busy);
  const s = {
    k: { bg: color.brand.bg, fg: color.brand.onBg, border: color.brand.bg },
    o: { bg: color.light.bg, fg: color.text, border: "#CCCCCC" },
    red: { bg: admin.red, fg: "#FFFFFF", border: admin.red },
    redO: { bg: color.light.bg, fg: admin.red, border: admin.redBorder },
  }[kind];
  return (
    <Pressable
      testID={testID}
      accessibilityRole="button"
      accessibilityLabel={label}
      accessibilityState={{ disabled: off, busy: !!busy }}
      disabled={off}
      onPress={onPress}
      style={({ pressed }) => [
        styles.btn,
        small ? styles.btnSmall : null,
        { backgroundColor: s.bg, borderColor: s.border, opacity: off ? 0.5 : pressed ? 0.8 : 1 },
      ]}
    >
      {busy ? (
        <ActivityIndicator color={s.fg} />
      ) : (
        <Txt variant={small ? "caption" : "bodyLg"} tone={s.fg} style={{ fontWeight: "700" }}>
          {label}
        </Txt>
      )}
    </Pressable>
  );
}

/** Pressable list row: title, optional sub lines and a trailing element. */
export function Row({
  title,
  sub,
  trailing,
  onPress,
  testID,
}: {
  title: string;
  sub?: (string | null | undefined)[];
  trailing?: ReactNode;
  onPress?: (() => void) | undefined;
  testID?: string | undefined;
}) {
  const body = (
    <View style={styles.row}>
      <View style={{ flex: 1, gap: 2 }}>
        <Txt variant="bodyLg" numberOfLines={2}>
          {title}
        </Txt>
        {(sub ?? [])
          .filter((s): s is string => !!s)
          .map((s, i) => (
            <Txt key={i} variant="caption" dim numberOfLines={2}>
              {s}
            </Txt>
          ))}
      </View>
      {trailing}
      {onPress ? <Ionicons name="chevron-forward" size={18} color={color.textFaint} /> : null}
    </View>
  );
  return onPress ? (
    <Pressable
      testID={testID}
      accessibilityRole="button"
      onPress={onPress}
      style={({ pressed }) => (pressed ? { backgroundColor: admin.paper } : null)}
    >
      {body}
    </Pressable>
  ) : (
    body
  );
}

/** Prototype `ptabs`: underlined segment tabs with optional pink counts. */
export function Tabs<K extends string>({
  tabs,
  value,
  onChange,
}: {
  tabs: { key: K; label: string; count?: number | undefined }[];
  value: K;
  onChange: (k: K) => void;
}) {
  return (
    <View style={styles.tabs} accessibilityRole="tablist">
      {tabs.map((tab) => {
        const on = tab.key === value;
        return (
          <Pressable
            key={tab.key}
            accessibilityRole="tab"
            accessibilityState={{ selected: on }}
            onPress={() => onChange(tab.key)}
            style={[styles.tab, on ? styles.tabOn : null]}
          >
            <Txt variant="body" dim={!on} style={{ fontWeight: on ? "700" : "400" }}>
              {tab.label}
            </Txt>
            {tab.count ? (
              <View style={styles.count}>
                <Txt variant="caption" tone="#FFFFFF" style={{ fontWeight: "800", fontSize: 11 }}>
                  {tab.count}
                </Txt>
              </View>
            ) : null}
          </Pressable>
        );
      })}
    </View>
  );
}

/** Amber or red notice box (prototype `.pwarn`). */
export function Warn({ text, tone = "amber" }: { text: string; tone?: "amber" | "red" }) {
  return (
    <View style={[styles.warn, { backgroundColor: tone === "red" ? admin.redWash : admin.amberWash }]}>
      <Ionicons name="warning-outline" size={18} color={tone === "red" ? admin.red : admin.amberFigure} />
      <Txt variant="caption" style={{ flex: 1 }}>
        {text}
      </Txt>
    </View>
  );
}

export function Divider() {
  return <View style={styles.divider} />;
}

const styles = StyleSheet.create({
  bar: { backgroundColor: admin.bar, paddingHorizontal: space.lg, paddingBottom: space.md, gap: space.sm },
  barRow: { flexDirection: "row", alignItems: "center", justifyContent: "space-between", minHeight: 32 },
  chip: { backgroundColor: admin.chip, borderRadius: radius.sm, paddingHorizontal: 7, paddingVertical: 2 },
  chipText: { fontWeight: "800", fontSize: 11 },
  panel: {
    backgroundColor: color.light.bg,
    borderWidth: 1,
    borderColor: color.line,
    borderRadius: radius.xl,
    padding: space.lg,
    gap: space.sm,
  },
  status: { flexDirection: "row", alignItems: "center", gap: 5 },
  dot: { width: 7, height: 7, borderRadius: 4 },
  btn: {
    minHeight: 48,
    borderRadius: radius.lg,
    borderWidth: 1,
    alignItems: "center",
    justifyContent: "center",
    paddingHorizontal: space.lg,
  },
  btnSmall: { minHeight: 36, paddingHorizontal: space.md },
  row: {
    flexDirection: "row",
    alignItems: "center",
    gap: space.md,
    paddingVertical: space.md,
    paddingHorizontal: space.lg,
    borderBottomWidth: 1,
    borderBottomColor: color.line,
    backgroundColor: color.light.bg,
  },
  tabs: {
    flexDirection: "row",
    borderBottomWidth: 1,
    borderBottomColor: color.line,
    backgroundColor: color.light.bg,
  },
  tab: {
    flex: 1,
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "center",
    gap: 6,
    paddingVertical: space.md,
    borderBottomWidth: 2,
    borderBottomColor: "transparent",
  },
  tabOn: { borderBottomColor: color.text },
  count: {
    backgroundColor: color.brand.bg,
    borderRadius: radius.pill,
    paddingHorizontal: 7,
    minWidth: 20,
    alignItems: "center",
  },
  warn: {
    flexDirection: "row",
    gap: space.sm,
    alignItems: "flex-start",
    borderRadius: radius.lg,
    padding: space.md,
  },
  divider: { height: 1, backgroundColor: color.line },
});
