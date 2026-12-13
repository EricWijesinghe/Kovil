import { Button, Screen, Txt } from "@kovil/ui";
import { BrandLogo } from "../../src/config/BrandLogo";
import { StyleSheet, View } from "react-native";
import { router } from "expo-router";
import { useState } from "react";
import { LanguageRows } from "../../src/i18n/LanguageRows";
import { useT } from "../../src/i18n";
import type { Locale } from "../../src/i18n/resolve";

// Prototype v1.3 c-lang-first: logo block margin 40px top, 24px bottom; header-form lockup ~22px kovil.
const LOGO_TOP = 40;

/** First-run language selection (C-02). Pre-selects the device language (English when unsupported); Continue stores the choice. */
export default function LanguageFirstScreen() {
  const { t, locale, setLocale } = useT();
  const [selected, setSelected] = useState<Locale>(locale);
  const next = () => {
    setLocale(selected);
    router.replace("/(shop)/(tabs)");
  };
  return (
    <Screen>
      <View style={styles.logo}>
        <BrandLogo width={100} />
      </View>
      <Txt variant="title">{t("languageFirst.title")}</Txt>
      <Txt dim>{t("languageFirst.hint")}</Txt>
      <LanguageRows selected={selected} onSelect={setSelected} />
      <Txt variant="caption" dim>{t("languageFirst.note")}</Txt>
      <Button label={t("languageFirst.continue")} onPress={next} />
    </Screen>
  );
}

const styles = StyleSheet.create({
  logo: { marginTop: LOGO_TOP, marginBottom: 24, alignItems: "flex-start" },
});
