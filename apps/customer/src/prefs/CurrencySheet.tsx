import { Button, GlassSheet, Txt } from "@kovil/ui";
import { useState } from "react";
import { useT } from "../i18n";
import { CurrencyRows } from "./CurrencyRows";
import { type DisplayCurrency, useDisplayPrefs } from "./displayPrefs";

/** Settings "Show prices in" sheet. Mounted only while open, so the draft starts from the saved value. */
export function CurrencySheet({ onClose }: { onClose: () => void }) {
  const { t } = useT();
  const [prefs, update] = useDisplayPrefs();
  const [draft, setDraft] = useState<DisplayCurrency>(prefs.currency);
  const apply = () => {
    update({ currency: draft });
    onClose();
  };
  return (
    <GlassSheet visible onClose={onClose}>
      <Txt variant="title">{t("prefs.currency.title")}</Txt>
      <CurrencyRows selected={draft} onSelect={setDraft} />
      <Button label={t("prefs.currency.apply")} onPress={apply} />
    </GlassSheet>
  );
}
