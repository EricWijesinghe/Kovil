import { Button, KovilLogo, Screen, Txt } from "@kovil/ui";
import { router } from "expo-router";
import { useState } from "react";
import { LanguageRows } from "../../src/i18n/LanguageRows";
import { useT } from "../../src/i18n";
import type { Locale } from "../../src/i18n/resolve";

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
      <KovilLogo width={140} />
      <Txt variant="title">{t("languageFirst.title")}</Txt>
      <Txt dim>{t("languageFirst.hint")}</Txt>
      <LanguageRows selected={selected} onSelect={setSelected} />
      <Txt variant="caption" dim>{t("languageFirst.note")}</Txt>
      <Button label={t("languageFirst.continue")} onPress={next} />
    </Screen>
  );
}
