import { Chip, GlassCard, Press, Screen, Txt, color, space } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { router } from "expo-router";
import { View } from "react-native";
import { useT } from "../../../src/i18n";
import { useDisplayPrefs, type SizeSystem } from "../../../src/prefs/displayPrefs";
import { DISPLAY_CURRENCIES } from "../../../src/fx/fxMath";

/** Display settings kept on this device: the second price currency next to KRW, and the size unit. */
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
        <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
          {DISPLAY_CURRENCIES.map((c) => (
            <Chip key={c} label={c} selected={prefs.currency === c} onPress={() => update({ currency: c })} />
          ))}
        </View>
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
