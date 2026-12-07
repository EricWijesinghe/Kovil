import { ActivityIndicator, View } from "react-native";
import { Button } from "./Button";
import { Glass } from "./Glass";
import { GlassIcon } from "./icons/GlassIcon";
import type { IconName } from "./icons/paths";
import { Txt } from "./Txt";
import { color, space } from "./tokens";

export function Loading() {
  return <View style={{ padding: space.xxl, alignItems: "center" }}><ActivityIndicator color={color.brand.text} size="large" /></View>;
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
