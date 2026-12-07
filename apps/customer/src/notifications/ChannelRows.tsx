import { Txt, color } from "@kovil/ui";
import { StyleSheet, Switch, View } from "react-native";
import type { NotifyChannels } from "../api/commerceTypes";
import { useT } from "../i18n";
import { CHANNELS, toggleChannel } from "./prefs";

/** One switch per channel. Disabled channels stay visible so the user sees what is off and why. */
export function ChannelRows({ channels, disabled, onChange }: {
  channels: NotifyChannels; disabled?: boolean; onChange: (next: NotifyChannels) => void;
}) {
  const { t } = useT();
  return (
    <View style={styles.col}>
      {CHANNELS.map((ch) => {
        const label = t(`notify.channel.${ch}`);
        return (
          <View key={ch} style={styles.row}>
            <Txt style={styles.grow} faint={disabled}>{label}</Txt>
            <Switch
              value={!!channels[ch]}
              disabled={disabled}
              onValueChange={(on) => onChange(toggleChannel(channels, ch, on))}
              accessibilityLabel={label}
              trackColor={{ false: color.glass, true: color.saffron }}
              thumbColor={color.text}
            />
          </View>
        );
      })}
    </View>
  );
}

const styles = StyleSheet.create({
  col: { gap: 4 },
  row: { flexDirection: "row", alignItems: "center", minHeight: 44 },
  grow: { flex: 1 },
});
