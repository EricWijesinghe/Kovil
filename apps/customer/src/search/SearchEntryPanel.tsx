import { Chip, Press, Txt, space } from "@kovil/ui";
import { View } from "react-native";
import { useT } from "../i18n";

/** Kovil's popular English search terms. Data, not UI copy, so they are not translated. */
export const POPULAR_TERMS: readonly string[] = [
  "short padding",
  "cardigan",
  "wide denim",
  "lip tint",
  "knit vest",
  "loafers",
  "sun cream",
  "muffler",
];

interface Props {
  recent: readonly string[];
  onPick: (term: string) => void;
  onClear: () => void;
}

/** Before typing: this session's recent searches, then popular terms. Tapping either fills the search box. */
export function SearchEntryPanel({ recent, onPick, onClear }: Props) {
  const { t } = useT();
  return (
    <View style={{ gap: space.md }}>
      <View style={{ flexDirection: "row", justifyContent: "space-between", alignItems: "center" }}>
        <Txt variant="caption" dim>{t("shop.search.recent")}</Txt>
        {recent.length > 0 ? (
          <Press onPress={onClear} accessibilityLabel={t("shop.search.clear")}>
            <Txt variant="caption">{t("shop.search.clear")}</Txt>
          </Press>
        ) : null}
      </View>
      {recent.length === 0 ? (
        <Txt variant="caption" faint>{t("shop.search.noRecent")}</Txt>
      ) : (
        <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
          {recent.map((term) => (
            <Chip key={term} label={term} onPress={() => onPick(term)} />
          ))}
        </View>
      )}
      <Txt variant="caption" dim>{t("shop.search.popular")}</Txt>
      {POPULAR_TERMS.map((term) => (
        <Press key={term} onPress={() => onPick(term)} accessibilityLabel={term}>
          <Txt variant="bodyLg">{term}</Txt>
        </Press>
      ))}
    </View>
  );
}
