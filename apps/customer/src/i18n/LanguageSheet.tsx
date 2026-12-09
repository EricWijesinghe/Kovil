import { Button, GlassSheet, Txt } from "@kovil/ui";
import { useState } from "react";
import { CurrencyRows } from "../prefs/CurrencyRows";
import { useDisplayPrefs } from "../prefs/displayPrefs";
import { useT } from "./index";
import { LanguageRows } from "./LanguageRows";
import type { Locale } from "./resolve";

/**
 * Language and display-currency sheet (C-72). Both choices are drafts until Apply, then the UI language
 * and the price currency change together. Mounted only while open.
 */
export function LanguageSheet({ visible, onClose }: { visible: boolean; onClose: () => void }) {
  const { t, locale, setLocale } = useT();
  const [prefs, updatePrefs] = useDisplayPrefs();
  const [draftLocale, setDraftLocale] = useState<Locale>(locale);
  const [draftCurrency, setDraftCurrency] = useState(prefs.currency);
  const apply = () => {
    setLocale(draftLocale);
    updatePrefs({ currency: draftCurrency });
    onClose();
  };
  return (
    <GlassSheet visible={visible} onClose={onClose}>
      <Txt variant="title">{t("shop.language")}</Txt>
      <LanguageRows selected={draftLocale} onSelect={setDraftLocale} />
      <Txt variant="caption" dim>{t("prefs.currency.title")}</Txt>
      <CurrencyRows selected={draftCurrency} onSelect={setDraftCurrency} />
      <Button label={t("prefs.currency.apply")} onPress={apply} />
    </GlassSheet>
  );
}
