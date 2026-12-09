import { Chip, GlassSheet, Txt } from "@kovil/ui";
import { useState } from "react";
import { useT } from "./index";
import { LanguageRows } from "./LanguageRows";
import type { Locale } from "./resolve";

/** Language picker sheet (C-02, C-72). Choosing a row switches the UI and translations, then closes. */
export function LanguageSheet({ visible, onClose }: { visible: boolean; onClose: () => void }) {
  const { t, locale, setLocale } = useT();
  const pick = (l: Locale) => {
    setLocale(l);
    onClose();
  };
  return (
    <GlassSheet visible={visible} onClose={onClose}>
      <Txt variant="title">{t("shop.language")}</Txt>
      <LanguageRows selected={locale} onSelect={pick} />
    </GlassSheet>
  );
}

/** Header chip with the current language code (EN, KO...); tapping it opens the language sheet. */
export function LanguageChip() {
  const { locale } = useT();
  const [open, setOpen] = useState(false);
  return (
    <>
      <Chip label={(locale.split("-")[0] ?? locale).toUpperCase()} onPress={() => setOpen(true)} />
      <LanguageSheet visible={open} onClose={() => setOpen(false)} />
    </>
  );
}
