import { Chip, space } from "@kovil/ui";
import { View } from "react-native";
import { useT } from "../i18n";
import { DISPLAY_CURRENCIES, type DisplayCurrency } from "./displayPrefs";

/** Display currency chips. KRW is labelled as the settlement currency; codes stay as codes. */
export function CurrencyRows({ selected, onSelect }: { selected: DisplayCurrency; onSelect: (c: DisplayCurrency) => void }) {
  const { t } = useT();
  return (
    <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
      {DISPLAY_CURRENCIES.map((c) => (
        <Chip
          key={c}
          label={c === "KRW" ? t("prefs.currency.krw") : c}
          selected={c === selected}
          onPress={() => onSelect(c)}
        />
      ))}
    </View>
  );
}
