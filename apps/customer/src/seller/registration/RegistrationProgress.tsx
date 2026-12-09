import { Press, Txt, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";
import { canJumpTo } from "./registrationNav";
import type { RegStep } from "./registrationSteps";

/** Progress nav: completed steps are tappable, future steps are not. */
export function RegistrationProgress({ steps, current, onJump }: { steps: readonly RegStep[]; current: number; onJump: (index: number) => void }) {
  const { t } = useT();
  return (
    <View style={styles.row} accessibilityRole="tablist">
      {steps.map((s, i) => {
        const active = i === current;
        const jumpable = canJumpTo(i, current, steps.length);
        return (
          <Press key={s.id} accessibilityRole="tab" accessibilityState={{ selected: active, disabled: !jumpable }} disabled={!jumpable}
            accessibilityLabel={t(s.labelKey)} onPress={jumpable ? () => onJump(i) : undefined} style={styles.step}>
            <Txt variant={active ? "bodyLg" : "caption"} dim={!active}>{`${i + 1}. ${t(s.labelKey)}`}</Txt>
          </Press>
        );
      })}
    </View>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.md },
  step: { paddingVertical: space.xs },
});
