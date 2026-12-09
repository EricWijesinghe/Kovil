import { Chip, GlassCard, Press, Screen, Txt, color, space } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { router } from "expo-router";
import { useState } from "react";
import { View } from "react-native";
import { LanguageSheet } from "../../../src/i18n/LanguageSheet";
import { useT } from "../../../src/i18n";
import { CurrencySheet } from "../../../src/prefs/CurrencySheet";
import { useDisplayPrefs, type SizeSystem } from "../../../src/prefs/displayPrefs";

type Sheet = "language" | "currency";

/** Settings: app language, price currency, size unit, and links to the style survey and budget. */
export default function SettingsScreen() {
  const { t, locale } = useT();
  const [prefs, update] = useDisplayPrefs();
  const [sheet, setSheet] = useState<Sheet | null>(null);
  const sizes: SizeSystem[] = ["CM", "IN"];
  return (
    <Screen>
      <Press onPress={() => router.back()} accessibilityLabel={t("notify.back")}>
        <Ionicons name="chevron-back" size={24} color={color.text} />
      </Press>
      <Txt variant="title">{t("mypage.settings.title")}</Txt>
      <Press onPress={() => setSheet("language")} accessibilityLabel={t("mypage.settings.appLanguage")}>
        <GlassCard>
          <Txt variant="caption" dim>{t("mypage.settings.appLanguage")}</Txt>
          <Txt variant="bodyLg">{t(`shop.localeName.${locale}`)}</Txt>
        </GlassCard>
      </Press>
      <Press onPress={() => setSheet("currency")} accessibilityLabel={t("mypage.settings.showPricesIn")}>
        <GlassCard>
          <Txt variant="caption" dim>{t("mypage.settings.showPricesIn")}</Txt>
          <Txt variant="bodyLg">{prefs.currency === "KRW" ? t("prefs.currency.krw") : prefs.currency}</Txt>
        </GlassCard>
      </Press>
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
      <Press onPress={() => router.push("/(shop)/style-quiz/style")} accessibilityLabel={t("mypage.settings.styleQuiz")}>
        <GlassCard><Txt variant="bodyLg">{t("mypage.settings.styleQuiz")}</Txt></GlassCard>
      </Press>
      <Press onPress={() => router.push("/(shop)/style-quiz/budget")} accessibilityLabel={t("mypage.settings.budget")}>
        <GlassCard><Txt variant="bodyLg">{t("mypage.settings.budget")}</Txt></GlassCard>
      </Press>
      {sheet === "language" ? <LanguageSheet visible onClose={() => setSheet(null)} /> : null}
      {sheet === "currency" ? <CurrencySheet onClose={() => setSheet(null)} /> : null}
    </Screen>
  );
}
