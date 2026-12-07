import { ActivityIndicator, View } from "react-native";
import { Button } from "./Button";
import { Glass } from "./Glass";
import { Txt } from "./Txt";
import { color, space } from "./tokens";

export function Loading() {
  return <View style={{ padding: space.xxl, alignItems: "center" }}><ActivityIndicator color={color.brand.text} size="large" /></View>;
}

export function Empty({ text, emoji = "🌿" }: { text: string; emoji?: string }) {
  return (
    <Glass style={{ padding: space.xxl, alignItems: "center", gap: space.md }}>
      <Txt style={{ fontSize: 44 }}>{emoji}</Txt>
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
