import { Txt, color } from "@kovil/ui";
import { StyleSheet, Switch, View } from "react-native";

/** One on/off switch for a notice topic (Chat, Community). Track is ink, pink stays reserved for offers. */
export function TopicSwitch({ label, value, disabled, onChange }: {
  label: string; value: boolean; disabled?: boolean; onChange: (on: boolean) => void;
}) {
  return (
    <View style={styles.row}>
      <Txt style={styles.grow} faint={disabled}>{label}</Txt>
      <Switch
        value={value}
        disabled={disabled}
        onValueChange={onChange}
        accessibilityLabel={label}
        trackColor={{ false: color.light.bg, true: color.ink }}
        thumbColor={color.text}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", alignItems: "center", minHeight: 44 },
  grow: { flex: 1 },
});
