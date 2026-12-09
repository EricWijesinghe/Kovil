import { Button, Icon, Txt, color, space } from "@kovil/ui";
import { View } from "react-native";
import { ProductGrid } from "../components/ProductGrid";
import type { ProductSummary } from "../api/types";
import { useT } from "../i18n";

interface Props {
  similar: ProductSummary[];
  onOpen: (product: ProductSummary) => void;
  onAsk: () => void;
}

/** No results (C-20): explain, offer Ask the community, then show similar popular items. */
export function SearchEmptyResults({ similar, onOpen, onAsk }: Props) {
  const { t } = useT();
  return (
    <View style={{ gap: space.md }}>
      <View style={{ alignItems: "center" }}>
        <Icon name="search" size={48} color={color.text} />
      </View>
      <Txt variant="headline" accessibilityRole="header">
        {t("shop.search.noResultsTitle")}
      </Txt>
      <Txt dim>{t("shop.search.noResultsBody")}</Txt>
      <Button label={t("shop.search.askCommunity")} kind="glass" onPress={onAsk} />
      {similar.length > 0 ? (
        <>
          <Txt variant="title" accessibilityRole="header">
            {t("shop.search.similar")}
          </Txt>
          <ProductGrid items={similar} onOpen={onOpen} />
        </>
      ) : null}
    </View>
  );
}
