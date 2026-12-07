import { ActivityIndicator, View } from "react-native";
import { Button } from "./Button";
import { Glass } from "./Glass";
import { Skeleton } from "./Skeleton";
import { GlassIcon } from "./icons/GlassIcon";
import type { IconName } from "./icons/paths";
import { Txt } from "./Txt";
import { color, radius, space } from "./tokens";

export function Loading() {
  return <View style={{ padding: space.xxl, alignItems: "center" }}><ActivityIndicator color={color.brand.text} size="large" /></View>;
}

/** Premium list placeholder: glass rows shaped like a list item (thumb, two lines, price). */
export function ListSkeleton({ rows = 4 }: { rows?: number }) {
  return (
    <View style={{ gap: space.md }} accessibilityElementsHidden importantForAccessibility="no-hide-descendants">
      {Array.from({ length: rows }, (_, i) => (
        <Glass key={i} radius={radius.lg} style={{ flexDirection: "row", alignItems: "center", gap: space.md, padding: space.md }}>
          <Skeleton width={56} height={56} borderRadius={radius.md} />
          <View style={{ flex: 1, gap: space.xs }}>
            <Skeleton width="70%" height={14} />
            <Skeleton width="40%" height={12} />
          </View>
          <Skeleton width={48} height={14} />
        </Glass>
      ))}
    </View>
  );
}

export function Empty({ text, icon = "bag" }: { text: string; icon?: IconName }) {
  return (
    <Glass style={{ padding: space.xxl, alignItems: "center", gap: space.md }}>
      <GlassIcon name={icon} tier="tile" size={64} tint={color.trust.bg} />
      <Txt dim style={{ textAlign: "center" }}>{text}</Txt>
    </Glass>
  );
}

export function Failed({ text, retryLabel, onRetry }: { text: string; retryLabel: string; onRetry: () => void }) {
  return (
    <Glass style={{ padding: space.xl, alignItems: "center", gap: space.md }}>
      <Txt dim style={{ textAlign: "center" }}>{text}</Txt>
      <Button label={retryLabel} kind="glass" icon="refresh" onPress={onRetry} />
    </Glass>
  );
}
