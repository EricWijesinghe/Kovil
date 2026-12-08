import { Chip, GlassCard, Press, Screen, Txt, color, space } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { router } from "expo-router";
import { View } from "react-native";
import { useT } from "../../../src/i18n";
import { useDisplayPrefs, type SizeSystem } from "../../../src/prefs/displayPrefs";

/** Display settings kept on this device: USD hint next to KRW prices, and the size unit. */
export default function SettingsScreen() {
  const { t } = useT();
  const [prefs, update] = useDisplayPrefs();
  const sizes: SizeSystem[] = ["CM", "IN"];
  return (
    <Screen>
      <Press onPress={() => router.back()} accessibilityLabel={t("notify.back")}>
        <Ionicons name="chevron-back" size={24} color={color.text} />
      </Press>
      <Txt variant="title">{t("mypage.settings.title")}</Txt>
      <GlassCard>
        <Txt variant="caption" dim>{t("mypage.settings.currency")}</Txt>
        <Chip
          label={t("mypage.settings.showUsd")}
          selected={prefs.showUsd}
          onPress={() => update({ showUsd: !prefs.showUsd })}
        />
      </GlassCard>
      <GlassCard>
        <Txt variant="caption" dim>{t("mypage.settings.sizeSystem")}</Txt>
        <View style={{ flexDirection: "row", gap: space.sm }}>
          {sizes.map((s) => (
            <Chip
              key={s}
              label={t(s === "CM" ? "mypage.settings.cm" : "mypage.settings.inch")}
              selected={prefs.sizeSystem === s}
              onPress={() => update({ sizeSystem: s })}
            />
          ))}
        </View>
      </GlassCard>
    </Screen>
  );
}
