import { Glass, Press, Txt, color, radius, space } from "@kovil/ui";
import { useEffect } from "react";
import { StyleSheet } from "react-native";
import Animated, { FadeInDown, FadeOut } from "react-native-reanimated";

export const TOAST_MS = 1600;

/** Short confirmation pill above the bottom bar. Calls onDone after TOAST_MS so the parent clears it. */
export function Toast({
  message,
  onDone,
  action,
}: {
  message: string | null;
  onDone: () => void;
  action?: { label: string; onPress: () => void } | undefined;
}) {
  useEffect(() => {
    if (!message) return;
    const timer = setTimeout(onDone, TOAST_MS);
    return () => clearTimeout(timer);
  }, [message, onDone]);
  if (!message) return null;
  return (
    <Animated.View entering={FadeInDown} exiting={FadeOut} style={styles.wrap} accessibilityLiveRegion="polite" pointerEvents="box-none">
      <Glass radius={radius.pill} strong style={styles.pill}>
        <Txt variant="caption">{message}</Txt>
        {action ? (
          <Press onPress={action.onPress} accessibilityRole="link" accessibilityLabel={action.label} haptic={false}>
            <Txt variant="caption" tone={color.trust.text}>{action.label}</Txt>
          </Press>
        ) : null}
      </Glass>
    </Animated.View>
  );
}

const styles = StyleSheet.create({
  wrap: { position: "absolute", start: 0, end: 0, bottom: 120, alignItems: "center" },
  pill: { flexDirection: "row", alignItems: "center", gap: space.md, paddingVertical: space.sm, paddingHorizontal: space.lg },
});
