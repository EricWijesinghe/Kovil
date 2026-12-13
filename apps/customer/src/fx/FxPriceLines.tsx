import { Txt } from "@kovil/ui";
import { useDisplayPrefs } from "../prefs/displayPrefs";
import { useT } from "../i18n";
import { fxPriceLines } from "./fxMath";
import { useFxRates } from "./useFxRates";

/** Approximate foreign-currency lines under a KRW price. Renders nothing while rates are missing. */
export function FxPriceLines({ krw, detail = false }: { krw: number; detail?: boolean }) {
  const { locale } = useT();
  const [prefs] = useDisplayPrefs();
  const rates = useFxRates();
  const lines = fxPriceLines(krw, prefs.currency, rates, locale, detail);
  return (
    <>
      {lines.map((line) => (
        <Txt key={line} variant="caption" dim>{`≈ ${line}`}</Txt>
      ))}
    </>
  );
}
